package de.uniol.studycards.gui.screens.cardgame;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.scene.SceneManager;

public class CardGamePresenter {

    private final AppFacade appFacade;
    private final ICardGameView view;
    private final SceneManager sceneManager;


    public CardGamePresenter(AppFacade appFacade, ICardGameView view, SceneManager sceneManager) {
        this.appFacade = appFacade;
        this.view = view;
        this.sceneManager = sceneManager;
    }

    public void onInit(){

    }
}
