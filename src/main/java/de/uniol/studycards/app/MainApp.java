package de.uniol.studycards.app;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.DatabaseManager;
import de.uniol.studycards.gamelogic.service.GameService;

import java.sql.SQLException;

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
    private static final String dbFilePath = "E:/JavaProjects/studycards.db";

    /**
     * Bootstraps the data layer and game service, then executes console demos.
     * Adjust the database path and toggle the demo calls as needed.
     */
    // "E:/JavaProjects/studycards.db"
    public static void main(String[] args) throws SQLException {
        DatabaseManager dbm = new DatabaseManager(dbFilePath);

        DataRepository repo = new DataRepository(dbm);
        GameService gameService = new GameService(repo);


        /* -------- For ConsolePlaythrough -------- */
//        ConsolePlaythrough console = new ConsolePlaythrough(gameService);
//        console.run();

        /* -------- For ConsoleTestMethods -------- */
//        final String PID = "TestPlayer";

        // Basis-Infos & Defaults (unabhängig von Auswahl)
//        ConsoleTestMethods.methodShowGameParameters(gameService);                   // Überblick über alle Parameter
//        ConsoleTestMethods.methodCreatePlayerWithParams(gameService);               // zeigt Start-ENERGY/STRESS aus Params

        // Karten/Deck-Demos (unabhängig vom Modul-Fortschritt; Params/Phase relevant)
//        ConsoleTestMethods.methodAllPlayerCards(gameService);                       // Liste aller SpielerKarten
//        ConsoleTestMethods.methodAllBossCards(gameService);                         // Liste aller Bosskarten
//        ConsoleTestMethods.methodDebugChoiceGroups(gameService);                    // Zeigt ChoiceGroups einer Testkarte
//        ConsoleTestMethods.methodDebugDeckPool(gameService);                        // Poolgröße vs. Decksize
//        ConsoleTestMethods.methodBuildDeckWithParams(gameService);                  // Deck mit Parametern bauen
//        ConsoleTestMethods.methodBuildDeck(gameService);                           // (zweite, einfache Deck-Demo)


        // Studiengang wählen (setzt SELECTED_FIELD_ID --> nötig für viele Folge-Demos)
//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodTestChoiceGroup(gameService);                      // Simuliert zufällige Choices

        // Curriculum-Überblick (benötigt Feldwahl)
//        ConsoleTestMethods.methodShowCurriculumOverview(gameService);               // fasst die beiden nächsten zusammen
        // Alternativ einzeln:
//        ConsoleTestMethods.methodShowCurriculumTypeCreditRequirements(gameService);
//        ConsoleTestMethods.methodShowModulesByCurriculumType(gameService);

        // Traits --> Skills (Cache setzen, Vorschau, anwenden)
//        ConsoleTestMethods.methodShowTraitSkillInfluences(gameService);             // Mapping-Transparenz (optional)
//        ConsoleTestMethods.methodRateCharacteristics(gameService, PID);             // Sterne in Cache speichern
//        ConsoleTestMethods.methodPreviewSkillsGrouped(gameService, PID);            // Vorschau der Deltas
//        ConsoleTestMethods.methodApplyTraitStarsToPlayer(gameService, PID);         // Deltas einmal auf einen Player anwenden (Demo)
//
//        // Module / Miniboss / Prüfung (nutzt Feldwahl + Trait-Sterne indirekt)
//        ConsoleTestMethods.methodModuleMinibossAndExamDemo(gameService, PID);       // Miniboss --> Startbonus --> Prüfung
//        ConsoleTestMethods.methodModuleApplyLearningInteractive(gameService, PID);  // frei Lernfortschritt anwenden & auswerten


        // Für Turn und Round
//        ConsoleTestMethods.methodRunTurnDemo(gameService, PID);                       // Demo für Züge und Runden

//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodSelectAndPlayCards(gameService, PID);


//        ConsoleTestMethods.methodPreviewSequentialOrder();

        // Verteilung des Lernfortschritts Demo (Als Block ausführen)
//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodDistributeLearningOverRegistered(gameService, PID);
//        ConsoleTestMethods.methodBossImmediateEffectsDemo(gameService, PID);
//        ConsoleTestMethods.methodActiveModuleFallback(gameService, PID);

//        ConsoleTestMethods.methodPlayRandomPlayerCardDemo(gameService);
//        ConsoleTestMethods.methodPlayRandomBossCardDemo(gameService);


        // Semester Demo (Als Block ausführen)
//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodRateCharacteristics(gameService, PID);             // Optional
//        ConsoleTestMethods.methodApplyTraitStarsToPlayer(gameService, PID);         // Optional
//        ConsoleTestMethods.methodSemesterFullCycleDemo(gameService);


        // Reset & Miniboss-Startbonus Demo (Als Block ausführen)
//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodLectureResetAndMinibossBonusDemo(gameService);


        // Phasenabbruch wegen Stresslimit Demo (Als Block ausführen)
//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodStressAbortDemo(gameService);


        // Phasenabbruch, wenn alle registrierten Module fertig sind (Als Block ausführen)
//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodAllModulesDoneAbortDemo(gameService);


        // VL-Lernfortschritt im Zwischenspeicher sichtbar verteilen (Als Block ausführen)
//        ConsoleTestMethods.methodChooseFieldOfStudy(gameService, PID);
//        ConsoleTestMethods.methodLecturePoolDistributionDemo(gameService);
    }
}
