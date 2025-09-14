package de.uniol.studycards.gui.screens.cardselection;

import java.util.List;

// TODO [ALTE VERSION] An die neue Struktur anpassen
public class CardSelectionViewDummy implements CardSelectionViewInterface {

    @Override
    public void showUnplayedCards(List<String> cardNames) {
        System.out.println("[CardSelectionViewDummy] Ungespielte Karten:");
        cardNames.forEach(c -> System.out.println(" - " + c));
    }

    @Override
    public void showError(String message) {
        System.out.println("[CardSelectionViewDummy][Error] " + message);
    }

    @Override
    public void showCardGameView() {
        System.out.println("[CardSelectionViewDummy] Zurück zum Kartenspiel...");
    }

    @Override
    public void phaseEnded() {
        System.out.println("[CardSelectionViewDummy] Phase ist beendet!");
    }
}
