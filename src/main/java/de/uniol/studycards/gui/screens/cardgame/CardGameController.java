package de.uniol.studycards.gui.screens.cardgame;

import de.uniol.studycards.gui.common.fx.FxLoader;
import de.uniol.studycards.gui.common.fx.FxUtil;
import de.uniol.studycards.gui.screencomponents.bosscard.BossCardTileController;
import de.uniol.studycards.gui.screencomponents.bosscard.BossCardVM;
import de.uniol.studycards.gui.screencomponents.module.ModuleProgressVM;
import de.uniol.studycards.gui.screencomponents.module.ModuleTileController;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardTileController;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;

import java.util.List;

public class CardGameController implements ICardGameView {

    private CardGamePresenter presenter;
    private int pendingSelectedEnergyCost = 0;

    // ---------- FXML: linke Seite ----------
    @FXML private BorderPane bpSelectedCards;
    @FXML private FlowPane flowModuleTiles;
    @FXML private FlowPane flowSelected;
    @FXML private FlowPane flowHand;
    @FXML private FlowPane flowBossCards;
    @FXML private HBox boxDetailHost;
    @FXML private Label lblModuleLpBreakdown;

    // ---------- FXML: rechte Seite ----------
    @FXML private Label lblPhase;
    @FXML private Label lblRound;
    @FXML private Label lblStress;
    @FXML private ProgressBar pbStress;
    @FXML private Label lblEnergy;
    @FXML private FlowPane flowEnergyStars;

    // ---------- FXML: Effekt-Zusammenfassung ----------
    @FXML private Label lblEffectSummary;

    // ---------- FXML: Buttons ----------
    @FXML private Button btnEndTurn;
    @FXML private Button btnHelp;

    // ---------- FXML: Text ----------
    @FXML private Label lblBreakdown;

    @FXML
    private void initialize() {}


    // ---------- ICardGameView ----------
    @Override
    public void bindModules(ObservableList<ModuleProgressVM> modules) {
        renderModules(modules); // initial render
        modules.addListener((ListChangeListener<ModuleProgressVM>) c -> renderModules(modules));
    }

    @Override
    public void bindHandCards(ObservableList<PlayerCardVM> hand) {
        renderHand(hand); // initialer Render
        hand.addListener((ListChangeListener<PlayerCardVM>) change -> renderHand(hand));
    }

    @Override
    public void bindSelectedCards(ObservableList<PlayerCardVM> selected) {
        renderSelected(selected); // initialer Render
        selected.addListener((ListChangeListener<PlayerCardVM>) change -> renderSelected(selected));
    }

    @Override
    public void bindBossCards(ObservableList<BossCardVM> bosses) {
        renderBosses(bosses); // initialer Render
        bosses.addListener((ListChangeListener<BossCardVM>) change -> renderBosses(bosses));
    }

    @Override
    public void setModuleLpBreakdown(String text) {
        lblModuleLpBreakdown.setText(text == null ? "" : text);
    }

    @Override
    public void setPhase(String phase) {
        lblPhase.setText(phase == null ? "—" : "Phase: " + phase);
    }

    @Override
    public void setRound(int round) {
        lblRound.setText("Runde: " + round);
    }

    @Override
    public void setStress(int current, int max) {
        current = Math.max(0, current);
        max = Math.max(1, max);
        lblStress.setText(current + " / " + max);
        pbStress.setProgress(Math.min(1.0, (double) current / (double) max));
    }

    @Override
    public void setEnergy(int current, int max) {
        setEnergyPreview(current, max, 0);
    }

