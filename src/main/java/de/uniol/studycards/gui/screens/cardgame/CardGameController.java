package de.uniol.studycards.gui.screens.cardgame;

import de.uniol.studycards.gui.screencomponents.bosscard.BossCardVM;
import de.uniol.studycards.gui.screencomponents.module.ModuleProgressVM;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class CardGameController implements ICardGameView {

    private CardGamePresenter presenter;

    // ---------- FXML: linke Seite ----------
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
    @FXML private Button btnEndTurn; // falls benötigt

    // ---------- FXML: Text ----------
    @FXML private Label lblBreakdown;

    @FXML
    private void initialize() {
        // Presenter wird i. d. R. vom Aufrufer gesetzt; falls nicht, hier anlegen:
        // presenter = new CardGamePresenter(App.getFacade(), this, App.getSceneManager());
        if (presenter != null) {
            presenter.onInit();
        }
    }

    // ---------- ICardGameView ----------
    @Override
    public void setPresenter(CardGamePresenter presenter) {
        this.presenter = presenter;
        // Falls initialize() bereits gelaufen ist, Initialisierung hier nachziehen:
        if (lblPhase != null) {
            this.presenter.onInit();
        }
    }

    @Override
    public void showModules(List<ModuleProgressVM> modules) {
        flowModuleTiles.getChildren().clear();
        if (modules == null || modules.isEmpty()) {
            flowModuleTiles.getChildren().add(emptyPlaceholder("Keine Module ausgewählt."));
            return;
        }
        // TODO: Hier später ModuleTile.fxml laden und VM binden.
        for (ModuleProgressVM m : modules) {
            flowModuleTiles.getChildren().add(simpleModuleNode(m));
        }
    }

    @Override
    public void showPlayerHand(List<PlayerCardVM> hand) {
        flowHand.getChildren().clear();
        if (hand == null || hand.isEmpty()) {
            flowHand.getChildren().add(emptyPlaceholder("Keine Handkarten."));
            return;
        }
        // TODO: Hier später PlayerCardTile.fxml laden und VM binden (+ Klick/ Hover → Preview).
        for (PlayerCardVM c : hand) {
            Node n = simplePlayerCardNode(c);
            attachPreviewHandlers(n, c);
            flowHand.getChildren().add(n);
        }
    }

    @Override
    public void showSelectedCards(List<PlayerCardVM> selected) {
        flowSelected.getChildren().clear();
        if (selected == null || selected.isEmpty()) {
            flowSelected.getChildren().add(emptyPlaceholder("Keine Karten ausgewählt."));
            return;
        }
        // TODO: Hier später PlayerCardTile.fxml laden; Klick → aus Auswahl entfernen etc.
        for (PlayerCardVM c : selected) {
            Node n = simplePlayerCardNode(c);
            attachPreviewHandlers(n, c);
            flowSelected.getChildren().add(n);
        }
    }

    @Override
    public void showBossCards(List<BossCardVM> bosses) {
        flowBossCards.getChildren().clear();
        if (bosses == null || bosses.isEmpty()) {
            flowBossCards.getChildren().add(emptyPlaceholder("Keine Bosskarten aktiv."));
            return;
        }
        // TODO: Hier später BossCardTile.fxml laden; Hover → Preview
        for (BossCardVM b : bosses) {
            Node n = simpleBossCardNode(b);
            attachPreviewHandlers(n, b);
            flowBossCards.getChildren().add(n);
        }
    }

    @Override
    public void setPhase(String phase) {
        lblPhase.setText(phase == null ? "—" : phase);
    }

    @Override
    public void setRound(int round) {
        lblRound.setText(Integer.toString(Math.max(1, round)));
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
        current = Math.max(0, current);
        max = Math.max(0, max);
        lblEnergy.setText(current + " / " + max);
        flowEnergyStars.getChildren().clear();
        for (int i = 0; i < max; i++) {
            Region star = new Region();
            star.setPrefSize(12, 12);
            star.setStyle(i < current
                    ? "-fx-background-color: cornflowerblue; -fx-background-radius: 6;"
                    : "-fx-background-color: lightgray; -fx-background-radius: 6;");
            flowEnergyStars.getChildren().add(star);
        }
    }

    @Override
    public void setEffectSummary(String text) {
        lblEffectSummary.setText(text == null ? "" : text);
    }

    @Override
    public void setDetailPreview(PlayerCardVM vm) {
        boxDetailHost.getChildren().setAll(simplePlayerCardLarge(vm));
        // TODO: später ersetzen durch geladenes PlayerCardTile.fxml in "groß"
    }

    @Override
    public void setDetailPreview(BossCardVM vm) {
        boxDetailHost.getChildren().setAll(simpleBossCardLarge(vm));
        // TODO: später ersetzen durch geladenes BossCardTile.fxml in "groß"
    }

    @Override
    public void clearDetailPreview() {
        boxDetailHost.getChildren().clear();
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

    // ---------- Helpers (temporär „simple“ Nodes, später Tiles laden) ----------

    private Node emptyPlaceholder(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: gray;");
        return l;
    }

    private Node simpleModuleNode(ModuleProgressVM vm) {
        VBox box = tileBase();
        Label title = new Label(vm.getModuleId());
        title.setStyle("-fx-font-weight: bold;");
        ProgressBar pb = new ProgressBar();
        pb.setPrefWidth(140);
        int req = Math.max(0, vm.getRequired());
        int prog = Math.max(0, vm.getProgress());
        pb.setProgress(req == 0 ? 0 : Math.min(1.0, (double) prog / (double) req));
        Label lbl = new Label(prog + " / " + req);
        box.getChildren().addAll(title, pb, lbl);
        return box;
    }

    private Node simplePlayerCardNode(PlayerCardVM vm) {
        VBox box = tileBase();
        HBox title = new HBox(8);
        Label name = new Label(vm.getName());
        name.setStyle("-fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        Label cost = new Label(Integer.toString(Math.max(0, vm.getEnergyCost())));
        cost.setStyle("-fx-font-weight: bold; -fx-font-size: 16;");
        title.getChildren().addAll(name, spacer, cost);

        Label desc = new Label(vm.getDescription() == null ? "—" : vm.getDescription());
        desc.setWrapText(true);
        Label eff = new Label(vm.getEffectsText());
        eff.setWrapText(true);
        eff.setStyle("-fx-font-size: 11;");
        box.getChildren().addAll(title, desc, eff);
        return box;
    }

    private Node simpleBossCardNode(BossCardVM vm) {
        VBox box = tileBase();
        Label name = new Label(vm.getName());
        name.setStyle("-fx-font-weight: bold;");
        Label desc = new Label(vm.getDescription() == null ? "—" : vm.getDescription());
        desc.setWrapText(true);
        Label eff = new Label(vm.getEffectsText());
        eff.setWrapText(true);
        eff.setStyle("-fx-font-size: 11;");
        box.getChildren().addAll(name, desc, eff);
        return box;
    }

    private Node simplePlayerCardLarge(PlayerCardVM vm) {
        VBox box = tileLargeBase();
        box.getChildren().add(simplePlayerCardNode(vm));
        return box;
    }

    private Node simpleBossCardLarge(BossCardVM vm) {
        VBox box = tileLargeBase();
        box.getChildren().add(simpleBossCardNode(vm));
        return box;
    }

    private VBox tileBase() {
        VBox box = new VBox(6);
        box.setPrefWidth(200);
        box.setStyle("-fx-background-color: white; -fx-border-color: lightgray; -fx-background-radius: 8; -fx-border-radius: 8; -fx-padding: 8;");
        return box;
    }

    private VBox tileLargeBase() {
        VBox box = new VBox(6);
        box.setPrefWidth(280);
        box.setStyle("-fx-background-color: white; -fx-border-color: #cfcfcf; -fx-background-radius: 10; -fx-border-radius: 10; -fx-padding: 10;");
        return box;
    }

    private void attachPreviewHandlers(Node n, PlayerCardVM vm) {
        n.setOnMouseEntered(e -> { if (presenter != null) presenter.onCardHovered(vm); });
        n.setOnMouseExited(e ->  { if (presenter != null) presenter.onCardHoverExit(); });
    }

    private void attachPreviewHandlers(Node n, BossCardVM vm) {
        n.setOnMouseEntered(e -> { if (presenter != null) presenter.onCardHovered(vm); });
        n.setOnMouseExited(e ->  { if (presenter != null) presenter.onCardHoverExit(); });
    }
}
