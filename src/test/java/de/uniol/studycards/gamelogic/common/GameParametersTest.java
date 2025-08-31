package de.uniol.studycards.gamelogic.common;

import java.util.HashMap;
import java.util.Map;

public final class GameParametersTest {

    private GameParametersTest() {}

    public static GameParameters create() {
        Map<String, Double> m = new HashMap<>();
        m.put("player_max_hand_cards", 6d);
        m.put("boss_max_active_cards", 2d);
        m.put("eventcard_active_limit", 2d);
        m.put("event_global_active_limit", 2d);
        m.put("player_card_effect_multiplier", 1d);
        m.put("boss_card_effect_multiplier", 1d);
        m.put("event_card_effect_multiplier", 1d);
        m.put("module_miniboss_prelearning_factor", 0.6);
        m.put("module_miniboss_exam_start_bonus_factor", 0.1);
        m.put("module_learning_factor", 5d);
        m.put("module_missing_skill_penalty", 20d);
        m.put("module_learning_difficulty_multiplier", 1.0);
        m.put("deck_player_size", 20d);
        m.put("event_spawn_probability", 0.1d);
        m.put("player_start_energy", 10d);
        m.put("player_stress_limit", 100d);
        m.put("player_energy_per_turn", 1d);
        m.put("player_stress_increase_rate", 1d);
        m.put("phase_lecture_rounds", 3d);
        m.put("phase_exam_rounds", 1d);
        m.put("phase_lecture_free_rounds", 1d);
        m.put("phase_retake_exam_rounds", 1d);
        m.put("phase_turns_per_round", 15d);
        return new GameParameters(m);
    }

    public static GameParameters createForDeck(int deckPlayerSize, int playerMaxHandCards) {
        Map<String, Double> m = new HashMap<>();
        m.put("player_max_hand_cards", (double) playerMaxHandCards);
        m.put("boss_max_active_cards", 2d);
        m.put("eventcard_active_limit", 2d);
        m.put("event_global_active_limit", 2d);
        m.put("player_card_effect_multiplier", 1d);
        m.put("boss_card_effect_multiplier", 1d);
        m.put("event_card_effect_multiplier", 1d);
        m.put("module_miniboss_prelearning_factor", 0.6);
        m.put("module_miniboss_exam_start_bonus_factor", 0.1);
        m.put("module_learning_factor", 5d);
        m.put("module_missing_skill_penalty", 20d);
        m.put("module_learning_difficulty_multiplier", 1.0);
        m.put("deck_player_size", (double) deckPlayerSize);
        m.put("event_spawn_probability", 0.1d);
        m.put("player_start_energy", 10d);
        m.put("player_stress_limit", 100d);
        m.put("player_energy_per_turn", 1d);
        m.put("player_stress_increase_rate", 1d);
        m.put("phase_lecture_rounds", 3d);
        m.put("phase_exam_rounds", 1d);
        m.put("phase_lecture_free_rounds", 1d);
        m.put("phase_retake_exam_rounds", 1d);
        m.put("phase_turns_per_round", 15d);
        return new GameParameters(m);
    }
}
