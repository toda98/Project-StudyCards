package de.uniol.studycards.app;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.DatabaseManager;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

public class ClientApp extends Application {

    private static final String dbFilePath = "E:/JavaProjects/studycards.db";

    @Override
    public void start(Stage primaryStage) throws Exception {
        DatabaseManager dbm = new DatabaseManager(dbFilePath);
        DataRepository repo = new DataRepository(dbm);
        GameService gameService = new GameService(repo);
        AppFacade appFacade = new AppFacade(gameService);

        // SceneManager mit GameService übergeben
        SceneManager sceneManager = new SceneManager(primaryStage, appFacade);

        // Startscreen --> später zu MAIN_MENU ändern, sobald dieser implementiert wurde
        sceneManager.show(SceneId.PLAYER_NAME_INPUT, "StudyCards");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
