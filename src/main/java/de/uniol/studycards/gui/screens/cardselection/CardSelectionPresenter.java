package de.uniol.studycards.gui.screens.cardselection;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.TurnManager;
import de.uniol.studycards.gamelogic.TurnResult;
import de.uniol.studycards.gui.dto.UiCard;
import de.uniol.studycards.gui.screens.cardgame.CardGamePresenter;

import java.util.List;
import java.util.stream.Collectors;

public class CardSelectionPresenter {
    private final CardSelectionViewInterface view;
    private final CardGamePresenter kartenspielPresenter; // um zurück zu navigieren
    private final TurnManager turnManager;
    private final GameContext ctx;

    public CardSelectionPresenter(CardSelectionViewInterface view,
                                  CardGamePresenter kartenspielPresenter,
                                  TurnManager tm, GameContext ctx) {
        this.view = view;
        this.kartenspielPresenter = kartenspielPresenter;
        this.turnManager = tm;
        this.ctx = ctx;
    }

    public void loadUnplayedForSelection() {
        List<UiCard> uiCards = turnManager.getLastUnplayedAsUiCards(ctx);
        List<String> names = uiCards.stream().map(c -> c.name()).collect(Collectors.toList());
        view.showUnplayedCards(names);
    }

    public void onKeepChosen(List<Integer> keepIndices) {
        try {
            TurnResult res = turnManager.endTurnWithKeep(ctx, keepIndices);
            if (res.phaseEnded()) {
                view.phaseEnded();
                return;
            }
            var vm = turnManager.beginTurn(ctx);
            view.showCardGameView();
        } catch (Exception e) {
            view.showError(e.getMessage());
        }
    }
}
