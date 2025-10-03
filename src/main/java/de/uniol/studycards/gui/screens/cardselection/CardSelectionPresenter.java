package de.uniol.studycards.gui.screens.cardselection;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.CardDTO;
import de.uniol.studycards.gui.dto.CardEffectLineDTO;
import de.uniol.studycards.gui.dto.enums.OperatorTypeDTO;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;
import javafx.application.Platform;

import java.util.*;
import java.util.stream.Collectors;

public class CardSelectionPresenter {
    private final AppFacade appFacade;
    private final ICardSelectionView view;
    private final SceneManager sceneManager;

    public CardSelectionPresenter(AppFacade appFacade, ICardSelectionView view, SceneManager sceneManager) {
        this.appFacade = appFacade;
        this.view = view;
        this.sceneManager = sceneManager;
        this.view.setPresenter(this);
        this.appFacade.registerCardSelectionResumeHook(this::onResume);
    }

    public void onInit() {
        onResume();
    }

    public void onConfirmKeep(List<Integer> keepIndices) {
        appFacade.processCardSelection(keepIndices);
        sceneManager.showCardGame();
        Platform.runLater(appFacade::notifyCardGameResumeRequested);
    }

    public void onResume() {
        List<CardDTO> unplayed = appFacade.getUnplayedHandCachedFirst();

        List<PlayerCardVM> vms = unplayed.stream()
                .map(dto -> new PlayerCardVM(
                        dto.getCardId(),
                        dto.getName(),
                        dto.getEnergyCost(),
                        dto.getDescription(),
                        dto.getEffects().stream()
                                .map(CardEffectLineDTO::toString)
                                .collect(Collectors.joining("\n")),
                        dto.getImagePath()
                ))
                .toList();

        view.showKeepableCards(vms);
        view.setConfirmCounter(0, vms.size());
    }
}
