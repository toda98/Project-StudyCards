package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.Module;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.ModuleService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class PlayerModuleTest {

    private GameParameters params() {
        Map<String, Double> m = new HashMap<>();
        m.put("player_max_hand_cards", 5d);
        m.put("boss_max_active_cards", 1d);
        m.put("eventcard_active_limit", 2d);
        m.put("event_global_active_limit", 3d);
        m.put("player_card_effect_multiplier", 1.0);
        m.put("boss_card_effect_multiplier", 1.0);
        m.put("event_card_effect_multiplier", 1.0);
        m.put("module_miniboss_prelearning_factor", 0.75);
        m.put("module_miniboss_exam_start_bonus_factor", 0.1);
        m.put("module_learning_factor", 5d);
        m.put("module_missing_skill_penalty", 20d);
        m.put("module_learning_difficulty_multiplier", 1.0);
        m.put("deck_player_size", 20d);
        m.put("event_spawn_probability", 0.1);
        m.put("player_start_energy", 3d);
        m.put("player_stress_limit", 10d);
        m.put("player_energy_per_turn", 3d);
        m.put("player_stress_increase_rate", 1.0);
        m.put("phase_lecture_rounds", 6d);
        m.put("phase_exam_rounds", 2d);
        m.put("phase_lecture_free_rounds", 1d);
        m.put("phase_retake_exam_rounds", 2d);
        m.put("phase_turns_per_round", 5d);
        return new GameParameters(m);
    }

    static final class FakeRepo extends DataRepository {
        FakeRepo() { super(null); }
        @Override public List<Module> loadModulesForFieldOfStudy(String field) {
            return List.of(new Module("m1","Testmodul",16, List.of(), null));
        }
        @Override public Map<String, Map<String,Integer>> loadSkillRewardsPerModule() {
            return Map.of();
        }
    }

    private PlayerModule mkPM(String playerId, String moduleId, int kp) {
        Module module = new Module(moduleId, "Testmodul", kp, List.of(), null);
        return new PlayerModule(playerId, module, /*hasMatchingSkill*/ false, params());
    }

    private Player mkDummyPlayer() {
        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, 3, 3),
                new ResourcePlayer(ResourceType.STRESS, 10, 0)
        );
    }

    @Test
    @DisplayName("Initialzustand: ENROLLED, 0 Progress, 0 Attempts")
    void initialState() {
        PlayerModule pm = mkPM("p1", "m1", 6); // 6*5 + 20 = 100
        assertEquals("p1", pm.getPlayerId());
        assertEquals("m1", pm.getModuleId());
        assertEquals(ModuleState.ENROLLED, pm.getState());
        assertEquals(0, pm.getLearningProgress());
        assertEquals(0, pm.getAttempts());
        assertEquals(50, pm.getLearningRequired()); // dynamisches Maximum
    }

    @Test
    @DisplayName("addLearning: Progress steigt und wird auf 0–Max (hier 50) geklemmt")
    void addLearningClamped() {
        PlayerModule pm = mkPM("p1", "m1", 6); // (6*5 + 20) = 50

        pm.addLearning(OperatorType.ADDITION, 50);
        assertEquals(50, pm.getLearningProgress());
        assertEquals(ModuleState.IN_PROGRESS, pm.getState());

        pm.addLearning(OperatorType.ADDITION, 1000); // über Maximum
        assertEquals(50, pm.getLearningProgress());

        pm.addLearning(OperatorType.SUBTRACTION, 200); // unter Minimum
        assertEquals(0, pm.getLearningProgress());
    }

    @Test
    @DisplayName("addLearning: ENROLLED wechselt bei >0 Progress nach IN_PROGRESS")
    void stateSwitchOnProgress() {
        PlayerModule pm = mkPM("p1", "m1", 6);
        assertEquals(ModuleState.ENROLLED, pm.getState());

        pm.addLearning(OperatorType.ADDITION, 1);
        assertEquals(ModuleState.IN_PROGRESS, pm.getState());
    }

    @Test
    @DisplayName("markPassed setzt State = PASSED")
    void markPassedWorks() {
        PlayerModule pm = mkPM("p1", "m1", 6);
        pm.markPassed();
        assertEquals(ModuleState.PASSED, pm.getState());
    }

    @Test
    @DisplayName("markFailed setzt State = FAILED und erhöht Attempts")
    void markFailedIncrementsAttempts() {
        PlayerModule pm = mkPM("p1", "m1", 6);
        pm.markFailed();
        assertEquals(ModuleState.FAILED, pm.getState());
        assertEquals(1, pm.getAttempts());

        pm.markFailed();
        assertEquals(2, pm.getAttempts());
    }

    @DisplayName("Dynamisches Maximum: 9 KP --> benötigt 65")
    @Test
    void dynamicMaxWith9CP() {
        PlayerModule pm = mkPM("p1", "mX", 9); // (9*5 + 20) * 1.0 = 65
        assertEquals(65, pm.getLearningRequired());
        pm.addLearning(OperatorType.ADDITION, 1000);
        assertEquals(65, pm.getLearningProgress());
    }

    @Test
    @DisplayName("GameParameters liest module_miniboss_prelearning_factor korrekt (0.75)")
    void minibossPrelearningUsesParam() {
        GameParameters gp = params();
        assertEquals(0.75, gp.getModuleMinibossPrelearningFactor(), 1e-9);
    }

    @Test
    @DisplayName("Prüfungs-Startbonus respektiert den Faktor (16 KP --> Bedarf 80 --> 8 Punkte; kein Reward --> kein Penalty)")
    void grantMinibossExamStartBonus_respectsFactor() {
        GameParameters gp = params();
        ModuleService svc = new ModuleService(new FakeRepo(), "CS_BSC", gp);

        Player p = mkDummyPlayer();
        int granted = svc.grantMinibossExamStartBonus("p1", "m1", p);
        assertEquals(8, granted); // 10% von 80
    }

    @Test
    @DisplayName("Miniboss-Anforderung = 75% der Prüfungsanforderung (16 KP --> 80 --> 60; kein Reward --> kein Penalty)")
    void minibossRequirement_usesPrelearningFactor() {
        GameParameters gp = params();
        ModuleService svc = new ModuleService(new FakeRepo(), "CS_BSC", gp);

        Player p = mkDummyPlayer();
        int req = svc.getMinibossRequiredLearning("p1", "m1", p);
        assertEquals(60, req); // 75% von 80
    }
}
