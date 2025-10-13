package de.uniol.studycards.gui.screens.progressoverview;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.CurriculumAreaDTO;
import de.uniol.studycards.gui.dto.GameStatusDTO;
import de.uniol.studycards.gui.dto.ModuleItemDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;

import java.util.*;

import static de.uniol.studycards.gui.screens.progressoverview.ProgressOverviewController.AreaLine;
import static de.uniol.studycards.gui.screens.progressoverview.ProgressOverviewController.ModuleTile;

public class ProgressOverviewPresenter {
    private final AppFacade appFacade;
    private final IProgressOverviewView view;
    private final SceneManager sceneManager;

    private List<CurriculumAreaDTO> areas = List.of();
    private Map<String, ModuleItemDTO> moduleById = Map.of();
    private List<String> selectedIds = List.of();
    private List<ModuleItemDTO> selectedModules = List.of();

    private String currentSelectedModuleId = null;

    public ProgressOverviewPresenter(AppFacade appFacade, IProgressOverviewView view, SceneManager sceneManager) {
        this.appFacade = Objects.requireNonNull(appFacade);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        String playerName = appFacade.getPlayerDtoOrNull().getName();

        areas = appFacade.buildCurriculumAreasWithModules();
        selectedModules = appFacade.listSelectedModuleItems();
        selectedIds = selectedModules.stream().map(ModuleItemDTO::getModuleId).toList();

        // ---------- OBERER LINKER BLOCK (Module) ----------
        List<ModuleTile> tiles = new ArrayList<>();
        for (ModuleItemDTO mi : selectedModules) {
            tiles.add(new ModuleTile(
                    mi.getModuleId(),
                    mi.getName(),
                    mi.getCredits(),
                    mi.getAttempts(),
                    Objects.equals(currentSelectedModuleId, mi.getModuleId())
            ));
        }
        view.renderSelectedModules(tiles, playerName);

        // ---------- OBERER MITTLERER BLOCK (Checkliste) ----------
        List<AreaLine> lines = new ArrayList<>();
        int sumEarned = 0;
        for (CurriculumAreaDTO a : areas) {
            lines.add(new AreaLine(
                    a.getAreaId(),
                    a.getAreaName(),
                    a.getEarned(),
                    a.getRequiredDisplay()
            ));
            sumEarned += Math.max(0, a.getEarned());
        }
        int sumRequired = computeProgramRequiredTotal(areas);
        TotalLine total = new TotalLine(sumEarned, sumRequired);
        view.renderChecklist(lines, total);

        // ---------- OBERER RECHTER BLOCK (Semesterinfo WiSe/SoSe) ----------
        GameStatusDTO status = appFacade.getGameStatusInfo();
        view.renderSemesterInfo(computeSemesterLabel(status.getSemester()));

        // ---------- UNTEN LINKS (Details) – leer bis Auswahl ----------
        view.renderModuleDetails(null);
    }


    // ---------- Actions: Buttons ----------
    public void onModuleSelectionChanged(String moduleId, boolean selected) {
        currentSelectedModuleId = selected ? moduleId : null;

        // Re-render oben links
        List<ModuleTile> tiles = new ArrayList<>();
        for (ModuleItemDTO mi : selectedModules) {
            tiles.add(new ModuleTile(
                    mi.getModuleId(),
                    mi.getName(),
                    mi.getCredits(),
                    mi.getAttempts(),
                    Objects.equals(currentSelectedModuleId, mi.getModuleId())
            ));
        }
        String playerName = appFacade.getPlayerDtoOrNull().getName();
        view.renderSelectedModules(tiles, playerName);

        // Details nachladen
        if (currentSelectedModuleId != null) {
            ModuleItemDTO mi = selectedModules.stream()
                    .filter(m -> m.getModuleId().equals(currentSelectedModuleId))
                    .findFirst()
                    .orElse(null);

            if (mi != null) {
                int attempts = mi.getAttempts();
                int maxAttempts = 3; // TODO Platzhalter
                String title = mi.getModuleId() + " – " + mi.getName();

                // Platzhalter-Felder
                boolean isMandatory = false; // TODO noch nicht implementiert
                String description = "Modulbeschreibung ist noch nicht hinterlegt (Platzhalter).";
                String examType = "Klausur (Platzhalter)";

                // Skill-Zuwachs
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
            long seed = System.currentTimeMillis();
            appFacade.startSemesterWithSelectedModules(seed);
            sceneManager.navigateTo(SceneId.CARD_GAME, "Kartenspiel");
        } catch (Exception e) {
            view.showError("Konnte nicht zum Kartenspiel wechseln: " + e.getMessage());
        }
    }


    // ---------- Records----------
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


    // ---------- Private Methods ----------
    private static String computeSemesterLabel(int semesterNr) {
        boolean isWinter = (semesterNr % 2 == 1);
        return (isWinter ? "WiSe" : "SoSe") + " | " + semesterNr + ". Semester";
    }

    private static int computeProgramRequiredTotal(List<CurriculumAreaDTO> areas) {
        return 180; // TODO später in die GameLogic bzw. Datenbank auslagern (requirement-Tabelle)
    }
}
