package de.uniol.studycards.gui.screens.examselection;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.GameStatusDTO;
import de.uniol.studycards.gui.dto.ModuleItemDTO;
import de.uniol.studycards.gui.dto.enums.RoundPhaseTypeDTO;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.screencomponents.moduleexam.ModuleExamVM;
import de.uniol.studycards.gui.screens.cardgame.ICardGameView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ExamSelectionPresenter {
    private final AppFacade appFacade;
    private final IExamSelectionView view;
    private final SceneManager sceneManager;

    private String titleText = "Prüfungswahl";
    private String hintText  = "An welchen Prüfungen willst du teilnehmen?";
    private final List<ModuleExamVM> modules = new ArrayList<>();

    public ExamSelectionPresenter(AppFacade appFacade, IExamSelectionView view, SceneManager sceneManager) {
        this.appFacade = appFacade;
        this.view = view;
        this.sceneManager = sceneManager;
        this.view.setPresenter(this);
    }

    // Konfiguration vor onInit
    public void setTitleText(String titleText) { this.titleText = titleText; }
    public void setHintText(String hintText)   { this.hintText  = hintText; }

    public void setModules(List<ModuleExamVM> list) {
        modules.clear();
        if (list != null) modules.addAll(list);
    }

    public void onInit() {
        modules.clear();
        for (ModuleItemDTO mi : appFacade.listSelectedModuleItems()) {
            modules.add(new ModuleExamVM(mi.getModuleId(), mi.getName()));
        }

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

        GameStatusDTO status = appFacade.getGameStatusInfo();
        RoundPhaseTypeDTO currentPhase = status.getPhase();

        if (currentPhase == RoundPhaseTypeDTO.REPEAT_EXAMINATION
                || currentPhase == RoundPhaseTypeDTO.LECTURE_FREE_PERIOD) {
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
}
