package de.uniol.studycards.gamelogic.domain.card;

/**
 * Base type for cards, holding common metadata:
 * identifier, display name, description, and applicable phases.
 * Intended to be extended by concrete card types.
 */
abstract class Card {
    private String cardID;
    private String cardName;
    private String cardDescription;
    private CardPhaseType[] cardPhaseType;

    public String getCardId() { return cardID; }
    public void setCardId(String cardId) { this.cardID = cardId; }
    public String getCardName() { return cardName; }
    public void setCardName(String cardName) { this.cardName = cardName; }
    public String getCardDescription() { return cardDescription; }
    public void setCardDescription(String cardDescription) { this.cardDescription = cardDescription; }
    public CardPhaseType[] getCardPhaseType() { return cardPhaseType; }
    public void setCardPhaseType(CardPhaseType[] cardPhaseType) { this.cardPhaseType = cardPhaseType; }
}
