package de.uniol.studycards.gui.screens.skilloverview;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gui.dto.SkillDTO;
import de.uniol.studycards.gui.screens.skilloverview.SkillOverviewController.SkillRow;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.shared.GuiState;

import java.util.*;

public class SkillOverviewPresenter {

    private final GuiState state;
    private final AppFacade appFacade;
    private final ISkillOverviewView view;
    private final SceneManager sceneManager;

    public SkillOverviewPresenter(GuiState state,
                                  AppFacade appFacade,
                                  ISkillOverviewView view,
                                  SceneManager sceneManager) {
        this.state = Objects.requireNonNull(state);
        this.appFacade = Objects.requireNonNull(appFacade);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        Player p = appFacade.getRuntimePlayerOrNull();
        if (p == null) {
            view.showError("Kein Spieler vorhanden. Bitte zunächst einen Spielernamen anlegen.");
            sceneManager.back();
            return;
        }

        try {
            List<SkillDTO> subject = appFacade.listSubjectSkillsForCurrentPlayer();
            List<SkillDTO> inter   = appFacade.listInterdisciplinarySkillsForCurrentPlayer();

            // Mapping DTO -> ViewRows (zeigt Format "03 / 10")
            view.setSubjectItems(subject.stream()
                    .map(d -> new SkillOverviewController.SkillRow(d.getId(), d.getName(), d.getCurrent(), d.getMax()))
                    .toList());

            view.setInterItems(inter.stream()
                    .map(d -> new SkillOverviewController.SkillRow(d.getId(), d.getName(), d.getCurrent(), d.getMax()))
                    .toList());

        } catch (Exception ex) {
            view.showError("Fehler beim Laden der Skills: " + ex.getMessage());
        }
    }

    // Nachdem Skills durch Modul erhöht wurden
    public void refresh() {
        onInit();
        view.refreshTables();
    }

    public void onBackButton() {
        sceneManager.back();
    }

    public void onHelpButton() {
        view.showInfo("""
                Diese Übersicht zeigt deine Skills in zwei Gruppen:
                • Fachspezifische Skills (abhängig vom gewählten Studienfach)
                • Überfachliche Skills (allgemein gültig)
                
                Die Punktwerte werden im Format „aktueller Wert / Maximum“ angezeigt.
                Wenn du im Spiel Skills verbesserst, kannst du diese Ansicht aktualisieren (Fortsetzen/Nächster Schritt).
                """);
    }

    public void onNextButton() {
        // TODO: Hier die nächste View eintragen, sobald festgelegt.
        view.showInfo("Fortsetzen: Nächster Screen ist noch nicht angebunden.");
    }


    /* ------- Helpers ------- */
    private List<SkillRow> toRows(Player p, List<Skill> skills) {
        List<SkillRow> rows = new ArrayList<>();
        for (Skill s : skills) {
            Skill ps = p.getSkillById(s.getSkillId());
            Skill src = (ps != null) ? ps : s;

            String name = src.getSkillName();
            int cur     = src.getSkillCurrentValue();
            int max     = src.getSkillMaxValue();

            rows.add(new SkillRow(src.getSkillId(), name, cur, max));
        }
        return rows;
    }
}
