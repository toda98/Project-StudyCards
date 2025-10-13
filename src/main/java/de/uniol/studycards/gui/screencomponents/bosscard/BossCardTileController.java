package de.uniol.studycards.gui.screencomponents.bosscard;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

/**
 * Controller for a compact BossCardTile.
 * Binds a {@link BossCardVM} to FXML labels and auto-adjusts label font sizes
 * to keep name/description within a maximum number of lines.
 */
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

        setupLabelBehavior(lblName, 2, 9, 11); // max 2 Zeilen, Font 9–11pt
        setupLabelBehavior(lblDesc, 2, 9, 11);
    }

    private void setupLabelBehavior(Label label, int maxLines, double minPt, double maxPt) {
        label.setWrapText(true);
        label.setTextOverrun(OverrunStyle.CLIP); // kein "..."
        label.setMinHeight(Region.USE_PREF_SIZE);

        // Reagiere auf Text- und Breitenänderungen
        label.textProperty().addListener((o, oldV, newV) -> autoFit(label, maxLines, minPt, maxPt));
        label.widthProperty().addListener((o, oldV, newV) -> autoFit(label, maxLines, minPt, maxPt));

        // Erste Anpassung nach dem Laden
        label.sceneProperty().addListener((o, oldScene, newScene) -> {
            if (newScene != null) {
                Platform.runLater(() -> autoFit(label, maxLines, minPt, maxPt));
            }
        });
    }

    // ---------- Private Methods ----------
    private void autoFit(Label label, int maxLines, double minPt, double maxPt) {
        double targetWidth = Math.max(1, label.getWidth());
        if (targetWidth <= 1) return;

        // Versuche von groß nach klein, bis Text in maxLines passt
        for (double size = maxPt; size >= minPt; size -= 0.5) {
            label.setFont(Font.font(size));

            Text probe = new Text(label.getText());
            probe.setFont(label.getFont());
            probe.setWrappingWidth(targetWidth);
            // Näherung der Zeilenhöhe
            double lineHeight = size * 1.2;
            double textHeight = probe.getBoundsInLocal().getHeight();
            int lines = (int) Math.ceil(textHeight / Math.max(1, lineHeight));

            if (lines <= maxLines) {
                // Größe akzeptiert; Label-Höhe auf Pref setzen
                label.setMinHeight(Region.USE_PREF_SIZE);
                label.setPrefWidth(targetWidth);
                return;
            }
        }
        // Fallback: minimale Schrift lassen, clip statt "..."
        label.setTextOverrun(OverrunStyle.CLIP);
    }
}
