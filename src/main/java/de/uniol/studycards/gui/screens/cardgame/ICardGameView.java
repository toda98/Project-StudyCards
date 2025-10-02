package de.uniol.studycards.gui.screens.cardgame;



import de.uniol.studycards.gui.screencomponents.bosscard.BossCardVM;
import de.uniol.studycards.gui.screencomponents.module.ModuleProgressVM;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;
import javafx.collections.ObservableList;

public interface ICardGameView {

    // ---------- Wire-up ----------
    void setPresenter(CardGamePresenter presenter);


    // ---------- Bindings ----------
    void bindHandCards(ObservableList<PlayerCardVM> hand);
    void bindSelectedCards(ObservableList<PlayerCardVM> selected);
    void bindBossCards(ObservableList<BossCardVM> bosses);
    void bindModules(ObservableList<ModuleProgressVM> modules);


    // ---------- GameStatus ----------
    void setPhase(String phase);
    void setRound(int round);


    // ---------- PlayerStatus ----------
    void setStress(int current, int max);
    void setEnergy(int current, int max);
    void setEnergyPreview(int current, int max, int selectedCost);


    // ---------- Effect-Zusammenfassung ----------
    void setEffectSummary(String text);


    // ---------- Detail-Preview (rechts) ----------
    void setDetailPreview(PlayerCardVM vm);
    void setDetailPreview(BossCardVM vm);
    void setDetailPreview(ModuleProgressVM vm);
    void clearDetailPreview();


    // ---------- Lernfortschritt-Breakdown ----------
    void setModuleLpBreakdown(String text);


    // ---------- Messages ----------
    void showInfo(String message);
    void showError(String message);


    // ---------- GUI Visuals ----------
    void triggerEnergyBlink();
    void triggerSelectedCardsBlink();
}
