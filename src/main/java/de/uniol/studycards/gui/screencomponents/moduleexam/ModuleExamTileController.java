package de.uniol.studycards.gui.screencomponents.moduleexam;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class ModuleExamTileController {

    @FXML private Label lblModule;

    private ModuleExamVM vm;

    // Inline Styles
    private static final String STYLE_DEFAULT =
            "-fx-border-color: black; -fx-border-width: 2; -fx-padding: 8 12;";
    private static final String STYLE_SELECTED =
            "-fx-border-color: #26cefa; -fx-border-width: 2; -fx-padding: 8 12;";


    public void setViewModel(ModuleExamVM vm) {
        this.vm = vm;
        bind(vm);
    }

    public void bind(ModuleExamVM vm) {
        this.vm = vm;

        lblModule.textProperty().bind(vm.moduleIdProperty().concat(" - ").concat(vm.nameProperty()));

        vm.selectedProperty().addListener((obs, oldVal, newVal) -> {
            lblModule.getParent().setStyle(newVal ? STYLE_SELECTED : STYLE_DEFAULT);
        });

        lblModule.getParent().setStyle(vm.isSelected() ? STYLE_SELECTED : STYLE_DEFAULT);
    }

    @FXML
    private void onTileClicked() {
        if (vm != null) {
            vm.setSelected(!vm.isSelected());
        }
    }
}
