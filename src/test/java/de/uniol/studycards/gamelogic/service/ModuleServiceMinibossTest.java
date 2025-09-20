// src/test/java/de/uniol/studycards/gamelogic/service/ModuleServiceMinibossTest.java
package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.GameParametersTest;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.Module;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ModuleServiceMinibossTest {
    static final class FakeRepo extends DataRepository {
        FakeRepo() { super(null); }
        @Override public List<Module> loadModulesForFieldOfStudy(String field) throws SQLException {
            return List.of(new Module("m1","Testmodul",16, List.of(), null)); // 16*5 + 20 = 100 required
        }
        @Override public Map<String, Map<String,Integer>> loadSkillRewardsPerModule() throws SQLException {
            return Map.of("m1", Map.of("s1", 3)); // Belohnung bei bestandener Prüfung
        }
    }

    private Player mkPlayerWithSkillS1(int current) {
        Skill s1 = new Skill("s1", "Skill 1", 10, current, SkillType.SUBJECT_SPECIFIC);
        Player p = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 3, 3),
                new ResourcePlayer(ResourceType.STRESS, 10, 0)
        );
        p.setSkillSet(new Skill[]{ s1 });
        return p;
    }

    @Test
    @DisplayName("GameParameters: exam-start bonus factor is loaded")
    void paramsLoadsStartBonusFactor() {
        GameParameters gp = GameParametersTest.create();
        assertEquals(0.10, gp.getModuleMinibossExamStartBonusFactor(), 1e-9);
        assertEquals(0.60, gp.getModuleMinibossPrelearningFactor(), 1e-9);
    }

    @Test
    @DisplayName("Miniboss requirement and exam-start bonus correctly calculated & idempotent")
    void minibossRequirementAndStartBonus() {
        GameParameters gp = GameParametersTest.create();
        ModuleService svc = new ModuleService(new FakeRepo(), "CS_BSC", gp);
        Player player = mkPlayerWithSkillS1(0);

        int req = svc.getMinibossRequiredLearning("p1", "m1", player);
        assertEquals(60, req);

        int granted = svc.grantMinibossExamStartBonus("p1", "m1", player);
        assertEquals(10, granted);

        int again = svc.grantMinibossExamStartBonus("p1", "m1", player);
        assertEquals(0, again);
    }

    @Test
    @DisplayName("Test: Reward with diminishing returns + Miniboss Extra (+1) is applied correctly.")
    void passExamAppliesSkillRewardsWithDiminishingReturnsAndMinibossExtra() {
        GameParameters gp = GameParametersTest.create();
        ModuleService svc = new ModuleService(new FakeRepo(), "CS_BSC", gp);

        Player player = mkPlayerWithSkillS1(1); // in [0..2] --> cap 3
        String pid = "p1", mid = "m1";

        svc.registerForExam(pid, mid, player);
        int bonus = svc.grantMinibossExamStartBonus(pid, mid, player);
        svc.applyLearning(pid, mid, player, OperatorType.ADDITION, 90);

        ModuleService.ExamResult res = svc.evaluateExamResult(
                pid, mid, new ModuleService.ExamContext(0,0,0,0,0.0), player, Map.of()
        );
        assertTrue(res.passed(), "Prüfung sollte bestanden sein");
        assertEquals(5, player.getSkillById("s1").getSkillCurrentValue());
    }
}
