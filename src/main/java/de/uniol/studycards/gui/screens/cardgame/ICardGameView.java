package de.uniol.studycards.gui.screens.cardgame;

import de.uniol.studycards.gui.screencomponents.bosscard.BossCardVM;
import de.uniol.studycards.gui.screencomponents.module.ModuleProgressVM;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;
import javafx.collections.ObservableList;

public interface ICardGameView {
    void setPresenter(CardGamePresenter presenter);

    void showInfo(String message);
    void showError(String message);

    void bindHandCards(ObservableList<PlayerCardVM> hand);
    void bindSelectedCards(ObservableList<PlayerCardVM> selected);
    void bindBossCards(ObservableList<BossCardVM> bosses);
    void bindModules(ObservableList<ModuleProgressVM> modules);

    void setPhase(String phase);
    void setRound(int round);

    void setStress(int current, int max);
    void setEnergy(int current, int max);
    void setEnergyPreview(int current, int max, int selectedCost);

    void setEffectSummary(String text);

    void setDetailPreview(PlayerCardVM vm);
    void setDetailPreview(BossCardVM vm);
    void setDetailPreview(ModuleProgressVM vm);
    void clearDetailPreview();

    void setModuleLpBreakdown(String text);

    void triggerEnergyBlink();
    void triggerSelectedCardsBlink();
}
