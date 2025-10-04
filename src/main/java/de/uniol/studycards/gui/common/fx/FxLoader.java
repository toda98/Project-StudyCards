package de.uniol.studycards.gui.common.fx;

import javafx.fxml.FXMLLoader;
import java.io.IOException;
import java.util.function.Consumer;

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