    @Override
    public void setEnergyPreview(int current, int max, int selectedCost) {
        pendingSelectedEnergyCost = Math.max(0, selectedCost);
        current = Math.max(0, current);
        max = Math.max(0, max);

        int previewCurrent = Math.max(0, current - pendingSelectedEnergyCost);
        lblEnergy.setText(previewCurrent + " / " + max);

        flowEnergyStars.getChildren().clear();

        // Zeichnen: max Kreise
        for (int i = 0; i < max; i++) {
            Region dot = new Region();
            dot.getStyleClass().add("energy-dot");

            boolean available = i < previewCurrent;
            boolean reserved  = i >= previewCurrent && i < current;

            if (reserved) {
                dot.getStyleClass().add("energy-reserved");
            } else if (available) {
                dot.getStyleClass().add("energy-available");
            } else {
                dot.getStyleClass().add("energy-empty");
            }
            flowEnergyStars.getChildren().add(dot);
        }
    }

    @Override
    public void setEffectSummary(String text) {
        lblEffectSummary.setText(text == null ? "" : text);
    }

    @Override
    public void showInfo(String message) {
        // Minimal: Console; ersetze durch Dialog/Toast
        System.out.println("[INFO] " + message);
    }

    @Override
    public void showError(String message) {
        System.err.println("[ERROR] " + message);
    }


    // ---------- Getter & Setter ----------
    @Override
    public void setPresenter(CardGamePresenter presenter) {
        this.presenter = presenter;
        presenter.onInit();
    }
    public CardGamePresenter getPresenter() { return presenter; }


    // ---------- Event-Handler aus FXML ----------
    @FXML
    private void onEndTurnClicked() {
        if (presenter != null) presenter.onEndTurnClicked();
    }

    @FXML
    private void onHelpClicked() {
        if (presenter != null) presenter.onHelpClicked();
    }

    @FXML
    private void onOptionsClicked() {
        if (presenter != null) presenter.onOptionsClicked();
    }


    // ---------- Private Helpers ----------
    private Node emptyPlaceholder(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: gray;");
        return l;
    }

    private void attachPreviewHandlers(Node n, ModuleProgressVM vm) {
        n.setOnMouseEntered(e -> { if (presenter != null) presenter.onModuleTileHovered(vm); });
        n.setOnMouseExited(e ->  { if (presenter != null) presenter.onHoverExit(); });
    }

    private void attachPreviewHandlers(Node n, PlayerCardVM vm) {
        n.setOnMouseEntered(e -> { if (presenter != null) presenter.onCardHovered(vm); });
        n.setOnMouseExited(e ->  { if (presenter != null) presenter.onHoverExit(); });
    }

    private void attachPreviewHandlers(Node n, BossCardVM vm) {
        n.setOnMouseEntered(e -> { if (presenter != null) presenter.onCardHovered(vm); });
        n.setOnMouseExited(e ->  { if (presenter != null) presenter.onHoverExit(); });
    }

    private void renderModules(List<ModuleProgressVM> modules) {
        flowModuleTiles.getChildren().clear();
        if (modules == null || modules.isEmpty()) {
            flowModuleTiles.getChildren().add(emptyPlaceholder("Keine Module ausgewählt."));
            return;
        }
        for (ModuleProgressVM vm : modules) {
            Node n = createModuleTile(vm);
            attachPreviewHandlers(n, vm);
            flowModuleTiles.getChildren().add(n);
        }
    }

    private void renderHand(List<PlayerCardVM> hand) {
        flowHand.getChildren().clear();
        if (hand == null || hand.isEmpty()) {
            flowHand.getChildren().add(emptyPlaceholder("Keine Handkarten."));
            return;
        }
        for (PlayerCardVM vm : hand) {
            Node n = createPlayerCardTile(vm, true);
            attachPreviewHandlers(n, vm);
            flowHand.getChildren().add(n);
        }
    }

    private void renderSelected(List<PlayerCardVM> selected) {
        flowSelected.getChildren().clear();
        if (selected == null || selected.isEmpty()) {
            flowSelected.getChildren().add(emptyPlaceholder("Keine Karten ausgewählt."));
            return;
        }
        for (PlayerCardVM vm : selected) {
            Node n = createPlayerCardTile(vm, false);
            attachPreviewHandlers(n, vm);
            flowSelected.getChildren().add(n);
        }
    }

