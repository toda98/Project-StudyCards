package de.uniol.studycards.gui.screens.playernameinput;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;

import java.util.Objects;

public class PlayerNameInputPresenter {
    private final AppFacade app;
    private final IPlayerNameInputView view;
    private final SceneManager sceneManager;

    public PlayerNameInputPresenter(AppFacade app,
                                    IPlayerNameInputView view,
                                    SceneManager sceneManager) {
        this.app = Objects.requireNonNull(app);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
    }

    public void onConfirmButton() {
        String name = trimOrNull(view.getNameInput());
        if (name == null || name.length() < 3) {
            view.showError("Bitte gib einen Spielernamen mit mindestens 3 Zeichen ein.");
            return;
        }

        // Spieler im GameService anlegen
        PlayerDTO dto = new PlayerDTO();
        dto.setName(name);

        app.createPlayerFromDto(dto);

        view.clearInput();

        try {
            sceneManager.navigateTo(SceneId.CHOOSE_FIELD_OF_STUDY, "Studienfach wählen");
        } catch (Exception e) {
            view.showError("Navigation fehlgeschlagen: " + e.getMessage());
        }
    }

    public void onBackButton() {
        view.showInfo("Zurück.");
        // TODO: Navigation zurück --> später zum Hauptmenü
    }

    public void onHelpButton() {
        // TODO Fürs erste so, später mit dem internen Wiki mit Erklärungen
        view.showInfo("Gib deinen Spielernamen ein und bestätige mit Enter oder „Bestätigen“.");
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
