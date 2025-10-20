package de.uniol.studycards.gui.screens.playernameinput;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.common.i18n.I18nService;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;
import javafx.beans.binding.StringBinding;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class PlayerNameInputPresenter {
    private final AppFacade appFacade;
    private final IPlayerNameInputView view;
    private final SceneManager sceneManager;

    public PlayerNameInputPresenter(AppFacade appFacade,
                                    IPlayerNameInputView view,
                                    SceneManager sceneManager) {
        this.appFacade = Objects.requireNonNull(appFacade);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        I18nService i18n = appFacade.i18n();

        view.titleTextProperty().bind(i18n.bindMessage("view.playerNameInput.title"));
        view.nameInputPromptTextProperty().bind(i18n.bindMessage("view.playerNameInput.promptText"));
        view.confirmButtonTextProperty().bind(i18n.bindMessage("common.button.confirm"));
        view.optionsButtonTextProperty().bind(i18n.bindMessage("common.button.options"));
        view.backButtonTextProperty().bind(i18n.bindMessage("common.nav.back"));
        view.helpButtonTextProperty().bind(i18n.bindMessage("common.button.help"));
        view.deButtonTextProperty().bind(i18n.bindMessage("common.lang.de"));
        view.enButtonTextProperty().bind(i18n.bindMessage("common.lang.en"));

        view.onClickDe(() -> i18n.setLocale(Locale.GERMAN));
        view.onClickEn(() -> i18n.setLocale(Locale.ENGLISH));

        updateLanguageToggle(i18n.getLocale());
        i18n.localeProperty().addListener((obs, oldL, newL) -> updateLanguageToggle(newL));
    }


    // ---------- Actions: Buttons ----------
    public void onConfirmButton() {
        String name = trimOrNull(view.getNameInput());
        if (name == null || name.length() < 3) {
            view.showError(appFacade.i18n().translate("error.playerName.tooShort", Map.of("min", 3)));
            return;
        }

        // Spieler im GameService anlegen
        PlayerDTO dto = new PlayerDTO();
        dto.setName(name);
        appFacade.createPlayerFromDto(dto);

        view.clearInput();

        try {
            StringBinding title = appFacade.i18n().bindMessage("view.chooseFieldOfStudy.windowTitle");
            sceneManager.navigateTo(SceneId.CHOOSE_FIELD_OF_STUDY, title.get());
        } catch (Exception e) {
            view.showError(appFacade.i18n().translate("error.navigation.failed", Map.of("msg", e.getMessage())));
        }
    }

    public void onBackButton() {
        view.showInfo(appFacade.i18n().translate("common.nav.back"));
        // TODO: Navigation (z.B. Hauptmenü), wenn vorhanden
    }

    public void onHelpButton() {
        view.showInfo(appFacade.i18n().translate("help.playerNameInput.short"));
    }


    // ---------- Private Methods ----------
    private void updateLanguageToggle(Locale locale) {
        boolean isDe = "de".equalsIgnoreCase(locale.getLanguage());
        view.setDeButtonDisabled(isDe);
        view.setEnButtonDisabled(!isDe);
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
