package de.uniol.studycards.app;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.DatabaseManager;
import de.uniol.studycards.gamelogic.GameService;

import java.io.Console;

public class MainApp {

    // "E:/JavaProjects/studycards.db"

    public static void main(String[] args) {
        DatabaseManager dbm = new DatabaseManager("E:/JavaProjects/studycards.db");

        DataRepository repo = new DataRepository(dbm);
        GameService gameService = new GameService(repo);

        //ConsoleTestMethods.methodAllPlayerCards(gameService);
        //ConsoleTestMethods.methodBuiildDeck(gameService);
        //ConsoleTestMethods.methodTestChoiceGroup(gameService);
        //ConsoleTestMethods.methodDebugChoiceGroups(gameService);
        ConsoleTestMethods.methodChooseFieldOfStudy(gameService);
    }
}
