package de.uniol.studycards.gui.screencomponents.playercard;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

public class PlayerCardTileController {
    @FXML private Label lblName, lblCost, lblDesc, lblEffects;
    @FXML private Region img;

    private PlayerCardVM vm;

    public void setViewModel(PlayerCardVM vm) {
        this.vm = vm;
        bind();
    }

    private void bind() {
        lblName.textProperty().bind(vm.nameProperty());
        lblCost.textProperty().bind(vm.energyCostProperty().asString());
        lblDesc.textProperty().bind(vm.descriptionProperty());
        lblEffects.textProperty().bind(vm.effectsTextProperty());
        // Bild: wenn imageUrl verwendet wird, hier setzen BackgroundImage oder CSS-Klasse dynamisch
        // Beispiel (später): img.setStyle("-fx-background-image: url('" + vm.getImageUrl() + "'); ...");
    }
}
