package de.uniol.studycards.gui.screens.playernameinput;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.shared.GuiState;

import java.util.Objects;

public class PlayerNameInputPresenter {
    private final GuiState state;
    private final AppFacade app;
    private final IPlayerNameInputView view;
    private final SceneManager sceneManager;

    public PlayerNameInputPresenter(GuiState state, AppFacade app,
                                    IPlayerNameInputView view,
                                    SceneManager sceneManager) {
        this.state = Objects.requireNonNull(state);
        this.app = Objects.requireNonNull(app);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        if (state.getPlayer() == null) state.setPlayer(new PlayerDTO());
    }

    public void onConfirmButton() {
        PlayerDTO dto = state.getPlayer();
        dto.setName(trimOrNull(view.getNameInput()));
        if (dto.getName() == null || dto.getName().length() < 3) {
            view.showError("Bitte gib einen Spielernamen mit mindestens 3 Zeichen ein.");
            return;
        }

        // Spieler im GameService anlegen
        app.createPlayerFromDto(dto, state);

        view.showInfo("Name übernommen: " + dto.getName());
        view.clearInput();

        // TODO: Navigation zur nächsten View
        // sceneManager.show(SceneId.FIELD_SELECTION, "Fach auswählen");
    }

    public void onBackButton() {
        view.showInfo("Zurück.");
        // TODO: Navigation zurück
    }

    public void onHelpButton() {
        view.showInfo("Gib deinen Spielernamen ein und bestätige mit Enter oder „Bestätigen“.");
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
