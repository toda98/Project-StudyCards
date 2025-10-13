package de.uniol.studycards.gui.screencomponents.moduleexam;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for a selectable module-exam tile.
 * Binds a {@link ModuleExamVM} to the label text, reflects selection state
 * via inline border styles, and toggles selection on click.
 */
public class ModuleExamTileController {

    @FXML private Label lblModule;

    private ModuleExamVM vm;

    // ----------- Inline Styles ----------
    private static final String STYLE_DEFAULT =
            "-fx-border-color: black; -fx-border-width: 2; -fx-padding: 8 12;";
    private static final String STYLE_SELECTED =
            "-fx-border-color: #26cefa; -fx-border-width: 2; -fx-padding: 8 12;";


    /**
     * Injects the view model and establishes bindings.
     */
    public void setViewModel(ModuleExamVM vm) {
        this.vm = vm;
        bind(vm);
    }

    /**
     * Binds UI state to the given view model
     */
    public void bind(ModuleExamVM vm) {
        this.vm = vm;

        lblModule.textProperty().bind(vm.moduleIdProperty().concat(" - ").concat(vm.nameProperty()));

        vm.selectedProperty().addListener((obs, oldVal, newVal) -> {
            lblModule.getParent().setStyle(newVal ? STYLE_SELECTED : STYLE_DEFAULT);
        });

        lblModule.getParent().setStyle(vm.isSelected() ? STYLE_SELECTED : STYLE_DEFAULT);
    }

    /**
     * FXML click handler: toggles the view model’s {@code selected} flag.
     */
    @FXML
    private void onTileClicked() {
        if (vm != null) {
            vm.setSelected(!vm.isSelected());
        }
    }
}