    private void renderBosses(List<BossCardVM> bosses) {
        flowBossCards.getChildren().clear();
        if (bosses == null || bosses.isEmpty()) {
            flowBossCards.getChildren().add(emptyPlaceholder("Keine Bosskarten aktiv."));
            return;
        }
        for (BossCardVM vm : bosses) {
            Node n = createBossCardTile(vm);
            attachPreviewHandlers(n, vm);
            flowBossCards.getChildren().add(n);
        }
    }


    // ---------- Helpers für GUI-Visuals ----------
    public void triggerEnergyBlink() {
        // Label blinken
        FxUtil.blinkNode(lblEnergy, "blink-text-red", 3, 0.3);

        // Alle Energie-Sterne blinken
        for (Node dot : flowEnergyStars.getChildren()) {
            FxUtil.blinkNode(dot, "blink-energy-red", 3, 0.3);
        }
    }

    public void triggerSelectedCardsBlink() {
        if (flowSelected == null) return;

        Parent p = flowSelected.getParent();
        Node target = flowSelected;

        while (p != null) {
            if (p instanceof VBox) {
                target = p;
                break;
            }
            p = p.getParent();
        }

        FxUtil.blinkNode(target, "blink-border-red", 3, 0.3);
    }


    // ---------- Helpers für Tiles ----------
    private Node createPlayerCardTile(PlayerCardVM vm, boolean fromHand) {
        Node root = FxLoader.load("/tiles/PlayerCardTile.fxml", l -> {
            PlayerCardTileController ctrl = l.getController();
            ctrl.setViewModel(vm);
        });

        EventHandler<MouseEvent> handler = e -> {
            if (presenter != null) {
                if (fromHand) presenter.onPlayerCardClicked(vm);
                else presenter.onSelectedCardClicked(vm);
            }
            e.consume();
        };

        root.setOnMouseClicked(handler);
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, handler);

        root.setFocusTraversable(false);
        if (root instanceof Parent p) {
            p.setPickOnBounds(true);
            for (Node child : p.getChildrenUnmodifiable()) {
                child.addEventFilter(MouseEvent.MOUSE_PRESSED, handler);
                if (child instanceof Parent cp) {
                    cp.setPickOnBounds(true);
                }
            }
        }
        return root;
    }

    private Node createBossCardTile(BossCardVM vm) {
        return FxLoader.load("/tiles/BossCardTile.fxml", l -> {
            BossCardTileController ctrl = l.getController();
            ctrl.setViewModel(vm);
        });
    }

    private Node createModuleTile(ModuleProgressVM vm) {
        return FxLoader.load("/tiles/ModuleTile.fxml", l -> {
            ModuleTileController ctrl = l.getController();
            ctrl.setViewModel(vm);
        });
    }


    // ---------- Currently not used ----------
    @Override
    public void setDetailPreview(PlayerCardVM vm) {
//        Node root = FxLoader.load("/tiles/PlayerCardTile.fxml", l -> {
//            PlayerCardTileController ctrl = l.getController();
//            ctrl.setViewModel(vm);
//        });
//        boxDetailHost.getChildren().setAll(root);
    }

    @Override
    public void setDetailPreview(BossCardVM vm) {
//        Node root = FxLoader.load("/tiles/BossCardTile.fxml", l -> {
//            BossCardTileController ctrl = l.getController();
//            ctrl.setViewModel(vm);
//        });
//        boxDetailHost.getChildren().setAll(root);
    }

    @Override
    public void setDetailPreview(ModuleProgressVM vm) {
//        Node root = FxLoader.load("/tiles/ModuleTile.fxml", l -> {
//            ModuleTileController ctrl = l.getController();
//            ctrl.setViewModel(vm);
//        });
//        boxDetailHost.getChildren().setAll(root);
    }

    @Override
    public void clearDetailPreview() {
//        boxDetailHost.getChildren().clear();
    }
}
