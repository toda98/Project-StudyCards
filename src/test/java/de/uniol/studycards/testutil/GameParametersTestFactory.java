package de.uniol.studycards.testutil;

import de.uniol.studycards.gamelogic.common.GameParameters;

import java.util.HashMap;
import java.util.Map;

public final class GameParametersTestFactory {

    private GameParametersTestFactory() {}

    public static GameParameters create(int deckPlayerSize, int playerMaxHandCards) {
        Map<String, Double> m = new HashMap<>();
        // Pflichtwerte für deinen GameParameters(Map<String, Double>)-Konstruktor:
        m.put("player_max_hand_cards", (double) playerMaxHandCards);
        m.put("boss_max_active_cards", 2d);
        m.put("eventcard_active_limit", 2d);
        m.put("event_global_active_limit", 2d);
        m.put("player_card_effect_multiplier", 1d);
        m.put("boss_card_effect_multiplier", 1d);
        m.put("event_card_effect_multiplier", 1d);
        m.put("module_learning_difficulty_multiplier", 1d);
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
