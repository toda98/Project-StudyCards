package de.uniol.studycards.gamelogic.domain.card;

/**
 * Base type for cards, holding common metadata:
 * identifier, display name, description, and applicable phases.
 * Intended to be extended by concrete card types.
 */
public abstract class Card {
    private String cardId;
    private String cardName;
    private String cardDescription;
    private CardPhaseType[] cardPhaseType;


    // ---------- Getter & Setter ----------
    public String getCardId() { return cardId; }
    public void setCardId(String cardId) { this.cardId = cardId; }
    public String getCardName() { return cardName; }
    public void setCardName(String cardName) { this.cardName = cardName; }
    public String getCardDescription() { return cardDescription; }
    public void setCardDescription(String cardDescription) { this.cardDescription = cardDescription; }
    public CardPhaseType[] getCardPhaseType() { return cardPhaseType; }
    public void setCardPhaseType(CardPhaseType[] cardPhaseType) { this.cardPhaseType = cardPhaseType; }
}
