package de.uniol.studycards.gui.scene;

import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.screens.playernameinput.PlayerNameInputController;
import de.uniol.studycards.gui.screens.playernameinput.PlayerNameInputPresenter;
import de.uniol.studycards.gui.shared.GuiState;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

public final class SceneManager {

    private final Stage primaryStage;
    private final GameService gameService;
    private final GuiState guiState;
    private final AppFacade appFacade;

    private final Map<SceneId, Parent> cache = new EnumMap<>(SceneId.class);
    private final Map<SceneId, Supplier<Parent>> builders = new EnumMap<>(SceneId.class);

    public SceneManager(Stage primaryStage, GameService gameService,
                        GuiState guiState, AppFacade appFacade) {
        this.primaryStage = primaryStage;
        this.gameService = gameService;
        this.guiState = guiState;
        this.appFacade = appFacade;

        builders.put(SceneId.PLAYER_NAME_INPUT, this::buildPlayerNameInput);
    }

    public void show(SceneId id, String title) throws IOException {
        var supplier = builders.get(id);
        if (supplier == null) throw new IOException("Keine View registriert für " + id);

        try {
            Parent root = cache.computeIfAbsent(id, sid -> supplier.get());
            Scene scene = primaryStage.getScene();
            if (scene == null) {
                scene = new Scene(root);
                primaryStage.setScene(scene);
            } else {
                scene.setRoot(root);
            }
            if (title != null) primaryStage.setTitle(title);
            primaryStage.setResizable(false);
            primaryStage.show();
        } catch (Exception e) {
            throw new IOException("Fehler beim Anzeigen von " + id + ": " + e.getMessage(), e);
        }
    }

    private Parent buildPlayerNameInput() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/screens/playernameinput/PlayerNameInputView.fxml"
            ));
            Parent root = loader.load();

            PlayerNameInputController controller = loader.getController();
            PlayerNameInputPresenter presenter =
                    new PlayerNameInputPresenter(guiState, appFacade, controller, this);
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte PlayerNameInputView nicht laden.", e);
        }
    }
}
