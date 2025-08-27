package de.uniol.studycards.app;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.DatabaseManager;
import de.uniol.studycards.gamelogic.service.GameService;

/**
 * Application entry point for manual console testing of the game logic.
 * Wires the repository and service and then runs selected console demo methods.
 *
 * <p><strong>Note:</strong> The database path is currently hard-coded.
 * Externalize it via program arguments, environment variables, or a config file for production use.</p>
 */
public class MainApp {

    /** In-memory player identifier used as the key for the star-selection cache inside GameService. */
    private static String dummy = "dummy";

    /**
     * Bootstraps the data layer and game service, then executes console demos.
     * Adjust the database path and toggle the demo calls as needed.
     */
    // "E:/JavaProjects/studycards.db"
    public static void main(String[] args) {
        DatabaseManager dbm = new DatabaseManager("E:/JavaProjects/studycards.db");

        DataRepository repo = new DataRepository(dbm);
        GameService gameService = new GameService(repo);

//        ConsoleTestMethods.methodShowGameParameters(gameService);
//        ConsoleTestMethods.methodBuildDeckWithParams(gameService);
//        ConsoleTestMethods.methodCreatePlayerWithParams(gameService);
//        ConsoleTestMethods.methodDebugDeckPool(gameService);


//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService);

//        ConsoleTestMethods.methodRateCharacteristics(gameService, dummy);
//        ConsoleTestMethods.methodApplyTraitStarsToPlayer(gameService, dummy);

//        ConsoleTestMethods.methodShowTraitSkillInfluences(gameService);
//        ConsoleTestMethods.methodPreviewSkillsGrouped(gameService, dummy);

//        ConsoleTestMethods.methodAllPlayerCards(gameService);
//        ConsoleTestMethods.methodBuiildDeck(gameService);

//        ConsoleTestMethods.methodDebugChoiceGroups(gameService);
//        ConsoleTestMethods.methodTestChoiceGroup(gameService);

//        ConsoleTestMethods.methodShowCurriculumOverview(gameService); // is same as the two methods below; require fieldOfStudy function
//        ConsoleTestMethods.methodShowCurriculumTypeCreditRequirements(gameService);
//        ConsoleTestMethods.methodShowModulesByCurriculumType(gameService);
    }
}
