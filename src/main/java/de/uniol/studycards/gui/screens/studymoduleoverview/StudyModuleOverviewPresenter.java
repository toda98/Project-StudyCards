package de.uniol.studycards.gui.screens.studymoduleoverview;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.CurriculumAreaDTO;
import de.uniol.studycards.gui.dto.ModuleItemDTO;
import de.uniol.studycards.gui.dto.enums.ModuleStateDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;

import java.util.*;
import java.util.stream.Collectors;

import static de.uniol.studycards.gui.screens.studymoduleoverview.StudyModuleOverviewController.*;

public class StudyModuleOverviewPresenter {
    private final AppFacade appFacade;
    private final IStudyModuleOverviewView view;
    private final SceneManager sceneManager;

    private static final String CT_BM  = "CT_BM";   // Basiscurriculum
    private static final String CT_AM  = "CT_AM";   // Aufbaucurriculum
    private static final String CT_SM  = "CT_SM";   // Akzentsetzungsbereich
    private static final String CT_PR  = "CT_PR";   // Professionalisierung
    private static final String CT_PM  = "CT_PM";   // Praxismodule
    private static final String CT_BAM = "CT_BAM";  // Bachelorabschlussmodul

    private List<AreaBlock> allBlocks = List.of();
    private final Set<String> selected = new LinkedHashSet<>();

    // ---------- Filterzustand ----------
    private boolean showBase = false;
    private boolean showAdvanced = false;
    private boolean showSpecialization = false;
    private boolean showProf = false;
    private boolean showPrac = false;
    private boolean showBam = false;
    private boolean hidePassed = false;
    private boolean hideFulfilledAreas = false;

    public StudyModuleOverviewPresenter( AppFacade appFacade,
                                        IStudyModuleOverviewView view,
                                        SceneManager sceneManager) {
        this.appFacade = Objects.requireNonNull(appFacade);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        if (!appFacade.hasPlayerAndField()) {
            view.showError("Kein Spieler oder Studienfach gesetzt. Bitte vorher konfigurieren.");
            sceneManager.back();
            return;
        }

        try {
            List<CurriculumAreaDTO> dtoAreas = appFacade.buildCurriculumAreasWithModules();

            List<AreaBlock> blocks = new ArrayList<>();
            for (CurriculumAreaDTO a : dtoAreas) {
                List<ModuleTile> tiles = a.getModules().stream()
                        .map((ModuleItemDTO m) -> new ModuleTile(
                                m.getModuleId(),
                                m.getCredits(),
                                m.getAttempts(),
                                m.getState() == ModuleStateDTO.PASSED,
                                false
                        ))
                        .collect(Collectors.toList());

                blocks.add(new AreaBlock(
                        a.getAreaId(),
                        a.getAreaName(),
                        a.getCurriculumTypeId(),
                        a.getEarned(),
                        a.getRequiredForTotal(),
                        a.getRequiredDisplay(),
                        tiles
                ));
            }
            this.allBlocks = blocks;
            renderWithFilters();

        } catch (Exception ex) {
            view.showError("Fehler beim Laden der Module: " + ex.getMessage());
        }
    }


    // ---------- Actions: Buttons ----------
    public void onFilterChanged(boolean showBase,
                                boolean showAdvanced,
                                boolean showSpecialization,
                                boolean showProf,
                                boolean showPrac,
                                boolean showBam,
                                boolean hidePassed,
                                boolean hideFulfilledAreas) {
        this.showBase = showBase;
        this.showAdvanced = showAdvanced;
        this.showSpecialization = showSpecialization;
        this.showProf = showProf;
        this.showPrac = showPrac;
        this.showBam = showBam;
        this.hidePassed = hidePassed;
        this.hideFulfilledAreas = hideFulfilledAreas;
        renderWithFilters();
    }

    public void onConfirm(List<String> chosen) {
        if (chosen.isEmpty()) {
            view.showError("Wähle bitte mindestens ein Modul aus.");
            return;
        }

        selected.clear();
        selected.addAll(chosen);
        appFacade.setSelectedModuleIds(chosen);

        try {
            sceneManager.navigateTo(SceneId.PROGRESS_OVERVIEW, "Fortschrittsübersicht");
        } catch (Exception e) {
            view.showError("Konnte nicht zur Fortschrittsübersicht wechseln: " + e.getMessage());
        }
    }

    public void onBack() {
        sceneManager.back();
    }

    public void onHelp() {
        view.showInfo("""
            Filter (rechts):
            • Wenn keine Curriculumbereiche angehakt sind, werden alle Bereiche angezeigt.
            • Sobald du einen Bereich anhakst, werden nur noch die angehakten angezeigt.
            • 'Bestandene Module ausblenden' blendet grüne (bereits bestandene) Module aus.
            • 'Erfüllte Bereiche ausblenden' blendet Bereiche aus, in denen du die KP-Anforderung bereits erfüllt hast.
            """);
    }


    // ---------- Private Methods ----------
    private void renderWithFilters() {
        Set<String> ctSelected = new LinkedHashSet<>();
        if (showBase) ctSelected.add(CT_BM);
        if (showAdvanced) ctSelected.add(CT_AM);
        if (showSpecialization) ctSelected.add(CT_SM);
        if (showProf) ctSelected.add(CT_PR);
        if (showPrac) ctSelected.add(CT_PM);
        if (showBam) ctSelected.add(CT_BAM);

        boolean includeAll = ctSelected.isEmpty();

        List<AreaBlock> filtered = new ArrayList<>();
        for (AreaBlock b : allBlocks) {
            // Bereich nach Typ selektieren
            if (!includeAll && !ctSelected.contains(b.curriculumTypeId)) {
                continue;
            }

            // Bereich ausblenden, wenn erfüllt (gegen requiredForTotal prüfen)
            if (hideFulfilledAreas && b.requiredForTotal > 0 && b.earned >= b.requiredForTotal) {
                continue;
            }

            // Module filtern + Selektion anwenden
            List<ModuleTile> tiles = new ArrayList<>();
            for (ModuleTile t : b.tiles) {
                boolean hide = hidePassed && t.passed;
                if (!hide) {
                    t.selected = selected.contains(t.moduleId);
                    tiles.add(t);
                }
            }

            filtered.add(new AreaBlock(
                    b.areaId,
                    b.areaTitle,
                    b.curriculumTypeId,
                    b.earned,
                    b.requiredForTotal,
                    b.requiredDisplay,
                    tiles
            ));
        }

        view.renderAreas(filtered);
    }
}
