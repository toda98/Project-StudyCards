package de.uniol.studycards.gamelogic.common;

import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceGroup;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceOption;

import java.util.ArrayList;
import java.util.List;

/**
 * Diese Klasse ist nur für Konsolentests nützlich.
 */
public final class EffectText {
    private EffectText() {}

    public static String readableEffect(Effect eff) {
        if (eff == null) return "(kein Effekt)";
        OperatorType op = eff.getOperatorType() != null ? eff.getOperatorType() : OperatorType.ADDITION;
        String sign = switch (op) {
            case ADDITION -> "+";
            case SUBTRACTION -> "-";
            case MULTIPLICATION -> "*";
            case DIVISION -> "/";
            default -> "";
        };
        return sign + eff.getEffectValue() + " " + eff.getAffectedResourceType();
    }

    /** Für die Hand/Preview: zeigt die möglichen Outcomes inkl. Prozent. */
    public static String summarizeChoiceGroup(EffectChoiceGroup g) {
        double total = 0.0;
        for (EffectChoiceOption o : g.getOptions()) total += o.getProbability();

        List<String> parts = new ArrayList<>();
        for (EffectChoiceOption o : g.getOptions()) {
            double pct = (o.getProbability() / total) * 100.0;
            int rounded = (int)Math.round(pct);
            parts.add(readableEffect(o.getEffect()) + " (" + rounded + "%)");
        }
        return String.join(" oder ", parts);
    }
}
