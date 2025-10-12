package de.uniol.studycards.gui.screencomponents.playercard;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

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

        setupLabelBehavior(lblName, 2, 9, 11); // max 2 Zeilen, Font 9–11pt
        setupLabelBehavior(lblDesc, 2, 9, 10);
    }

    private void setupLabelBehavior(Label label, int maxLines, double minPt, double maxPt) {
        label.setWrapText(true);
        label.setTextOverrun(OverrunStyle.CLIP);
        label.setMinHeight(Region.USE_PREF_SIZE);

        label.textProperty().addListener((o, oldV, newV) -> autoFit(label, maxLines, minPt, maxPt));
        label.widthProperty().addListener((o, oldV, newV) -> autoFit(label, maxLines, minPt, maxPt));

        label.sceneProperty().addListener((o, oldScene, newScene) -> {
            if (newScene != null) {
                Platform.runLater(() -> autoFit(label, maxLines, minPt, maxPt));
            }
        });
    }

    private void autoFit(Label label, int maxLines, double minPt, double maxPt) {
        double targetWidth = Math.max(1, label.getWidth());
        if (targetWidth <= 1) return;

        for (double size = maxPt; size >= minPt; size -= 0.5) {
            label.setFont(Font.font(size));

            Text probe = new Text(label.getText());
            probe.setFont(label.getFont());
            probe.setWrappingWidth(targetWidth);

            double lineHeight = size * 1.2;
            double textHeight = probe.getBoundsInLocal().getHeight();
            int lines = (int) Math.ceil(textHeight / Math.max(1, lineHeight));

            if (lines <= maxLines) {
                label.setMinHeight(Region.USE_PREF_SIZE);
                label.setPrefWidth(targetWidth);
                return;
            }
        }
        label.setTextOverrun(OverrunStyle.CLIP);
    }
}
