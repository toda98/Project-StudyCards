package de.uniol.studycards.gui.screens.cardgame;

public class CardGameController implements ICardGameView {

    private CardGamePresenter presenter;

    @Override
    public void setPresenter(CardGamePresenter presenter){
        this.presenter = presenter;
    }

    @Override
    public void showInfo(String message){

    }

    @Override
    public void showError(String message){

    }
}
