package de.uniol.studycards.gui.screens.examselection;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.GameStatusDTO;
import de.uniol.studycards.gui.dto.ModuleItemDTO;
import de.uniol.studycards.gui.dto.enums.PhaseTransitionTypeDTO;
import de.uniol.studycards.gui.dto.enums.RoundPhaseTypeDTO;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.screencomponents.moduleexam.ModuleExamVM;
import javafx.application.Platform;

import java.util.ArrayList;
import java.util.List;

public class ExamSelectionPresenter {
    private final AppFacade appFacade;
    private final IExamSelectionView view;
    private final SceneManager sceneManager;

    private String titleText = "";
    private String hintText  = "An welchen Prüfungen willst du teilnehmen?";
    private final List<ModuleExamVM> modules = new ArrayList<>();

    public ExamSelectionPresenter(AppFacade appFacade, IExamSelectionView view, SceneManager sceneManager) {
        this.appFacade = appFacade;
        this.view = view;
        this.sceneManager = sceneManager;
        this.view.setPresenter(this);
    }

    public void setModules(List<ModuleExamVM> list) {
        modules.clear();
        if (list != null) modules.addAll(list);
    }

    public void onInit() {
        modules.clear();

        boolean isRetakeSelection =
                appFacade.getLastPhaseTransitionType() == PhaseTransitionTypeDTO.RETAKE_SELECTION_REQUIRED;

        List<ModuleExamVM> list;
        if (isRetakeSelection) {
            list = appFacade.listRetakeCandidateModuleItems().stream()
                    .map(mi -> new ModuleExamVM(mi.getModuleId(), mi.getName()))
                    .toList();
        } else {
            list = appFacade.listSelectedModuleItems().stream()
                    .map(mi -> new ModuleExamVM(mi.getModuleId(), mi.getName()))
                    .toList();
        }

        modules.addAll(list);

        titleChanger();

        view.setTitle(titleText);
        view.setHintText(hintText);
        view.showModules(modules);
    }


    // ---------- Actions ----------
    public void onSkipClicked() {
        appFacade.skipRetakeAndAdvanceSemester();
        sceneManager.showStudyModuleOverview();
    }
    public void onConfirmClicked() {
        List<ModuleExamVM> current = view.getCurrentModules();
        List<String> selectedIds = current.stream()
                .filter(ModuleExamVM::isSelected)
                .map(ModuleExamVM::getModuleId)
                .toList();

        if (selectedIds.isEmpty()) {
            view.showInfo("Keine Prüfungen gewählt – es werden keine Prüfungen gestartet.");
            return;
        }

        boolean isRetakeSelection =
                appFacade.getLastPhaseTransitionType() == PhaseTransitionTypeDTO.RETAKE_SELECTION_REQUIRED;

        if (isRetakeSelection) {
            System.out.println("[FlowUI] -> Start RetakeFlow mit Modulen: " + selectedIds);
            appFacade.startRetakeFlowWithFailedModules(selectedIds);
        } else {
            System.out.println("[FlowUI] -> Start reguläre Prüfungsphase mit Modulen: " + selectedIds);
            appFacade.registerExams(selectedIds);
            appFacade.beginExamPhase();
        }

        sceneManager.showCardGame();
        appFacade.notifyCardGameResumeRequested();
    }
    public void onOptionsClicked() { view.showInfo("Optionen (später)"); }
    public void onHelpClicked()    { view.showInfo("Hilfe (später)"); }


    // ---------- Private Helper ----------
    private void titleChanger() {
        PhaseTransitionTypeDTO transition = appFacade.getLastPhaseTransitionType();

        switch (transition) {
            case RETAKE_SELECTION_REQUIRED -> {
                titleText = RoundPhaseTypeDTO.REPEAT_EXAMINATION.getDisplayName();
                hintText  = "Welche Wiederholungsprüfungen willst du ablegen?";
            }
            case EXAM_SELECTION_REQUIRED -> {
                titleText = RoundPhaseTypeDTO.EXAMINATION_PERIOD.getDisplayName();
                hintText  = "An welchen Prüfungen willst du teilnehmen?";
            }
            default -> {
                // Fallback: reguläre Prüfungswahl anzeigen
                titleText = RoundPhaseTypeDTO.EXAMINATION_PERIOD.getDisplayName();
                hintText  = "An welchen Prüfungen willst du teilnehmen?";
            }
        }
    }
}
