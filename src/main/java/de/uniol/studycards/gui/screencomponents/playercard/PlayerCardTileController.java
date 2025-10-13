package de.uniol.studycards.gui.screencomponents.playercard;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

/**
 * Controller for a compact Player Card tile.
 * Binds a {@link PlayerCardVM} to FXML labels (name, energy cost, description, effects)
 * and auto-adjusts label font sizes to keep text within a set line limit.
 */
public class PlayerCardTileController {
    @FXML private Label lblName, lblCost, lblDesc, lblEffects;
    @FXML private Region img;

    private PlayerCardVM vm;

    /**
     * Injects the view model and establishes bindings.
     */
    public void setViewModel(PlayerCardVM vm) {
        this.vm = vm;
        bind();
    }


    // ---------- Private Methods ----------
    /**
     * Wires label texts to the view model and configures auto-fit behavior
     * for name/description labels.
     */
    private void bind() {
        lblName.textProperty().bind(vm.nameProperty());
        lblCost.textProperty().bind(vm.energyCostProperty().asString());
        lblDesc.textProperty().bind(vm.descriptionProperty());
        lblEffects.textProperty().bind(vm.effectsTextProperty());

        setupLabelBehavior(lblName, 2, 9, 11); // max 2 Zeilen, Font 9–11pt
        setupLabelBehavior(lblDesc, 2, 9, 10);
    }

    /**
     * Enables wrapping and CLIP overrun, then triggers auto-fit on text/width/scene changes.
     */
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

    /**
     * Iteratively shrinks font from {@code maxPt} to {@code minPt} until the text fits
     * into {@code maxLines} at the label’s current width; uses CLIP as fallback.
     */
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
