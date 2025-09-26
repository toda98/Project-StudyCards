package de.uniol.studycards.gui.screens.progressoverview;

import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.CurriculumAreaDTO;
import de.uniol.studycards.gui.dto.ModuleItemDTO;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;

import java.util.*;
import java.util.stream.Collectors;

import static de.uniol.studycards.gui.screens.progressoverview.ProgressOverviewController.AreaLine;
import static de.uniol.studycards.gui.screens.progressoverview.ProgressOverviewController.ModuleTile;

public class ProgressOverviewPresenter {

    private final AppFacade appFacade;
    private final IProgressOverviewView view;
    private final SceneManager sceneManager;

    // Daten
    private List<CurriculumAreaDTO> areas = List.of();
    private Map<String, ModuleItemDTO> moduleById = Map.of();
    private List<String> selectedIds = List.of();

    // VM-Status
    private String currentSelectedModuleId = null;
    private int semesterNumber = 1; // TODO: dynamisch pflegen (Platzhalter-Start)

    public ProgressOverviewPresenter(AppFacade appFacade, IProgressOverviewView view, SceneManager sceneManager) {
        this.appFacade = Objects.requireNonNull(appFacade);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        Player p = appFacade.getRuntimePlayerOrNull();
        PlayerDTO dto = appFacade.getPlayerDtoOrNull();
        String playerName = (dto != null ? dto.getName() : (p != null ? p.getPlayerName() : null));

        // Datenquellen
        areas = appFacade.buildCurriculumAreasWithModules();
        moduleById = areas.stream()
                .flatMap(a -> a.getModules().stream())
                .collect(Collectors.toMap(ModuleItemDTO::getModuleId, x -> x, (a,b) -> a, LinkedHashMap::new));
        selectedIds = new ArrayList<>(appFacade.getSelectedModuleIds());

        // OBERER LINKER BLOCK (Module)
        List<ModuleTile> tiles = new ArrayList<>();
        for (String mid : selectedIds) {
            ModuleItemDTO mi = moduleById.get(mid);
            if (mi == null) continue;
            tiles.add(new ModuleTile(
                    mi.getModuleId(),
                    mi.getName(),
                    mi.getCredits(),
                    mi.getAttempts(),
                    Objects.equals(currentSelectedModuleId, mi.getModuleId())
            ));
        }
        view.renderSelectedModules(tiles, playerName);

        // OBERER MITTLERER BLOCK (Checkliste)
        List<AreaLine> lines = new ArrayList<>();
        int sumEarned = 0, sumRequired = 0;
        for (CurriculumAreaDTO a : areas) {
            lines.add(new AreaLine(a.getAreaId(), a.getAreaName(), a.getEarned(), a.getRequired()));
            sumEarned += Math.max(0, a.getEarned());
            sumRequired += Math.max(0, a.getRequired());
        }
        TotalLine total = new TotalLine(sumEarned, sumRequired);
        view.renderChecklist(lines, total);

        // OBERER RECHTER BLOCK (Semesterinfo WiSe/SoSe)
        view.renderSemesterInfo(computeSemesterLabel(semesterNumber));

        // UNTEN LINKS (Details) – leer bis Auswahl
        view.renderModuleDetails(null);
    }

    public void onModuleSelectionChanged(String moduleId, boolean selected) {
        currentSelectedModuleId = selected ? moduleId : null;

        // Re-render oben links (genau eins blau)
        List<ModuleTile> tiles = new ArrayList<>();
        for (String mid : selectedIds) {
            ModuleItemDTO mi = moduleById.get(mid);
            if (mi == null) continue;
            tiles.add(new ModuleTile(
                    mi.getModuleId(),
                    mi.getName(),
                    mi.getCredits(),
                    mi.getAttempts(),
                    Objects.equals(currentSelectedModuleId, mi.getModuleId())
            ));
        }
        Player p = appFacade.getRuntimePlayerOrNull();
        String playerName = (appFacade.getPlayerDtoOrNull() != null ? appFacade.getPlayerDtoOrNull().getName() : (p != null ? p.getPlayerName() : null));
        view.renderSelectedModules(tiles, playerName);

        // Details nachladen
        if (currentSelectedModuleId != null) {
            ModuleItemDTO mi = moduleById.get(currentSelectedModuleId);
            if (mi != null) {
                int attempts = mi.getAttempts();
                int maxAttempts = 3; // Platzhalter
                String title = mi.getModuleId() + " – " + mi.getName();

                // Platzhalter-Felder
                boolean isMandatory = false;           // noch nicht implementiert
                String description = "Modulbeschreibung ist noch nicht hinterlegt (Platzhalter).";
                String examType = "Klausur (Platzhalter)";

                // Skill-Zuwachs (aus AppFacade; siehe Erweiterung)
                List<String> skillRewards = appFacade.listModuleSkillRewardsAsText(mi.getModuleId());

                ModuleDetail d = new ModuleDetail(
                        title, isMandatory, description, examType, attempts, maxAttempts, skillRewards
                );
                view.renderModuleDetails(d);
            }
        } else {
            view.renderModuleDetails(null);
        }
    }

    public void onBack() {
        sceneManager.back();
    }

    public void onGlossary() {
        view.showInfo("Glossar ist noch nicht verknüpft.");
    }

    public void onHelp() {
        view.showInfo("""
                Übersicht:
                • Links oben: deine Auswahl aus der Modulübersicht. Klick, um Details unten zu sehen.
                • Mitte oben: Checkliste je Curriculumbereich inkl. Gesamt-KP.
                • Rechts oben: Semester (WiSe/SoSe) – Platzhalter; Zähler wird später erhöht.
                • Unten links: Detailansicht des aktuell markierten Moduls.
                • Unten rechts: Navigation und Start ins Semester.
                """);
    }

    public void onSkills() {
        try {
            sceneManager.navigateTo(SceneId.SKILL_OVERVIEW, "Skillübersicht");
        } catch (Exception e) {
            view.showError("Konnte nicht zur Skillübersicht wechseln: " + e.getMessage());
        }
    }

    public void onStartSemester() {
        try {
            sceneManager.navigateTo(SceneId.CARD_GAME, "Kartenspiel");
        } catch (Exception e) {
            view.showError("Konnte nicht zum Kartenspiel wechseln: " + e.getMessage());
        }
    }

    public record TotalLine(int earned, int required) {}

    public record ModuleDetail(
            String title,
            boolean isMandatory,
            String description,
            String examType,
            int attempts,
            int maxAttempts,
            List<String> skillRewards
    ) {}

    private static String computeSemesterLabel(int semesterNr) {
        boolean isWinter = (semesterNr % 2 == 1);
        return (isWinter ? "WiSe" : "SoSe") + " | " + semesterNr + ". Semester";
    }
}
