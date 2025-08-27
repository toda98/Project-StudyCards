package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.domain.module.Module;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.module.PlayerModule;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.skill.Skill;

import java.sql.SQLException;
import java.util.*;

public class ModuleService {

    private final DataRepository repo;
    private final String fieldOfStudyId;

    private final Map<String, Module> moduleById = new HashMap<>();
    private final Map<String, Map<String,Integer>> skillRewardsByModule = new HashMap<>();

    private final Map<String, Map<String, PlayerModule>> pmByPlayer = new HashMap<>();
    private final Map<String, Integer> earnedCreditsByPlayer = new HashMap<>();

    public ModuleService(DataRepository repo, String fieldOfStudyId) {
        this.repo = repo;
        this.fieldOfStudyId = fieldOfStudyId;
        initCaches();
    }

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

    public void enroll(String playerId, String moduleId) {
        if (!canEnroll(playerId, moduleId)) throw new IllegalStateException("Prerequisites not met");
        pmByPlayer.computeIfAbsent(playerId, k -> new HashMap<>())
                .putIfAbsent(moduleId, new PlayerModule(playerId, moduleId));
    }

    public void applyLearning(String playerId, String moduleId, int points) {
        PlayerModule pm = getOrCreate(playerId, moduleId);
        pm.addLearning(points);
    }

    public boolean canAttemptExam(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return pm != null && pm.getState() != ModuleState.PASSED && pm.getLearningProgress() >= 100;
    }

    public ExamResult attemptExam(String playerId, String moduleId, ExamContext ctx, Player player) {
        if (!canAttemptExam(playerId, moduleId)) return new ExamResult(false, 0, 0);
        PlayerModule pm = getOrCreate(playerId, moduleId);

        double roll = ctx.rng();
        int score = ctx.skillBonus() - ctx.difficulty(); // sehr simple Heuristik
        boolean passed = (roll + Math.max(-5, score) * 0.05) >= 0.5; // just an example

        if (passed) {
            pm.markPassed();
            int cp = moduleById.get(moduleId).getCreditPoints();
            earnedCreditsByPlayer.merge(playerId, cp, Integer::sum);

            Map<String,Integer> rewards = skillRewardsByModule.getOrDefault(moduleId, Map.of());
            for (Map.Entry<String,Integer> e : rewards.entrySet()) {
                Skill s = player.getSkillById(e.getKey());
                if (s != null) s.add(e.getValue());
            }
            return new ExamResult(true, /*deltaStress*/ +5, /*deltaEnergy*/ -2);
        } else {
            pm.markFailed();
            return new ExamResult(false, +10, -2);
        }
    }

    public ModuleState getState(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return pm == null ? ModuleState.LOCKED : pm.getState();
    }

    public int getEarnedCredits(String playerId) {
        return earnedCreditsByPlayer.getOrDefault(playerId, 0);
    }

    private PlayerModule getPlayerModule(String playerId, String moduleId) {
        return pmByPlayer.getOrDefault(playerId, Map.of()).get(moduleId);
    }
    private PlayerModule getOrCreate(String playerId, String moduleId) {
        return pmByPlayer.computeIfAbsent(playerId, k -> new HashMap<>())
                .computeIfAbsent(moduleId, k -> new PlayerModule(playerId, moduleId));
    }

    public record ExamContext(int stress, int energy, int skillBonus, int difficulty, double rng) {}
    public record ExamResult(boolean passed, int deltaStress, int deltaEnergy) {}
}
