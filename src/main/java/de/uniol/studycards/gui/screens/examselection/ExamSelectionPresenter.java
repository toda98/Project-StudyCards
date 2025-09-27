package de.uniol.studycards.gui.screens.examselection;

import de.uniol.studycards.gui.screencomponents.moduleexam.ModuleExamVM;

import java.util.ArrayList;
import java.util.List;

public class ExamSelectionPresenter {
    private final IExamSelectionView view;

    // Zustand
    private String titleText = "Prüfungswahl";
    private String hintText  = "An welchen Prüfungen willst du teilnehmen?";
    private final List<ModuleExamVM> modules = new ArrayList<>();

    public ExamSelectionPresenter(IExamSelectionView view) {
        this.view = view;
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
        view.setTitle(titleText);
        view.setHintText(hintText);
        view.showModules(modules);
    }

    // UI-Aktionen
    public void onSkipClicked() {
        // TODO: Business-Logik/Navigation
        view.showInfo("Überspringen gewählt.");
    }

    public void onConfirmClicked() {
        // Ausgewählte Module holen
        List<ModuleExamVM> current = view.getCurrentModules();
        long count = current.stream().filter(ModuleExamVM::isSelected).count();
        view.showInfo("Bestätigt: " + count + " Modul(e) ausgewählt.");
        // TODO: an GameService/Navigation übergeben
    }

    public void onOptionsClicked() { view.showInfo("Optionen (später)"); }
    public void onHelpClicked()    { view.showInfo("Hilfe (später)"); }
}
