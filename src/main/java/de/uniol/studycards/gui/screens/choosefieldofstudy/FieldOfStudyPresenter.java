package de.uniol.studycards.gui.screens.choosefieldofstudy;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.dto.FieldOfStudyDTO;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.shared.GuiState;

import java.util.ArrayList;
import java.util.Objects;

public class FieldOfStudyPresenter {

    private final GuiState state;
    private final AppFacade appFacade;
    private final IFieldOfStudyView view;
    private final SceneManager sceneManager;

    public FieldOfStudyPresenter(GuiState state,
                                 AppFacade appFacade,
                                 IFieldOfStudyView view,
                                 SceneManager sceneManager) {
        this.state = Objects.requireNonNull(state);
        this.appFacade = Objects.requireNonNull(appFacade);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        if (state.getPlayer() == null) state.setPlayer(new PlayerDTO());

        var items = appFacade.listFieldOfStudyItems();
        view.setItems(items);
    }

    public void onConfirm() {
        String selectedId = view.getSelectedId();
        if (selectedId == null || selectedId.isBlank()) {
            view.showError("Bitte wähle ein Studienfach aus.");
            return;
        }

        PlayerDTO dto = state.getPlayer();
        boolean ok = appFacade.chooseFieldOfStudyById(dto, selectedId);
        if (!ok) {
            view.showError("Studienfach konnte nicht gesetzt werden.");
        }

        try {
            sceneManager.navigateTo(SceneId.SKILL_OVERVIEW, "Skillübersicht");
        } catch (Exception e) {
            view.showError("Navigation fehlgeschlagen: " + e.getMessage());
        }
    }

    public void onBack() { sceneManager.back(); }

    public void onHelp() {
        // TODO Fürs erste so, später mit dem internen Wiki mit Erklärungen
        view.showInfo("Wähle eines der angezeigten Studienfächer aus. "
                + "Per Doppelklick oder über „Bestätigen“ übernimmst du die Auswahl.");
    }
}
