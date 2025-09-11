package de.uniol.studycards.app;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.DatabaseManager;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

public class ClientApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        DatabaseManager dbm = new DatabaseManager("E:/JavaProjects/studycards.db");
        DataRepository repo = new DataRepository(dbm);
        GameService gameService = new GameService(repo);

        // SceneManager mit GameService übergeben
        SceneManager sceneManager = new SceneManager(primaryStage, gameService);

        // Erste View anzeigen --> später zu MAIN_MENU ändern, sobald dieser implementiert wurde
        sceneManager.show(SceneId.PLAYER_NAME_INPUT, "StudyCards");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
