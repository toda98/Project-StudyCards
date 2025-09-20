package de.uniol.studycards.gamelogic.common;

import java.util.Map;

/**
 * Immutable snapshot of global, DB-driven game configuration.
 *
 * <p>
 * This class centralizes tunable parameters that influence deck building,
 * card play, learning mechanics, phase lengths, and probabilities across the
 * whole game. It is designed to be created once per game session (or cache
 * refresh) and then passed into services that require access to these values.
 * </p>
 *
 * <h3>Notable semantics</h3>
 * <ul>
 *   <li><b>miniboss_prelearning_factor</b> – fraction of a module’s required learning that is granted
 *       as pre-learning when its miniboss is beaten (e.g. {@code 0.75} --> 75%).</li>
 *   <li><b>module_learning_factor/missing_skill_penalty/difficulty_multiplier</b> – parameters used to compute
 *       a module’s required learning: {@code (credits * factor + penaltyIfMissingSkill) * multiplier}.</li>
 *   <li><b>player_max_hand_cards</b> – hand size when drawing; <b>deck_player_size</b> – maximum deck size for a phase.</li>
 *   <li><b>event_spawn_probability</b> – probability in {@code [0,1]} used by event triggers.</li>
 * </ul>
 */
public class GameParameters {
    private final int playerMaxHandCards;
    private final int bossMaxActiveCards;
    private final int eventcardActiveLimit;
    private final int eventGlobalActiveLimit;
    private final double playerCardEffectMultiplier;
    private final double bossCardEffectMultiplier;
    private final double eventCardEffectMultiplier;
    private final double moduleMinibossPrelearningFactor;
    private final double moduleMinibossExamStartBonusFactor;
    private final int moduleLearningFactor;
    private final int moduleMissingSkillPenalty;
    private final double moduleLearningDifficultyMultiplier;
    private final int deckPlayerSize;
    private final double eventSpawnProbability;
    private final int playerStartEnergy;
    private final int playerStressLimit;
    private final int playerEnergyPerTurn;
    private final double playerStressIncreaseRate;
    private final int phaseLectureRounds;
    private final int phaseExamRounds;
    private final int phaseLectureFreeRounds;
    private final int phaseRetakeExamRounds;
    private final int phaseTurnsPerRound;


    /**
     * Constructs a new {@code GameParameters} instance from a string --> double map.
     *
     * @param hashMap parameter values loaded from persistence (expected to contain all keys listed in the class documentation)
     * @throws NullPointerException if any required key is missing in {@code hashMap}
     */
    public GameParameters(Map<String, Double> hashMap) {
        this.playerMaxHandCards = hashMap.get("player_max_hand_cards").intValue();
        this.bossMaxActiveCards = hashMap.get("boss_max_active_cards").intValue();
        this.eventcardActiveLimit = hashMap.get("eventcard_active_limit").intValue();
        this.eventGlobalActiveLimit = hashMap.get("event_global_active_limit").intValue();
        this.playerCardEffectMultiplier = hashMap.get("player_card_effect_multiplier");
        this.bossCardEffectMultiplier = hashMap.get("boss_card_effect_multiplier");
        this.eventCardEffectMultiplier = hashMap.get("event_card_effect_multiplier");
        this.moduleMinibossPrelearningFactor = hashMap.get("module_miniboss_prelearning_factor");
        this.moduleMinibossExamStartBonusFactor = hashMap.get("module_miniboss_exam_start_bonus_factor");
        this.moduleLearningFactor = hashMap.get("module_learning_factor").intValue();
        this.moduleMissingSkillPenalty = hashMap.get("module_missing_skill_penalty").intValue();
        this.moduleLearningDifficultyMultiplier = hashMap.get("module_learning_difficulty_multiplier");
        this.deckPlayerSize = hashMap.get("deck_player_size").intValue();
        this.eventSpawnProbability = hashMap.get("event_spawn_probability");
        this.playerStartEnergy = hashMap.get("player_start_energy").intValue();
        this.playerStressLimit = hashMap.get("player_stress_limit").intValue();
        this.playerEnergyPerTurn = hashMap.get("player_energy_per_turn").intValue();
        this.playerStressIncreaseRate = hashMap.get("player_stress_increase_rate");
        this.phaseLectureRounds = hashMap.get("phase_lecture_rounds").intValue();
        this.phaseExamRounds = hashMap.get("phase_exam_rounds").intValue();
        this.phaseLectureFreeRounds = hashMap.get("phase_lecture_free_rounds").intValue();
        this.phaseRetakeExamRounds = hashMap.get("phase_retake_exam_rounds").intValue();
        this.phaseTurnsPerRound = hashMap.get("phase_turns_per_round").intValue();
    }

    // Getter
    public int getPlayerMaxHandCards() { return playerMaxHandCards; }
    public int getBossMaxActiveCards() { return bossMaxActiveCards; }
    public int getEventcardActiveLimit() { return eventcardActiveLimit; }
    public int getEventGlobalActiveLimit() { return eventGlobalActiveLimit; }
    public double getPlayerCardEffectMultiplier() { return playerCardEffectMultiplier; }
    public double getBossCardEffectMultiplier() { return bossCardEffectMultiplier; }
    public double getEventCardEffectMultiplier() { return eventCardEffectMultiplier; }
    public double getModuleMinibossPrelearningFactor() { return moduleMinibossPrelearningFactor; }
    public double getModuleMinibossExamStartBonusFactor() { return moduleMinibossExamStartBonusFactor; }
    public int getModuleLearningFactor() { return moduleLearningFactor; }
    public int getModuleMissingSkillPenalty() { return moduleMissingSkillPenalty; }
    public double getModuleLearningDifficultyMultiplier() { return moduleLearningDifficultyMultiplier; }
    public int getDeckPlayerSize() { return deckPlayerSize; }
    public double getEventSpawnProbability() { return eventSpawnProbability; }
    public int getPlayerStartEnergy() { return playerStartEnergy; }
    public int getPlayerStressLimit() { return playerStressLimit; }
    public int getPlayerEnergyPerTurn() { return playerEnergyPerTurn; }
    public double getPlayerStressIncreaseRate() { return playerStressIncreaseRate; }
    public int getPhaseLectureRounds() { return phaseLectureRounds; }
    public int getPhaseExamRounds() { return phaseExamRounds; }
    public int getPhaseLectureFreeRounds() { return phaseLectureFreeRounds; }
    public int getPhaseRetakeExamRounds() { return phaseRetakeExamRounds; }
    public int getPhaseTurnsPerRound() { return phaseTurnsPerRound; }
}