package de.uniol.studycards.gui.screens.cardgame;



import de.uniol.studycards.gui.screencomponents.bosscard.BossCardVM;
import de.uniol.studycards.gui.screencomponents.module.ModuleProgressVM;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;

import java.util.List;

public interface ICardGameView {

    // ---------- Wire-up ----------
    void setPresenter(CardGamePresenter presenter);

    // ---------- Layout/Containers ----------
    void showModules(List<ModuleProgressVM> modules);
    void showPlayerHand(List<PlayerCardVM> hand);
    void showSelectedCards(List<PlayerCardVM> selected);
    void showBossCards(List<BossCardVM> bosses);

    // ---------- Status ----------
    void setPhase(String phase);
    void setRound(int round);

    /** Setzt Stress-UI (Label + ProgressBar). */
    void setStress(int current, int max);

    /** Setzt Energie-UI (Label + Sternchen/Flow). */
    void setEnergy(int current, int max);

    // ---------- Effekt-Zusammenfassung ----------
    void setEffectSummary(String text);

    // ---------- Detail-Preview rechts (eine große Karte anzeigen) ----------
    void setDetailPreview(PlayerCardVM vm);
    void setDetailPreview(BossCardVM vm);
    void clearDetailPreview();

    // ---------- Messages ----------
    void showInfo(String message);
    void showError(String message);
}
