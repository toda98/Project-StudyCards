package de.uniol.studycards.gui.common.fx;

import javafx.fxml.FXMLLoader;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * Helper for loading FXML views.
 * Uses a {@link FXMLLoader} to load a resource and optionally exposes the loader
 * (e.g., to access the controller or resources) via a callback.
 */
public final class FxLoader {
    private FxLoader() {}

    public static <T> T load(String resource, Consumer<FXMLLoader> afterLoad) {
        try {
            FXMLLoader l = new FXMLLoader(FxLoader.class.getResource(resource));
            T root = l.load();
            if (afterLoad != null) afterLoad.accept(l);
            return root;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load FXML: " + resource, e);
        }
    }
}
