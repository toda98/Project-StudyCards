package de.uniol.studycards.gui.screens.choosefieldofstudy;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.FieldOfStudyDTO;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;

import java.util.List;
import java.util.Objects;

public class FieldOfStudyPresenter {

    private final AppFacade appFacade;
    private final IFieldOfStudyView view;
    private final SceneManager sceneManager;

    public FieldOfStudyPresenter(AppFacade appFacade,
                                 IFieldOfStudyView view,
                                 SceneManager sceneManager) {
        this.appFacade = Objects.requireNonNull(appFacade);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        List<FieldOfStudyDTO.Item> items = appFacade.listFieldOfStudyItems();
        view.setItems(items);
    }


    // ---------- Actions: Buttons ----------
    public void onConfirmButton() {
        String selectedId = view.getSelectedId();
        if (selectedId == null || selectedId.isBlank()) {
            view.showError("Bitte wähle ein Studienfach aus.");
            return;
        }

        PlayerDTO dto = appFacade.getPlayerDtoOrNull();
        if (dto == null) {
            view.showError("Kein Spieler vorhanden. Bitte zuerst einen Namen anlegen.");
            sceneManager.back();
            return;
        }

        boolean ok = appFacade.chooseFieldOfStudyById(dto, selectedId);
        if (!ok) {
            view.showError("Studienfach konnte nicht gesetzt werden.");
            return;
        }

        try {
            sceneManager.navigateTo(SceneId.CHARACTER_RATING, "Charaktereigenschaften bewerten");
        } catch (Exception e) {
            view.showError("Navigation fehlgeschlagen: " + e.getMessage());
        }
    }

    public void onBackButton() { sceneManager.back(); }

    public void onHelpButton() {
        // TODO Fürs erste so, später mit dem internen Wiki mit Erklärungen
        view.showInfo("Wähle eines der angezeigten Studienfächer aus. "
                + "Per Doppelklick oder über „Bestätigen“ übernimmst du die Auswahl.");
    }
}
