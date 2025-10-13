package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.Module;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.player.PlayerModule;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.skill.Skill;

import java.sql.SQLException;
import java.util.*;

/**
 * Service layer for handling study modules within the game logic.
 *
 * <p>
 * {@code ModuleService} manages a player's module lifecycle: enrollment, learning progress,
 * exam registration/evaluation, and rewards. It loads module metadata and skill rewards
 * once from the read-only repository and keeps them in memory for fast access.
 * </p>
 *
 * <h2>Responsibilities</h2>
 * <ul>
 *   <li>Load and cache modules and module --> skill reward mappings.</li>
 *   <li>Create and track {@link PlayerModule} instances per player and module.</li>
 *   <li>Check enrollment prerequisites (min. credits and prerequisite modules).</li>
 *   <li>Apply learning points and compute pre-learning granted by minibosses.</li>
 *   <li>Register/unregister for exams and evaluate results at the end of a phase.</li>
 *   <li>Award credit points and skill rewards on pass.</li>
 * </ul>
 *
 * <p><b>Note:</b> Exam participation is not gated by reaching a learning threshold;
 * players decide to register freely. Passing is evaluated later against the required learning.</p>
 */
public class ModuleService {

    private final DataRepository repo;
    private final String fieldOfStudyId;
    private final GameParameters params;

    private final Map<String, Module> moduleById = new HashMap<>();
    private final Map<String, Map<String,Integer>> skillRewardsByModule = new HashMap<>();

    private final Map<String, Map<String, PlayerModule>> pmByPlayer = new HashMap<>();
    private final Map<String, Integer> earnedCreditsByPlayer = new HashMap<>();
    private Map<String, Skill> skillById = null;

    // maximale Größe der Chunks für die Verteilung von Lernfortschritt
    private static final int maxRandomChunk = 4; // TODO: In GameParameters auslagern

    // Wenn true, werden in VL vorbereitete Module (Miniboss cleared) übersprungen
    private boolean lockPreparedModulesInLecture = true; // TODO: In GameParameters auslagern

    public ModuleService(DataRepository repo, String fieldOfStudyId, GameParameters params) {
        this.repo = repo;
        this.fieldOfStudyId = fieldOfStudyId;
        this.params = params;
        initCaches();
    }

    public boolean canEnroll(String playerId, String moduleId) {
        Module m = moduleById.get(moduleId);
        if (m == null) return false;

        Integer need = m.getMinCreditsRequired();
        int have = earnedCreditsByPlayer.getOrDefault(playerId, 0);
        if (need != null && have < need) return false;

        for (String req : m.getPrerequisitesModuleIds()) {
            PlayerModule pm = getPlayerModule(playerId, req);
            if (pm == null || pm.getState() != ModuleState.PASSED) return false;
        }
        return true;
    }

    public void enroll(String playerId, String moduleId, Player player) {
        if (!canEnroll(playerId, moduleId)) throw new IllegalStateException("Prerequisites not met");
        pmByPlayer
                .computeIfAbsent(playerId, k -> new HashMap<>())
                .computeIfAbsent(moduleId, mid -> {
                    Module module = moduleById.get(mid);
                    boolean match = hasMatchingSkill(player, mid);
                    return new PlayerModule(playerId, module, match, params);
                });
    }

