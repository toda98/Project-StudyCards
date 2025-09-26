package de.uniol.studycards.gui.scene;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.screens.characterrating.CharacterRatingController;
import de.uniol.studycards.gui.screens.characterrating.CharacterRatingPresenter;
import de.uniol.studycards.gui.screens.choosefieldofstudy.FieldOfStudyController;
import de.uniol.studycards.gui.screens.choosefieldofstudy.FieldOfStudyPresenter;
import de.uniol.studycards.gui.screens.playernameinput.PlayerNameInputController;
import de.uniol.studycards.gui.screens.playernameinput.PlayerNameInputPresenter;
import de.uniol.studycards.gui.screens.progressoverview.ProgressOverviewController;
import de.uniol.studycards.gui.screens.progressoverview.ProgressOverviewPresenter;
import de.uniol.studycards.gui.screens.skilloverview.SkillOverviewController;
import de.uniol.studycards.gui.screens.skilloverview.SkillOverviewPresenter;
import de.uniol.studycards.gui.screens.studymoduleoverview.StudyModuleOverviewController;
import de.uniol.studycards.gui.screens.studymoduleoverview.StudyModuleOverviewPresenter;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;

public final class SceneManager {

    private final Stage primaryStage;
    private final AppFacade appFacade;

    private final Map<SceneId, Parent> cache = new EnumMap<>(SceneId.class);
    private final Map<SceneId, Supplier<Parent>> builders = new EnumMap<>(SceneId.class);

    private final Deque<SceneId> backStack = new ArrayDeque<>();
    private SceneId currentSceneId = null;

    public SceneManager(Stage primaryStage, AppFacade appFacade) {
        this.primaryStage = primaryStage;
        this.appFacade = appFacade;

        builders.put(SceneId.PLAYER_NAME_INPUT, this::buildPlayerNameInput);
        builders.put(SceneId.CHOOSE_FIELD_OF_STUDY, this::buildFieldOfStudy);
        builders.put(SceneId.CHARACTER_RATING, this::buildCharacterRating);
        builders.put(SceneId.SKILL_OVERVIEW, this::buildSkillOverview);
        builders.put(SceneId.STUDY_MODULE_OVERVIEW, this::buildStudyModuleOverview);
        builders.put(SceneId.PROGRESS_OVERVIEW, this::buildProgressOverview);
        builders.put(SceneId.CARD_GAME, this::buildCardGame);
    }

    public void navigateTo(SceneId id, String title) throws IOException {
        if (currentSceneId != null) {
            backStack.push(currentSceneId);
        }
        showInternal(id, title);
    }

    public void show(SceneId id, String title) throws IOException {
        showInternal(id, title);
    }

    public void back() {
        if (backStack.isEmpty()) {
            return;
        }
        SceneId prev = backStack.pop();
        try {
            showInternal(prev, null); // Titel unverändert lassen
        } catch (IOException e) {
            throw new IllegalStateException("Fehler beim Zurück-Navigieren: " + e.getMessage(), e);
        }
    }

    private void showInternal(SceneId id, String title) throws IOException {
        Supplier<Parent> supplier = builders.get(id);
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

            currentSceneId = id;
        } catch (Exception e) {
            throw new IOException("Fehler beim Anzeigen von " + id + ": " + e.getMessage(), e);
        }
    }

    /* ---------- Builder Methods ---------- */
    private Parent buildPlayerNameInput() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/views/PlayerNameInputView.fxml"
            ));
            Parent root = loader.load();

            PlayerNameInputController controller = loader.getController();
            PlayerNameInputPresenter presenter =
                    new PlayerNameInputPresenter(appFacade, controller, this);
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte PlayerNameInputView nicht laden.", e);
        }
    }

    private Parent buildFieldOfStudy() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/views/FieldOfStudyView.fxml"
            ));
            Parent root = loader.load();

            FieldOfStudyController controller = loader.getController();
            FieldOfStudyPresenter presenter =
                    new FieldOfStudyPresenter(appFacade, controller, this);
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte FieldOfStudyView nicht laden.", e);
        }
    }

    private Parent buildCharacterRating() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/views/CharacterRatingView.fxml"
            ));
            Parent root = loader.load();

            CharacterRatingController controller = loader.getController();
            CharacterRatingPresenter presenter =
                    new CharacterRatingPresenter(appFacade, controller, this);
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte CharacterRatingView nicht laden.", e);
        }
    }

    private Parent buildSkillOverview() {
        try {
            FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/views/SkillOverviewView.fxml"
            ));
            Parent root = loader.load();

            SkillOverviewController controller = loader.getController();
            SkillOverviewPresenter presenter  = new SkillOverviewPresenter(appFacade, controller, this);
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte SkillOverviewView nicht laden.", e);
        }
    }

    private Parent buildStudyModuleOverview() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/views/StudyModuleOverviewView.fxml"
            ));
            Parent root = loader.load();

            StudyModuleOverviewController controller = loader.getController();
            StudyModuleOverviewPresenter presenter =
                    new StudyModuleOverviewPresenter(appFacade, controller, this);
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte StudyModuleOverviewView nicht laden.", e);
        }
    }

    private Parent buildProgressOverview() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/views/ProgressOverviewView.fxml"
            ));
            Parent root = loader.load();

            ProgressOverviewController controller = loader.getController();
            ProgressOverviewPresenter presenter =
                    new ProgressOverviewPresenter(appFacade, controller, this);
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte ProgressOverviewView nicht laden.", e);
        }
    }

    private Parent buildCardGame() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/views/CardGameView.fxml"
            ));
            Parent root = loader.load();

            de.uniol.studycards.gui.screens.cardgame.CardGameController controller = loader.getController();
            de.uniol.studycards.gui.screens.cardgame.CardGamePresenter presenter =
                    new de.uniol.studycards.gui.screens.cardgame.CardGamePresenter(appFacade, controller, this);
            controller.setPresenter(presenter);

            // Semester-Module von AppFacade übernehmen (Auswahl aus ProgressOverview)
            presenter.onInit();
            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte CardGameView nicht laden.", e);
        }
    }
}
