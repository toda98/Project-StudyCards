package de.uniol.studycards.gui.screencomponents.characterrating;

import de.uniol.studycards.gui.dto.CharacteristicDTO;
import de.uniol.studycards.gui.screens.characterrating.CharacterRatingPresenter;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

public final class CharacteristicCell extends ListCell<CharacteristicDTO> {

    private final CharacterRatingPresenter presenter;

    // UI
    private final Label nameLbl = new Label();
    private final StarRatingView stars = new StarRatingView(3);
    private final HBox root = new HBox(8, nameLbl, new HBox(), stars);

    // Binding bookkeeping
    private CharacteristicDTO boundItem;
    private ChangeListener<Number> itemToUiListener;
    private final ChangeListener<Number> uiToPresenterListener;

    public CharacteristicCell(CharacterRatingPresenter presenter) {
        this.presenter = presenter;

        setContentDisplay(ContentDisplay.GRAPHIC_ONLY);

        HBox spacer = (HBox) root.getChildren().get(1);
        HBox.setHgrow(spacer, Priority.ALWAYS);
        root.setAlignment(Pos.CENTER_LEFT);
        root.setPadding(new Insets(6, 8, 6, 8));
        nameLbl.setMaxWidth(Double.MAX_VALUE);
        nameLbl.setWrapText(true);

        uiToPresenterListener = (obs, oldV, newV) -> {
            CharacteristicDTO current = getItem();
            if (presenter != null && current != null && newV != null) {
                presenter.onStarsChanged(current.getId(), newV.intValue());
            }
        };
        stars.valueProperty().addListener(uiToPresenterListener);

        setGraphic(root);
    }

    @Override
    protected void updateItem(CharacteristicDTO item, boolean empty) {
        super.updateItem(item, empty);

        if (boundItem != null && itemToUiListener != null) {
            boundItem.starsProperty().removeListener(itemToUiListener);
            itemToUiListener = null;
        }
        boundItem = null;

        if (empty || item == null) {
            setGraphic(null);
            return;
        }

        nameLbl.setText(item.getName());

        itemToUiListener = (obs, oldV, newV) -> stars.setValue(newV == null ? 0 : newV.intValue());
        item.starsProperty().addListener(itemToUiListener);

        stars.setValue(item.getStars());
        boundItem = item;

        setGraphic(root);
    }
}
