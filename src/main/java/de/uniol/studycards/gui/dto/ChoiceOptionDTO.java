package de.uniol.studycards.gui.dto;

public class ChoiceOptionDTO {
    private final CardEffectLineDTO effect; // null => "kein Effekt"
    private final int probabilityPct;       // 0..100
    private final boolean noEffect;

    public ChoiceOptionDTO(CardEffectLineDTO effect, int probabilityPct) {
        this.effect = effect;
        this.probabilityPct = Math.max(0, Math.min(100, probabilityPct));
        this.noEffect = (effect == null);
    }

    public static ChoiceOptionDTO noEffect(int probabilityPct) {
        return new ChoiceOptionDTO(null, probabilityPct);
    }


    // ---------- Getter & Setter ----------
    public CardEffectLineDTO getEffect() { return effect; }
    public int getProbabilityPct() { return probabilityPct; }
    public boolean isNoEffect() { return noEffect; }
}