    public void applyLearning(String playerId, String moduleId, Player player, OperatorType op, int value) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        pm.addLearning(op, value);
    }

    public boolean isExamRegisteredAndOpen(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return pm != null
                && pm.getState() != ModuleState.PASSED
                && pm.isExamRegistered();
    }

    public void registerForExam(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        pm.registerForExam();
    }

    public void unregisterExam(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        if (pm != null) pm.unregisterExam();
    }

    public ExamResult evaluateExamResult(
            String playerId, String moduleId, ExamContext ctx, Player player,
            Map<String,Integer> traitBaselines) {
        if (!isExamRegisteredAndOpen(playerId, moduleId)) return new ExamResult(false, 0, 0);

        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        boolean passed = pm.meetsLearningRequirement();

        if (passed) {
            pm.incrementAttempt();
            pm.markPassed();
            int cp = moduleById.get(moduleId).getCreditPoints();
            earnedCreditsByPlayer.merge(playerId, cp, Integer::sum);

            Map<String,Integer> rewards = skillRewardsByModule.getOrDefault(moduleId, Map.of());
            boolean extraFromMiniboss = pm.isMinibossSkillBonusPending();

            for (Map.Entry<String,Integer> e : rewards.entrySet()) {
                String skillId = e.getKey();
                int base = e.getValue();

                Skill s = player.getSkillById(skillId);
                boolean createdNow = (s == null);
                if (createdNow) s = ensureSkillOnPlayer(player, skillId);
                if (s == null) continue;

                int baseline = (traitBaselines != null) ? traitBaselines.getOrDefault(skillId, 0) : 0;

                if (createdNow) {
                    if (baseline != 0) s.add(baseline);
                    continue;
                }

                int award = applyDiminishingReturns(player, skillId, base);
                if (extraFromMiniboss) award += 1;
                if (award > 0) s.add(award);
            }

            if (extraFromMiniboss) pm.clearMinibossSkillBonusPending();
            pm.unregisterExam();

            return new ExamResult(true, 0, 0); // TODO in GameParameters auslagern
        } else {
            pm.markFailed();
            pm.unregisterExam();
            return new ExamResult(false, +10, -1); // TODO in GameParameters auslagern
        }
    }

    public ModuleState getState(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return pm == null ? ModuleState.LOCKED : pm.getState();
    }

    public int getEarnedCredits(String playerId) {
        return earnedCreditsByPlayer.getOrDefault(playerId, 0);
    }

    public String getFieldOfStudyId() {
        return fieldOfStudyId;
    }

    public int getAttemptsOrZero(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return (pm == null) ? 0 : pm.getAttempts();
    }

    public int getMinibossRequiredLearning(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        return computeMinibossRequiredLearning(pm);
    }

    public int grantMinibossExamStartBonus(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        if (pm.isMinibossPassed()) return 0;
        int bonus = computeExamStartBonusFromMiniboss(pm);
        pm.markMinibossPassed(bonus);
        return bonus;
    }

    public void recomputeRequiredLearningIfSkillProfileChanged(String playerId, String moduleId, Player player) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        if (pm == null) return;
        Module module = moduleById.get(moduleId);
        if (module == null) return;

        boolean matching = hasMatchingSkill(player, moduleId);
        pm.recomputeRequiredLearning(module, matching, params);
    }

    public int[] getProgressAndRequired(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        return new int[]{ pm.getLearningProgress(), pm.getLearningRequired() };
    }

    public int remainingToPass(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        int need = pm.getLearningRequired();
        int cur  = pm.getLearningProgress();
        return Math.max(0, need - cur);
    }

    public boolean isComplete(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        return pm.meetsLearningRequirement() || pm.getState() == ModuleState.PASSED;
    }

    public int applyCappedAddition(String playerId, String moduleId, Player player, int value) {
        if (value <= 0) return 0;
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        int remaining  = Math.max(0, pm.getLearningRequired() - pm.getLearningProgress());
        int apply = Math.min(remaining, value);
        if (apply > 0) {
            pm.addLearning(OperatorType.ADDITION, apply);
        }
        return apply;
    }

    public List<String> listRegisteredModuleIds(String playerId) {
        Map<String, PlayerModule> map = pmByPlayer.get(playerId);
        if (map == null || map.isEmpty()) return List.of();

        List<String> ids = new ArrayList<>();
        for (Map.Entry<String, PlayerModule> e : map.entrySet()) {
            PlayerModule pm = e.getValue();
            if (pm != null && pm.getState() != ModuleState.PASSED && pm.isExamRegistered()) {
                ids.add(e.getKey());
            }
        }
        return ids;
    }

    public List<String> listEnrolledModuleIds(String playerId) {
        Map<String, PlayerModule> map = pmByPlayer.get(playerId);
        if (map == null || map.isEmpty()) return List.of();

        List<String> ids = new ArrayList<>();
        for (Map.Entry<String, PlayerModule> e : map.entrySet()) {
            PlayerModule pm = e.getValue();
            if (pm != null && pm.getState() != ModuleState.PASSED) {
                ids.add(e.getKey());
            }
        }
        return ids;
    }

    public boolean areAllRegisteredModulesComplete(String playerId, Player player) {
        List<String> regs = listRegisteredModuleIds(playerId);
        if (regs == null || regs.isEmpty()) return false; // keine Registrierung --> nicht "alle fertig"
        for (String mid : regs) {
            if (!isComplete(playerId, mid, player)) return false;
        }
        return true;
    }

    public Map<String,Integer> getSkillRewardsForModule(String moduleId) {
        Map<String,Integer> m = skillRewardsByModule.getOrDefault(moduleId, Map.of());
        return Map.copyOf(m);
    }

    public Map<String,Integer> distributeLearnPool(GameContext ctx,
                                                   String playerId,
                                                   Player player,
                                                   int pool,
                                                   List<String> targets,
                                                   Random rng,
                                                   boolean lectureLike) {

        Map<String,Integer> bd = new LinkedHashMap<>();
        if (ctx == null || playerId == null || player == null || pool == 0) return bd;

        // Targets leer? -> nichts zu tun
        if (targets == null || targets.isEmpty()) return bd;

        final Random r = (rng != null ? rng : new Random());

        if (lectureLike) {
            if (pool > 0) {
                return distributeLecturePoolPositive(ctx, playerId, player, pool, targets, r);
            } else {
                return distributeLecturePoolNegative(ctx, Math.abs(pool), targets, r);
            }
        } else {
            // Exam-like (EXAMINATION_PERIOD / REPEAT_EXAMINATION)
            return distributeExamPool(ctx, playerId, player, pool, targets, r);
        }
    }

    public boolean isLockPreparedModulesInLecture() {
        return lockPreparedModulesInLecture;
    }

    public void setLockPreparedModulesInLecture(boolean lockPreparedModulesInLecture) {
        this.lockPreparedModulesInLecture = lockPreparedModulesInLecture;
    }


    // ---------- Records ----------
    public record ExamContext(int stress, int energy, int skillBonus, int difficulty, double rng) {}

    public record ExamResult(boolean passed, int deltaStress, int deltaEnergy) {}


    // ----------  Private Methods ----------
    private void initCaches() {
        try {
            for (Module m : repo.loadModulesForFieldOfStudy(fieldOfStudyId)) {
                moduleById.put(m.getModuleId(), m);
            }
            skillRewardsByModule.putAll(repo.loadSkillRewardsPerModule());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load module data", e);
        }
    }

    private boolean hasMatchingSkill(Player player, String moduleId) {
        Map<String, Integer> rewards = skillRewardsByModule.getOrDefault(moduleId, Map.of());
        if (rewards.isEmpty()) {
            return true;
        }
        if (player == null || player.getSkillSet() == null) return false;

        for (String skillId : rewards.keySet()) {
            Skill s = player.getSkillById(skillId);
            if (s != null && s.getSkillCurrentValue() > 0) {
                return true;
            }
        }
        return false;
    }

    private int pickChunk(int pool, int remaining, Random rng) {
        int cap = Math.min(maxRandomChunk, Math.min(remaining, pool));
        return 1 + rng.nextInt(Math.max(1, cap));
    }

    private int applyDiminishingReturns(Player player, String skillId, int baseReward) {
        Skill s = player.getSkillById(skillId);
        int cur, cap;

        if (s != null) {
            cur = s.getSkillCurrentValue();
            cap = s.getSkillMaxValue();
        } else {
            ensureSkillsLoaded();
            Skill meta = skillById.get(skillId);
            if (meta == null) return Math.min(baseReward, 3);
            cap = meta.getSkillMaxValue();
            cur = 0;
        }

        if (cap <= 0) return 0;

        int awardCap;
        if (cap == 10) {
            if (cur >= 9) return 0;        // 9..10 -> 0
            else if (cur >= 8) awardCap = 1;
            else if (cur >= 3) awardCap = 2;
            else awardCap = 3;
        } else {
            int tLow   = Math.max(1, (int)Math.floor(0.2 * cap));
            int tMid   = Math.max(tLow+1, (int)Math.floor(0.6 * cap));
            int tHigh  = Math.max(tMid+1, (int)Math.floor(0.8 * cap));
            if (cur >= cap - 1) return 0;  // ~90%..100% -> 0
            else if (cur >= tHigh) awardCap = 1;
            else if (cur >  tLow)  awardCap = 2;
            else awardCap = 3;
        }
        return Math.min(baseReward, awardCap);
    }

    private void ensureSkillsLoaded() {
        if (skillById != null) return;
        try {
            skillById = new HashMap<>();
            for (Skill s : repo.loadAllSkills()) {
                skillById.put(s.getSkillId(), s);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load skills", e);
        }
    }

    private Skill ensureSkillOnPlayer(Player player, String skillId) {
        Skill s = player.getSkillById(skillId);
        if (s != null) return s;

        ensureSkillsLoaded();
        Skill tpl = skillById.get(skillId);
        if (tpl == null) return null;

        Skill fresh = new Skill(tpl.getSkillId(), tpl.getSkillName(), tpl.getSkillMaxValue(), 0, tpl.getType());

        Skill[] cur = player.getSkillSet();
        if (cur == null) {
            player.setSkillSet(new Skill[]{ fresh });
        } else {
            Skill[] next = Arrays.copyOf(cur, cur.length + 1);
            next[cur.length] = fresh;
            player.setSkillSet(next);
        }
        return fresh;
    }

    private int computeExamStartBonusFromMiniboss(PlayerModule pm) {
        double f = Math.max(0.0, params.getModuleMinibossExamStartBonusFactor());
        return (int) Math.round(pm.getLearningRequired() * f);
    }

    private int computeMinibossRequiredLearning(PlayerModule pm) {
        double f = Math.max(0.0, params.getModuleMinibossPrelearningFactor());
        return (int) Math.round(pm.getLearningRequired() * f);
    }

    private PlayerModule getOrCreate(String playerId, String moduleId, Player player) {
        return pmByPlayer
                .computeIfAbsent(playerId, k -> new HashMap<>())
                .computeIfAbsent(moduleId, mid -> {
                    Module module = moduleById.get(mid);
                    if (module == null) throw new IllegalArgumentException("Unknown moduleId: " + mid);
                    boolean match = hasMatchingSkill(player, mid);
                    return new PlayerModule(playerId, module, match, params);
                });
    }

    private PlayerModule getPlayerModule(String playerId, String moduleId) {
        return pmByPlayer.getOrDefault(playerId, Map.of()).get(moduleId);
    }

    private Map<String,Integer> distributeLecturePoolPositive(GameContext ctx,
                                                              String playerId,
                                                              Player player,
                                                              int pool,
                                                              List<String> targets,
                                                              Random r) {
        Map<String,Integer> bd = new LinkedHashMap<>();
        if (pool <= 0) return bd;

        List<String> candidates = new ArrayList<>(targets);
        while (pool > 0 && !candidates.isEmpty()) {
            String mid = candidates.get(r.nextInt(candidates.size()));

            // Bereits Miniboss erledigt? -> nicht weiter verteilen
            if (lockPreparedModulesInLecture && ctx.isLectureMinibossCleared(mid)) {
                candidates.remove(mid);
                continue;
            }

            // Bereits gepufferter VL-Fortschritt und Rest bis zur Schwelle
            int buffered = ctx.getLectureProgressSnapshot().getOrDefault(mid, 0);
            int required = getMinibossRequiredLearning(playerId, mid, player);
            int remaining = Math.max(0, required - buffered);
            if (remaining <= 0) {
                candidates.remove(mid);
                continue;
            }

            int chunk = pickChunk(pool, remaining, r);
            // capped & overflow: nur den Anteil anwenden, der noch fehlt
            int applied = Math.min(chunk, remaining);

            if (applied > 0) {
                ctx.addLectureProgress(mid, applied);
                bd.merge(mid, applied, Integer::sum);
                pool -= applied;
            }

            if (applied >= remaining) { candidates.remove(mid); }
        }
        return bd;
    }

    private Map<String,Integer> distributeLecturePoolNegative(GameContext ctx,
                                                              int debt,
                                                              List<String> targets,
                                                              Random r) {
        Map<String,Integer> bd = new LinkedHashMap<>();
        if (debt <= 0) return bd;

        List<String> candidates = new ArrayList<>(targets);
        while (debt > 0 && !candidates.isEmpty()) {
            String mid = candidates.get(r.nextInt(candidates.size()));

            // Miniboss-cleared Module im VL-Puffer nicht mehr anfassen (wie bisher)
            if (lockPreparedModulesInLecture && ctx.isLectureMinibossCleared(mid)) {
                candidates.remove(mid);
                continue;
            }

            int before = ctx.getLectureProgressSnapshot().getOrDefault(mid, 0);
            if (before <= 0) {
                candidates.remove(mid);
                continue;
            }

            int chunk = pickChunk(debt, before, r);
            int effective = ctx.takeLectureProgress(mid, chunk);
            if (effective <= 0) {
                candidates.remove(mid);
                continue;
            }

            bd.merge(mid, -effective, Integer::sum);
            debt -= effective;

            int after = before - effective;
            if (after <= 0) { candidates.remove(mid); }
        }
        return bd;
    }

    private Map<String,Integer> distributeExamPool(GameContext ctx,
                                                   String playerId,
                                                   Player player,
                                                   int pool,
                                                   List<String> targets,
                                                   Random r) {
        Map<String,Integer> breakdown = new LinkedHashMap<>();
        if (targets == null || targets.isEmpty() || pool == 0) return breakdown;

        if (pool > 0) {
            // POSITIVE Verteilung (capped bis "required")
            List<String> candidates = new ArrayList<>(targets);
            while (pool > 0 && !candidates.isEmpty()) {
                String mid = candidates.get(r.nextInt(candidates.size()));
                if (isComplete(playerId, mid, player)) {
                    candidates.remove(mid);
                    continue;
                }

                int remaining = remainingToPass(playerId, mid, player);
                if (remaining <= 0) {
                    candidates.remove(mid);
                    continue;
                }

                int chunk = pickChunk(pool, remaining, r);
                int applied = applyCappedAddition(playerId, mid, player, chunk);
                if (applied <= 0) { candidates.remove(mid); continue; }

                breakdown.merge(mid, applied, Integer::sum);
                pool -= applied;

                if (isComplete(playerId, mid, player)) {
                    candidates.remove(mid);
                }
            }
        } else {
            // NEGATIVE Verteilung (capped bis "required")
            int debt = Math.abs(pool);
            List<String> candidates = new ArrayList<>(targets);
            while (debt > 0 && !candidates.isEmpty()) {
                String mid = candidates.get(r.nextInt(candidates.size()));

                if (isComplete(playerId, mid, player)) {
                    candidates.remove(mid);
                    continue;
                }

                int before = getProgressAndRequired(playerId, mid, player)[0];
                if (before <= 0) {
                    candidates.remove(mid);
                    continue;
                }

                int chunk = pickChunk(debt, before, r);
                applyLearning(playerId, mid, player, OperatorType.SUBTRACTION, chunk);
                int after = getProgressAndRequired(playerId, mid, player)[0];
                int effective = Math.max(0, before - after);
                if (effective == 0) { candidates.remove(mid); continue; }

                breakdown.merge(mid, -effective, Integer::sum);
                debt -= effective;
            }
        }
        return breakdown;
    }


    // ---------- For ConsoleTestMethods ----------
    private Map<String,Integer> distributeLearningPoolRandomCore(String playerId,
                                                                 Player player,
                                                                 int pool,
                                                                 List<String> moduleIds,
                                                                 Random rng) {
        Map<String,Integer> breakdown = new LinkedHashMap<>();
        if (pool == 0 || moduleIds == null || moduleIds.isEmpty()) return breakdown;

        final Random r = (rng != null ? rng : new Random());
        if (pool > 0) {
            // POSITIVE Verteilung
            List<String> candidates = new ArrayList<>(moduleIds);
            while (pool > 0 && !candidates.isEmpty()) {
                String mid = candidates.get(r.nextInt(candidates.size()));
                if (isComplete(playerId, mid, player)) { candidates.remove(mid); continue; }

                int remaining = remainingToPass(playerId, mid, player);
                if (remaining <= 0) { candidates.remove(mid); continue; }

                int chunk = pickChunk(pool, remaining, r);
                int applied = applyCappedAddition(playerId, mid, player, chunk);
                if (applied <= 0) { candidates.remove(mid); continue; }

                breakdown.merge(mid, applied, Integer::sum);
                pool -= applied;

                if (isComplete(playerId, mid, player)) { candidates.remove(mid); }
            }
        } else {
            // NEGATIVE Verteilung
            int debt = Math.abs(pool);
            List<String> candidates = new ArrayList<>(moduleIds);
            while (debt > 0 && !candidates.isEmpty()) {
                String mid = candidates.get(r.nextInt(candidates.size()));
                int before = getProgressAndRequired(playerId, mid, player)[0];
                if (before <= 0) { candidates.remove(mid); continue; }

                int chunk = pickChunk(debt, before, r);
                applyLearning(playerId, mid, player, OperatorType.SUBTRACTION, chunk);
                int after = getProgressAndRequired(playerId, mid, player)[0];
                int effective = Math.max(0, before - after);
                if (effective == 0) { candidates.remove(mid); continue; }

                breakdown.merge(mid, -effective, Integer::sum);
                debt -= effective;
            }
        }
        return breakdown;
    }

    public Map<String,Integer> distributeLearningPoolRandomWithBreakdown(String playerId,
                                                                         Player player,
                                                                         int pool,
                                                                         List<String> moduleIds,
                                                                         Random rng) {
        return distributeLearningPoolRandomCore(playerId, player, pool, moduleIds, rng);
    }
}
