package de.uniol.studycards.gui.screens.cardgame;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.screencomponents.bosscard.BossCardVM;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;

import java.util.List;

public class CardGamePresenter {

    private final AppFacade appFacade;
    private final ICardGameView view;
    private final SceneManager sceneManager;

    public CardGamePresenter(AppFacade appFacade, ICardGameView view, SceneManager sceneManager) {
        this.appFacade = appFacade;
        this.view = view;
        this.sceneManager = sceneManager;
        this.view.setPresenter(this);
    }

    /** Wird vom Controller nach initialize() aufgerufen. */
    public void onInit() {
        // TODO: Hier später echten Initialzustand aus GameService laden.
        // Vorläufige, neutrale Defaults:
        view.setPhase("—");
        view.setRound(1);
        view.setStress(0, 100);
        view.setEnergy(0, 10);
        view.setEffectSummary("");

        view.showModules(List.of());
        view.showBossCards(List.of());
        view.showSelectedCards(List.of());
        view.showPlayerHand(List.of());
        view.clearDetailPreview();
    }

    // Beispiel-Hooks für UI-Aktionen (später befüllen)
    public void onEndTurnClicked() {
        // TODO: Spielzug beenden -> GameService -> dann View aktualisieren
    }

    public void onHelpClicked() {
        view.showInfo("Hilfe kommt später 🙂");
    }

    public void onOptionsClicked() {
        view.showInfo("Optionen folgen.");
    }

    // Optional: Preview-API, die der Controller beim Hover/Klick aufruft
    public void onCardHovered(PlayerCardVM vm) { view.setDetailPreview(vm); }
    public void onCardHovered(BossCardVM vm)   { view.setDetailPreview(vm); }
    public void onCardHoverExit()              { view.clearDetailPreview(); }

    // Navigation zur CardSelectionView (ex-Overlay)
    public void openCardSelection() {
        // TODO: sceneManager.showCardSelection(); // abhängig von deinem Router
    }
}
