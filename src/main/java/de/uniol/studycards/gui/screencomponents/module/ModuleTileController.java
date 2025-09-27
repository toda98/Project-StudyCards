package de.uniol.studycards.gui.screencomponents.module;

import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;

public class ModuleTileController {
    @FXML private Label lblModuleId, lblProgress;
    @FXML private ProgressBar pb;

    private ModuleProgressVM vm;

    public void setViewModel(ModuleProgressVM vm) {
        this.vm = vm;
        bind();
    }

    private void bind() {
        lblModuleId.textProperty().bind(vm.moduleIdProperty());
        lblProgress.textProperty().bind(
                Bindings.createStringBinding(
                        () -> Math.max(0, vm.getProgress()) + " / " + Math.max(0, vm.getRequired()),
                        vm.progressProperty(), vm.requiredProperty()
                )
        );
        pb.progressProperty().bind(
                Bindings.createDoubleBinding(
                        () -> {
                            int req = Math.max(0, vm.getRequired());
                            int prog = Math.max(0, vm.getProgress());
                            return req == 0 ? 0.0 : Math.min(1.0, (double) prog / (double) req);
                        },
                        vm.progressProperty(), vm.requiredProperty()
                )
        );
    }
}
