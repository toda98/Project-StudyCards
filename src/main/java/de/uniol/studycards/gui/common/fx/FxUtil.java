package de.uniol.studycards.gui.common.fx;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Small JavaFX utility helpers.
 * Currently provides a CSS-based blink effect for any {@link Node}.
 */
public class FxUtil {
    public static void blinkNode(Node node, String cssClass, int times, double interval) {
        if (node == null || cssClass == null || times <= 0) return;

        Timeline timeline = new Timeline();
        for (int i = 0; i < times * 2; i++) {
            boolean addClass = (i % 2 == 0);
            timeline.getKeyFrames().add(
                    new KeyFrame(Duration.seconds(i * interval), e -> {
                        if (addClass) {
                            if (!node.getStyleClass().contains(cssClass)) {
                                node.getStyleClass().add(cssClass);
                            }
                        } else {
                            node.getStyleClass().remove(cssClass);
                        }
                    })
            );
        }
        timeline.play();
    }
}
