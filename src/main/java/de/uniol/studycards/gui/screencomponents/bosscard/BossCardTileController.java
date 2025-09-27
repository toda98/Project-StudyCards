package de.uniol.studycards.gui.screencomponents.bosscard;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

public class BossCardTileController {
    @FXML private Label lblName, lblDesc, lblEffects;
    @FXML private Region img;

    private BossCardVM vm;

    public void setViewModel(BossCardVM vm) {
        this.vm = vm;
        bind();
    }

    private void bind() {
        lblName.textProperty().bind(vm.nameProperty());
        lblDesc.textProperty().bind(vm.descriptionProperty());
        lblEffects.textProperty().bind(vm.effectsTextProperty());
        // Optional: img styling über vm.imageUrl
    }
}
