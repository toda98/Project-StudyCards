package de.uniol.studycards.gui.cardgame;

import de.uniol.studycards.gamelogic.dto.HandViewModel;

public class CardGameViewDummy implements CardGamePresenterInterface {

    @Override
    public void showHand(HandViewModel vm) {
        System.out.println("[CardGameViewDummy] Handkarten:");
        vm.hand().forEach(c ->
                System.out.println(" - " + c.name() +
                        " (Cost=" + c.energyCost() +
                        ", ΔE=" + c.previewDeltaEnergy() +
                        ", ΔS=" + c.previewDeltaStress() +
                        ", Learn=" + c.previewDeltaLearn() + ")"
                )
        );

        System.out.println("Energie: " + vm.energyCurrent() + "/" + vm.energyMax()
                + " | Stress: " + vm.stressCurrent() + "/" + vm.stressMax());
    }

    @Override
    public void showError(String message) {
        System.out.println("[CardGameViewDummy][Error] " + message);
    }

    @Override
    public void askForCardOrder() {
        System.out.println("[CardGameViewDummy] Bitte Kartenreihenfolge wählen (Dummy-Eingabe hier).");
        // Später ersetzt du das durch User-Interaktion; hier kannst du testweise den Presenter direkt triggern.
    }

    @Override
    public void showCardSelectionView() {
        System.out.println("[CardGameViewDummy] Wechsel zur Kartenauswahl...");
    }
}
