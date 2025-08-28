package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.domain.module.Module;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.module.PlayerModule;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.skill.Skill;

import java.sql.SQLException;
import java.util.*;

/**
 * Service layer for handling study modules within the game logic.
 * <p>
 * The {@code ModuleService} manages the lifecycle of modules for players,
 * including enrollment, learning progress, exam attempts, and rewards.
 * It also ensures that prerequisites (minimum credits and module dependencies)
 * are respected before enrollment and exam participation.
 * </p>
 *
 * <h2>Responsibilities:</h2>
 * <ul>
 *   <li>Loading and caching module data and skill rewards from the repository.</li>
 *   <li>Tracking player-specific module states via {@link PlayerModule}.</li>
 *   <li>Checking prerequisites and conditions for enrollment and exams.</li>
 *   <li>Updating learning progress and exam outcomes (pass/fail).</li>
 *   <li>Awarding credit points and skill rewards upon passing modules.</li>
 * </ul>
 */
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

    /**
     * Initializes local caches for modules and skill rewards
     * by loading them from the repository.
     *
     * <p>Called once during service construction. Wraps SQL exceptions
     * into a {@link RuntimeException} to simplify higher-level usage.</p>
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
     * Checks if a player can enroll in a module.
     *
     * <p>Enrollment is only possible if:
     * <ul>
     *   <li>The module exists,</li>
     *   <li>the player has earned the required minimum credits (if defined), and</li>
     *   <li>all prerequisite modules are passed.</li>
     * </ul></p>
     *
     * @param playerId the ID of the player
     * @param moduleId the ID of the module
     * @return {@code true} if enrollment is possible, {@code false} otherwise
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
     * Enrolls a player in a module if all prerequisites are met.
     *
     * @param playerId the ID of the player
     * @param moduleId the ID of the module
     * @throws IllegalStateException if prerequisites are not fulfilled
     */
    public void enroll(String playerId, String moduleId) {
        if (!canEnroll(playerId, moduleId)) throw new IllegalStateException("Prerequisites not met");
        pmByPlayer.computeIfAbsent(playerId, k -> new HashMap<>())
                .putIfAbsent(moduleId, new PlayerModule(playerId, moduleId));
    }

    /**
     * Applies learning progress to a player’s module.
     *
     * @param playerId the ID of the player
     * @param moduleId the ID of the module
     * @param points   learning points to add (may be negative to reduce progress)
     */
    public void applyLearning(String playerId, String moduleId, int points) {
        PlayerModule pm = getOrCreate(playerId, moduleId);
        pm.addLearning(points);
    }

    /**
     * Checks if a player can attempt the exam for a module.
     *
     * <p>Conditions:
     * <ul>
     *   <li>The player is enrolled in the module,</li>
     *   <li>the module is not already passed,</li>
     *   <li>learning progress has reached 100%.</li>
     * </ul></p>
     *
     * @param playerId the ID of the player
     * @param moduleId the ID of the module
     * @return {@code true} if the exam can be attempted, otherwise {@code false}
     */
    public boolean canAttemptExam(String playerId, String moduleId) {
        PlayerModule pm = getPlayerModule(playerId, moduleId);
        return pm != null && pm.getState() != ModuleState.PASSED && pm.getLearningProgress() >= 100;
    }

    /** [IN PROGRESS]
     * Attempts the exam for a module and updates the player’s state.
     * <p>
     * The exam result is determined by the required credit points for the respective module.
     * Passing the exam awards credit points and skill rewards, while failing
     * increases the attempt counter.
     * </p>
     *
     * @param playerId the ID of the player
     * @param moduleId the ID of the module
     * @param ctx      exam context including difficulty, bonuses, and RNG
     * @param player   the player object (for applying skill rewards)
     * @return exam result with outcome and stress/energy changes
     */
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
