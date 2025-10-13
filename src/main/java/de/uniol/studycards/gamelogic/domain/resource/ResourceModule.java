package de.uniol.studycards.gamelogic.domain.resource;

import de.uniol.studycards.gamelogic.domain.module.Module;
import de.uniol.studycards.gamelogic.common.GameParameters;

/**
 * Learning-progress resource bound to a {@link Module}.
 * Max (required learning) is computed from KP, factor, missing-skill penalty,
 * and difficulty; current starts at 0 and is clamped by {@link Resource}.
 */
public class ResourceModule extends Resource {
    private final String moduleId;

    public ResourceModule(Module module, boolean hasMatchingSkill, GameParameters params) {
        super(calculateMax(module, hasMatchingSkill, params),0);
        this.moduleId = module.getModuleId();
    }

    /**
     * Computes required learning:
     * required = round( (KP * factor + penalty) * difficultyMultiplier )
     */
    private static int calculateMax(Module module, boolean hasMatchingSkill, GameParameters params) {
        int kp = module.getCreditPoints();
        int factor = params.getModuleLearningFactor(); // default 5
        int skillBonus = hasMatchingSkill ? 0 : params.getModuleMissingSkillPenalty(); // +20
        double multiplier = params.getModuleLearningDifficultyMultiplier(); // default 1.0
        return (int) Math.round((kp * factor + skillBonus) * multiplier);
    }

    /**
     * Recomputes the required learning (max) and clamps current if needed.
     */
    public void recomputeMax(Module module, boolean hasMatchingSkill, GameParameters params) {
        int newMax = calculateMax(module, hasMatchingSkill, params);
        setMaxClamped(newMax);
    }


    // ---------- Getter & Setter ----------
    public String getModuleId() { return moduleId; }
}
