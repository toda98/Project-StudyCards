package de.uniol.studycards.gui.playernameinput;

import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.scene.SceneManager;

import java.util.Objects;

public class PlayerNameInputPresenter {

    private final IPlayerNameInputView view;
    private final GameService gameService;
    private final SceneManager sceneManager;

    public PlayerNameInputPresenter(IPlayerNameInputView view,
                                    GameService gameService,
                                    SceneManager sceneManager) {
        this.view = Objects.requireNonNull(view);
        this.gameService = Objects.requireNonNull(gameService);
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
        Player player = gameService.createDefaultPlayerFromParams();
        player.setPlayerName(name);

        view.showInfo("Name übernommen: " + name);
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
