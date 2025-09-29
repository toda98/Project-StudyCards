package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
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

    private static final int maxRandomChunk = 4; // TODO: In GameParameters auslagern

    public ModuleService(DataRepository repo, String fieldOfStudyId, GameParameters params) {
        this.repo = repo;
        this.fieldOfStudyId = fieldOfStudyId;
        this.params = params;
        initCaches();
    }

    /**
     * Loads module definitions and skill reward mappings into local caches.
     * <p>
     * This is called once from the constructor. SQL errors are wrapped into a
     * {@link RuntimeException} to keep the service API free from checked exceptions.
     * </p>
     */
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

    /**
     * Returns true if the module has at least one reward skill that the player already has (>0).
     * If the module has no reward skills, we treat it as matching (no penalty).
     */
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

    /**
     * Checks whether a player may enroll into a module.
     *
     * <p>Enrollment is allowed if:</p>
     * <ul>
     *   <li>the module exists,</li>
     *   <li>the player's earned credits meet the module's minimum (if defined), and</li>
     *   <li>all prerequisite modules are in state {@link ModuleState#PASSED}.</li>
     * </ul>
     *
     * @return {@code true} if enrollment prerequisites are satisfied
     */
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

    /**
     * Enrolls a player into a module, creating the {@link PlayerModule} if necessary.
     *
     * @throws IllegalStateException if {@link #canEnroll(String, String)} is false
     */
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

    /**
     * Applies learning progress using an explicit operator.
     * DIVISION by zero throws exception; clamping is handled by PlayerModule.
     */
    public void applyLearning(String playerId, String moduleId, Player player, OperatorType op, int value) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        pm.addLearning(op, value);
    }

    /**
     * Returns whether the player is registered for the module's exam and the module is not already passed.
     * <p>
     * This does <b>not</b> create a {@link PlayerModule}. If none exists (not enrolled), returns {@code false}.
     * Registration is a free player choice; passing is evaluated later via
     * {@link #evaluateExamResult(String, String, ExamContext, Player, Map)}.
     * </p>
     */
    public boolean isExamRegisteredAndOpen(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return pm != null
                && pm.getState() != ModuleState.PASSED
                && pm.isExamRegistered();
    }


    /**
     * Marks the player as registered for the module's exam.
     * <p>Creates a {@link PlayerModule} on first use.</p>
     */
    public void registerForExam(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        pm.registerForExam();
    }

    /**
     * Cancels a previously performed exam registration if the {@link PlayerModule} exists.
     * <p>No-op if the player was not registered yet.</p>
     */
    public void unregisterExam(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        if (pm != null) pm.unregisterExam();
    }

    /**
     * Final evaluation of the exam outcome for a module.
     *
     * <p>
     * Requires an active registration (see {@link #isExamRegisteredAndOpen}).
     * The pass/fail decision is deterministic: the player passes if the current learning
     * meets or exceeds the module's required learning (computed from credit points and
     * {@link GameParameters}). On pass, the player receives the module's credit points and
     * configured skill rewards; on fail, only the attempt counter is increased.
     * </p>
     *
     * <p>
     * The returned {@code deltaStress} / {@code deltaEnergy} are simple outcome deltas for the caller
     * to apply; no side-effects on player resources happen inside this method.
     * </p>
     */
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


    /**
     * Applies diminishing returns: the closer the current value to max, the smaller the award cap.
     * For cap=10 this matches: 0..2 -> ≤3, 3..7 -> ≤2, 8 -> ≤1, 9..10 -> 0.
     * For other caps, thresholds are scaled proportionally (20%, 60%, 80%, 90%).
     */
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

    /**
     * Returns the current module state for a player or {@link ModuleState#LOCKED}
     * if the player module does not exist yet.
     */
    public ModuleState getState(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return pm == null ? ModuleState.LOCKED : pm.getState();
    }

    /** Returns the total number of credits earned by the player so far (across all modules). */
    public int getEarnedCredits(String playerId) {
        return earnedCreditsByPlayer.getOrDefault(playerId, 0);
    }

    public String getFieldOfStudyId() {
        return fieldOfStudyId;
    }

    /** Looks up the {@link PlayerModule} if present, otherwise returns {@code null}. */
    private PlayerModule getPlayerModule(String playerId, String moduleId) {
        return pmByPlayer.getOrDefault(playerId, Map.of()).get(moduleId);
    }

    /**
     * Retrieves an existing {@link PlayerModule} or creates one on first access.
     * <p>Creation wires in the module's metadata and current {@link GameParameters}.</p>
     *
     * @throws IllegalArgumentException if the module id is unknown in the cache
     */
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

    public int getAttemptsOrZero(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return (pm == null) ? 0 : pm.getAttempts();
    }

    /**
     * Returns the required learning for the module's miniboss (exercise).
     * Semantics: miniboss_required = round(exam_required * max(0, module_miniboss_prelearning_factor)).
     */
    private int computeMinibossRequiredLearning(PlayerModule pm) {
        double f = Math.max(0.0, params.getModuleMinibossPrelearningFactor());
        return (int) Math.round(pm.getLearningRequired() * f);
    }

    /** Public helper for combat systems: how much learning is required to beat the miniboss. */
    public int getMinibossRequiredLearning(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        return computeMinibossRequiredLearning(pm);
    }

    /**
     * Returns how many exam start points the module should receive after a miniboss victory.
     * Semantics: start_bonus = round(exam_required * MINIBOSS_EXAM_START_BONUS_FACTOR).
     */
    private int computeExamStartBonusFromMiniboss(PlayerModule pm) {
        double f = Math.max(0.0, params.getModuleMinibossExamStartBonusFactor());
        return (int) Math.round(pm.getLearningRequired() * f);
    }

    /**
     * Grants exam start progress (pre-learning) on the module after a miniboss victory.
     *
     * <p>Idempotent: if the miniboss was already marked as passed, returns {@code 0}.</p>
     *
     * @return actually granted start points (may be reduced by clamping)
     */
    public int grantMinibossExamStartBonus(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        if (pm.isMinibossPassed()) return 0;
        int bonus = computeExamStartBonusFromMiniboss(pm);
        pm.markMinibossPassed(bonus);
        return bonus;
    }

    /**
     * Recomputes the required learning (removes/adds missing-skill penalty) if the player's
     * skill profile has changed since enrollment.
     * <p>
     * No-op if the player/module is unknown.
     */
    public void recomputeRequiredLearningIfSkillProfileChanged(String playerId, String moduleId, Player player) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        if (pm == null) return;
        Module module = moduleById.get(moduleId);
        if (module == null) return;

        boolean matching = hasMatchingSkill(player, moduleId);
        pm.recomputeRequiredLearning(module, matching, params);
    }

    /** Immutable context payload used by clients to carry exam-related info (RNG, difficulty, etc.). */
    public record ExamContext(int stress, int energy, int skillBonus, int difficulty, double rng) {}

    /** Result of an evaluated exam attempt, including stress/energy deltas to be applied by the caller. */
    public record ExamResult(boolean passed, int deltaStress, int deltaEnergy) {}

    public int[] getProgressAndRequired(String playerId, String moduleId, Player player) {
        PlayerModule pm = getOrCreate(playerId, moduleId, player);
        return new int[]{ pm.getLearningProgress(), pm.getLearningRequired() };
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

    public int distributeLearningPoolRandom(String playerId,
                                            Player player,
                                            int pool,
                                            List<String> moduleIds,
                                            Random rng) {
        Map<String,Integer> bd = distributeLearningPoolRandomCore(playerId, player, pool, moduleIds, rng);
        return bd.values().stream().mapToInt(Math::abs).sum();
    }

    // ----------  Private Helper ----------
    /** Selects a random chunk in [1 .. cap], where cap = min(MAX_RANDOM_CHUNK, remaining, pool). */
    private int pickChunk(int pool, int remaining, Random rng) {
        int cap = Math.min(maxRandomChunk, Math.min(remaining, pool));
        return 1 + rng.nextInt(Math.max(1, cap));
    }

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

    // ---------- For ConsoleTestMethods ----------
    public Map<String,Integer> distributeLearningPoolRandomWithBreakdown(String playerId,
                                                                         Player player,
                                                                         int pool,
                                                                         List<String> moduleIds,
                                                                         Random rng) {
        return distributeLearningPoolRandomCore(playerId, player, pool, moduleIds, rng);
    }
}
