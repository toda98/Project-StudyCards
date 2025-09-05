package de.uniol.studycards.gui.cardgame;

import de.uniol.studycards.gamelogic.*;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.dto.HandViewModel;

import java.util.List;

public final class CardGamePresenter {
    private final CardGamePresenterInterface view;
    private final TurnManager turnManager;
    private final GameContext ctx;

    public CardGamePresenter(CardGamePresenterInterface view, TurnManager tm, GameContext ctx) {
        this.view = view;
        this.turnManager = tm;
        this.ctx = ctx;
    }

    public void startPhase(CardPhaseType phase, long seed) {
        turnManager.startPhase(ctx, phase, seed);
        HandViewModel vm = turnManager.beginTurn(ctx);
        view.showHand(vm);
        view.askForCardOrder();
    }

    public void onCardOrderChosen(List<Integer> indicesInOrder) {
        try {
            turnManager.playSelectedInOrder(ctx, indicesInOrder);
            view.showCardSelectionView();
        } catch (Exception e) {
            view.showError(e.getMessage());
        }
    }
}
