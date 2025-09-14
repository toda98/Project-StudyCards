package de.uniol.studycards.gui.scene;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.screens.characterrating.CharacterRatingController;
import de.uniol.studycards.gui.screens.characterrating.CharacterRatingPresenter;
import de.uniol.studycards.gui.screens.choosefieldofstudy.FieldOfStudyController;
import de.uniol.studycards.gui.screens.choosefieldofstudy.FieldOfStudyPresenter;
import de.uniol.studycards.gui.screens.playernameinput.PlayerNameInputController;
import de.uniol.studycards.gui.screens.playernameinput.PlayerNameInputPresenter;
import de.uniol.studycards.gui.screens.skilloverview.SkillOverviewController;
import de.uniol.studycards.gui.screens.skilloverview.SkillOverviewPresenter;
import de.uniol.studycards.gui.shared.GuiState;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;

public final class SceneManager {

    private final Stage primaryStage;
    private final GuiState guiState;
    private final AppFacade appFacade;

    private final Map<SceneId, Parent> cache = new EnumMap<>(SceneId.class);
    private final Map<SceneId, Supplier<Parent>> builders = new EnumMap<>(SceneId.class);

    private final Deque<SceneId> backStack = new ArrayDeque<>();
    private SceneId currentSceneId = null;

    public SceneManager(Stage primaryStage,
                        GuiState guiState, AppFacade appFacade) {
        this.primaryStage = primaryStage;
        this.guiState = guiState;
        this.appFacade = appFacade;

        builders.put(SceneId.PLAYER_NAME_INPUT, this::buildPlayerNameInput);
        builders.put(SceneId.CHOOSE_FIELD_OF_STUDY, this::buildFieldOfStudy);
        builders.put(SceneId.CHARACTER_RATING, this::buildCharacterRating);
        builders.put(SceneId.SKILL_OVERVIEW, this::buildSkillOverview);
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

    private Parent buildFieldOfStudy() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/de/uniol/studycards/gui/screens/choosefieldofstudy/FieldOfStudyView.fxml"
            ));
            Parent root = loader.load();

            FieldOfStudyController controller = loader.getController();
            FieldOfStudyPresenter presenter =
                    new FieldOfStudyPresenter(guiState, appFacade, controller, this);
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
                    "/de/uniol/studycards/gui/screens/characterrating/CharacterRatingView.fxml"
            ));
            Parent root = loader.load();

            CharacterRatingController controller = loader.getController();
            CharacterRatingPresenter presenter =
                    new CharacterRatingPresenter(guiState, appFacade, controller, this);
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
                    "/de/uniol/studycards/gui/screens/skilloverview/SkillOverviewView.fxml"
            ));
            Parent root = loader.load();

            SkillOverviewController controller = loader.getController();
            SkillOverviewPresenter presenter  = new SkillOverviewPresenter(
                    guiState, appFacade, controller, this
            );
            controller.setPresenter(presenter);
            presenter.onInit();

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Konnte SkillOverviewView nicht laden.", e);
        }
    }
}
