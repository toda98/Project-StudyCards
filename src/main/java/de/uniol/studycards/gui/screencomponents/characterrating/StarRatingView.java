package de.uniol.studycards.gui.screencomponents.characterrating;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Simple JavaFX star-rating control (0..maxStars).
 * Renders Unicode stars (☆/★) in an {@link HBox}; clicking a star sets
 * the rating to its index, clicking the currently selected star resets to 0.
 */
public class StarRatingView extends HBox {

    private final int maxStars;
    private final IntegerProperty value = new SimpleIntegerProperty(this, "value", 0);
    private final BooleanProperty editable = new SimpleBooleanProperty(this, "editable", true);

    private final Label[] stars;

    public StarRatingView(int maxStars) {
        if (maxStars < 1) throw new IllegalArgumentException("maxStars must be >= 1");
        this.maxStars = maxStars;
        this.stars = new Label[maxStars];

        setAlignment(Pos.CENTER_RIGHT);
        setSpacing(4);

        for (int i = 0; i < maxStars; i++) {
            final int index = i + 1; // 1..max
            Label star = new Label("☆");
            star.getStyleClass().addAll("star");
            star.setFocusTraversable(false);

            star.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
                if (!isEditable()) return;
                int current = getValue();
                int newVal = (current == index ? 0 : index);
                setValue(newVal);
                e.consume();
            });

            stars[i] = star;
            getChildren().add(star);
        }

        value.addListener((obs, oldV, newV) -> render(newV == null ? 0 : newV.intValue()));
        render(getValue());

        editable.addListener((obs, oldV, isEditable) -> {
            for (Label s : stars) {
                if (isEditable) {
                    if (!s.getStyleClass().contains("clickable")) s.getStyleClass().add("clickable");
                } else {
                    s.getStyleClass().remove("clickable");
                }
            }
        });
        if (isEditable()) {
            for (Label s : stars) if (!s.getStyleClass().contains("clickable")) s.getStyleClass().add("clickable");
        }
    }

    // ---------- Getter & Setter ----------
    public final int getValue() { return value.get(); }
    public final void setValue(int v) {
        if (v < 0) v = 0;
        if (v > maxStars) v = maxStars;
        value.set(v);
    }


    // ---------- Properties ----------
    public final IntegerProperty valueProperty() { return value; }
    public final boolean isEditable() { return editable.get(); }


    // ---------- Private Methods ----------
    private void render(int v) {
        for (int i = 0; i < maxStars; i++) {
            boolean filled = v >= (i + 1);
            stars[i].setText(filled ? "★" : "☆");
            if (filled) {
                if (!stars[i].getStyleClass().contains("filled")) stars[i].getStyleClass().add("filled");
            } else {
                stars[i].getStyleClass().remove("filled");
            }
        }
    }
}
