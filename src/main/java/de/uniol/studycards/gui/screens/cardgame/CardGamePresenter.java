package de.uniol.studycards.gui.screens.cardgame;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.common.DtoMapper;
import de.uniol.studycards.gui.dto.*;
import de.uniol.studycards.gui.dto.enums.OperatorTypeDTO;
import de.uniol.studycards.gui.dto.enums.PhaseTransitionTypeDTO;
import de.uniol.studycards.gui.dto.enums.ResourceTypeDTO;
import de.uniol.studycards.gui.dto.enums.RoundPhaseTypeDTO;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.screencomponents.bosscard.BossCardVM;
import de.uniol.studycards.gui.screencomponents.module.ModuleProgressVM;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CardGamePresenter {

    private final AppFacade appFacade;
    private final ICardGameView view;
    private final SceneManager sceneManager;

    private final ObservableList<ModuleProgressVM> moduleVMs = FXCollections.observableArrayList();
    private final ObservableList<PlayerCardVM> handCards = FXCollections.observableArrayList();
    private final ObservableList<PlayerCardVM> selectedCards = FXCollections.observableArrayList();
    private final ObservableList<BossCardVM> bossCards = FXCollections.observableArrayList();

    private boolean transitionInProgress = false;

    public CardGamePresenter(AppFacade appFacade, ICardGameView view, SceneManager sceneManager) {
        this.appFacade = appFacade;
        this.view = view;
        this.sceneManager = sceneManager;
        this.view.setPresenter(this);
    }

    public void onInit() {
        // Player-Status
        PlayerDTO player = appFacade.refreshPlayerSnapshot();
        view.setStress(player.getStressCur(), player.getStressMax());
        view.setEnergy(player.getEnergyCur(), player.getEnergyMax());
        player.energyCurProperty().addListener((obs, o, n) -> view.setEnergy(n.intValue(), player.getEnergyMax()));
        player.energyMaxProperty().addListener((obs,o,n)-> view.setEnergy(player.getEnergyCur(), n.intValue()));
        player.stressCurProperty().addListener((obs,o,n)-> view.setStress(n.intValue(), player.getStressMax()));
        player.stressMaxProperty().addListener((obs,o,n)-> view.setStress(player.getStressCur(), n.intValue()));

        // Listen binden
        view.bindModules(moduleVMs);
        view.bindHandCards(handCards);
        view.bindSelectedCards(selectedCards);
        view.bindBossCards(bossCards);

        // Initial laden
        refreshModules();
        handCards.setAll(appFacade.getCurrentHandCards().stream().map(this::mapPlayerCardDTO).toList());

        // Bosskarten bevorzugt aus Cache (Rückkehr aus Keep-View), sonst normal
        List<CardDTO> boss = appFacade.getLastBossCardsCachedFirst();
        if (!boss.isEmpty()) {
            bossCards.setAll(boss.stream().map(this::mapBossCardDTO).toList());
        } else {
            bossCards.setAll(appFacade.getLastBossCards().stream().map(this::mapBossCardDTO).toList());
        }

        // Phase/Runde
        GameStatusDTO status = appFacade.getGameStatusInfo();
        view.setPhase(computePhaseLabel(status));
        view.setRound(status.getTurn());

        // Resume-Hook registrieren (wird nach Keep-View aufgerufen)
        appFacade.registerCardGameResumeHook(() -> {
            handCards.setAll(appFacade.getCurrentHandCards().stream().map(this::mapPlayerCardDTO).toList());
            selectedCards.clear();
            view.setEffectSummary("");

            List<CardDTO> boss2 = appFacade.getLastBossCardsCachedFirst();
            bossCards.setAll(boss2.stream().map(this::mapBossCardDTO).toList());

            refreshModules();

            GameStatusDTO st = appFacade.getGameStatusInfo();
            view.setPhase(DtoMapper.toDisplayName(st.getPhase()));
            view.setRound(st.getTurn());

            PlayerDTO p = appFacade.getPlayerDtoOrNull();
            if (p != null) {
                view.setEnergy(p.getEnergyCur(), p.getEnergyMax());
                view.setEnergyPreview(p.getEnergyCur(), p.getEnergyMax(), 0);
            }

            updateBreakdowns();
            checkAndMaybeTransition();
        });

        checkAndMaybeTransition();
    }


    // ---------- Buttons ----------
    public void onEndTurnClicked() {
        List<Integer> order = buildSelectedIndicesForCurrentHand();
        appFacade.stageUnplayedFromCurrentHand(order);

        if (!appFacade.tryPlaySelectedInOrder(order)) {
            view.triggerEnergyBlink();
            view.triggerSelectedCardsBlink();
            return;
        }

        PlayerDTO pAfterPlay = appFacade.refreshPlayerSnapshot();
        if (pAfterPlay != null) {
            view.setEnergy(pAfterPlay.getEnergyCur(), pAfterPlay.getEnergyMax());
        }

        if (appFacade.tryFinalizeAndSkipKeepIfDone()) {
            refreshModules();
            updateBreakdowns();

            GameStatusDTO status = appFacade.getGameStatusInfo();
            view.setPhase(computePhaseLabel(status));
            view.setRound(status.getTurn());

            PlayerDTO p = appFacade.getPlayerDtoOrNull();
            if (p != null) view.setEnergyPreview(p.getEnergyCur(), p.getEnergyMax(), 0);

            checkAndMaybeTransition();
            return;
        }

        if (appFacade.shouldGoToCardSelection()) {
            appFacade.stageUnplayedFromCurrentHand(order);
            selectedCards.clear();
            view.setEffectSummary("");
            sceneManager.showCardSelection();
            Platform.runLater(appFacade::notifyCardSelectionResumeRequested);
            return;
        }

        // Kein Keep-Dialog -> Turn direkt abschließen und nächste Runde starten
        appFacade.endTurnWithKeep(List.of());
        List<CardDTO> bossJustPlayed = appFacade.getLastBossCards();
        appFacade.beginNextTurn();

        handCards.setAll(appFacade.getCurrentHandCards().stream().map(this::mapPlayerCardDTO).toList());
        selectedCards.clear();
        view.setEffectSummary("");
        bossCards.setAll(bossJustPlayed.stream().map(this::mapBossCardDTO).toList());
        refreshModules();
        updateBreakdowns();

        GameStatusDTO status = appFacade.getGameStatusInfo();
        view.setPhase(computePhaseLabel(status));
        view.setRound(status.getTurn());

        // Energie-Vorschau resetten
        PlayerDTO p = appFacade.getPlayerDtoOrNull();
        if (p != null) view.setEnergyPreview(p.getEnergyCur(), p.getEnergyMax(), 0);

        checkAndMaybeTransition();
    }

    public void onHelpClicked() {
        view.showInfo("Hilfe kommt später");
    }

    public void onOptionsClicked() {
        view.showInfo("Optionen folgen.");
    }


    // ---------- Actions ----------
    public void onPlayerCardClicked(PlayerCardVM vm) {
        if (handCards.remove(vm)) {
            selectedCards.add(vm);
            updateEffectSummary();
        }
    }

    public void onSelectedCardClicked(PlayerCardVM vm) {
        if (selectedCards.remove(vm)) {
            handCards.add(vm);
            updateEffectSummary();
        }
    }


    // ---------- Private Methods ----------
    private PlayerCardVM mapPlayerCardDTO(CardDTO dto) {
        String eff = buildEffectsText(dto);
        return new PlayerCardVM(dto.getCardId(), dto.getName(), dto.getEnergyCost(),
                dto.getDescription(), eff, dto.getImagePath(), dto.getChoiceGroups());
    }

    private BossCardVM mapBossCardDTO(CardDTO dto) {
        String eff = buildEffectsText(dto);
        return new BossCardVM(dto.getName(), dto.getDescription(), eff, dto.getImagePath(), dto.getChoiceGroups());
    }

    private String buildEffectsText(CardDTO dto) {
        StringBuilder sb = new StringBuilder();

        // Sofort Effekte
        if (dto.getEffects() != null && !dto.getEffects().isEmpty()) {
            for (CardEffectLineDTO e : dto.getEffects()) {
                sb.append(e.toString()).append("\n");
            }
        }

        // Choice-Gruppen
        if (dto.getChoiceGroups() != null && !dto.getChoiceGroups().isEmpty()) {
            for (ChoiceGroupDTO g : dto.getChoiceGroups()) {
//                if (sb.length() > 0) sb.append("\n"); // Abstand zu vorherigen Effekten
                sb.append(g.getLabel()).append(":\n");
                for (ChoiceOptionDTO o : g.getOptions()) {
                    if (o.isNoEffect()) {
                        sb.append("kein Effekt (").append(o.getProbabilityPct()).append(" %)").append("\n");
                    } else {
                        sb.append(o.getEffect().toString())
                                .append(" (").append(o.getProbabilityPct()).append(" %)")
                                .append("\n");
                    }
                }
            }
        }

        // Trim letztes \n
        return (sb.length() == 0) ? "" : sb.substring(0, sb.length() - 1);
    }

    private void refreshModules() {
        RoundPhaseTypeDTO phase = appFacade.getGameStatusInfo().getPhase();

        if (phase == RoundPhaseTypeDTO.LECTURE_PERIOD || phase == RoundPhaseTypeDTO.LECTURE_FREE_PERIOD) {
            moduleVMs.setAll(
                    appFacade.getLectureModuleProgress().stream()
                            .map(dto -> new ModuleProgressVM(dto.getModuleId(), dto.getCurrentProgress(), dto.getRequiredProgress()))
                            .toList()
            );
        } else if (phase == RoundPhaseTypeDTO.EXAMINATION_PERIOD || phase == RoundPhaseTypeDTO.REPEAT_EXAMINATION) {
            moduleVMs.setAll(
                    appFacade.getExamModuleProgress().stream()
                            .map(dto -> new ModuleProgressVM(dto.getModuleId(), dto.getCurrentProgress(), dto.getRequiredProgress()))
                            .toList()
            );
        } else {
            moduleVMs.clear();
        }
    }

    private void updateEffectSummary() {
        List<CardDTO> handDtos = appFacade.getCurrentHandCards();
        if (selectedCards.isEmpty()) {
            view.setEffectSummary("");
            // Vorschau zurücksetzen
            PlayerDTO p = appFacade.getPlayerDtoOrNull();
            if (p != null) view.setEnergyPreview(p.getEnergyCur(), p.getEnergyMax(), 0);
            return;
        }

        // Indizes der ausgewählten Karten
        List<Integer> indices = selectedCards.stream()
                .map(vm -> findIndexById(vm.getCardId(), handDtos))
                .filter(i -> i >= 0)
                .toList();

        SelectedCardsSummaryDTO summary = appFacade.buildSelectedCardsSummary(indices);

        // Text ohne ENERGY_COST --> Ausgabe mit OperatorSymbolen
        String effects = summary.getAggregatedEffects().stream()
                .filter(e -> e.getResourceType() != ResourceTypeDTO.ENERGY_COST)
                .map(CardEffectLineDTO::toString)
                .collect(Collectors.joining("\n"));
        view.setEffectSummary(effects);

        // Energie-Vorschau basierend auf ENERGY_COST
        int selectedCost = summary.getAggregatedEffects().stream()
                .filter(e -> e.getResourceType() == ResourceTypeDTO.ENERGY_COST)
                .mapToInt(CardEffectLineDTO::getValue)
                .sum();

        PlayerDTO p = appFacade.getPlayerDtoOrNull();
        if (p != null) {
            view.setEnergyPreview(p.getEnergyCur(), p.getEnergyMax(), Math.abs(selectedCost));
        }
    }

    private void updateBreakdowns() {
        List<LearnBreakdownDTO> playerBd = appFacade.getLastPlayerLearnBreakdown();
        List<LearnBreakdownDTO> bossBd   = appFacade.getLastBossLearnBreakdown();

        String playerText = formatBreakdown("Player", playerBd);
        String bossText   = formatBreakdown("Boss", bossBd);

        String combined = Stream.of(playerText, bossText)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining("\n"));

        view.setModuleLpBreakdown(
                combined.isBlank() ? "Keine Lernfortschritte \nin dieser Runde." : combined
        );
    }

    private String formatBreakdown(String title, List<LearnBreakdownDTO> breakdown) {
        if (breakdown == null || breakdown.isEmpty()) return "";

        StringBuilder sb = new StringBuilder(title).append(":\n");
        for (LearnBreakdownDTO e : breakdown) {
            OperatorTypeDTO op = e.getDelta() >= 0 ? OperatorTypeDTO.ADDITION : OperatorTypeDTO.SUBTRACTION;
            String opSymbol = switch (op) {
                case ADDITION -> "+";
                case SUBTRACTION -> "-";
                case MULTIPLICATION -> "×";
                case DIVISION -> "÷";
                default -> "";
            };
            sb.append(" • ")
                    .append(e.getModuleId())
                    .append(" -> ")
                    .append(opSymbol)
                    .append(Math.abs(e.getDelta()))
                    .append(" Lernfortschritt\n");
        }
        return sb.toString();
    }

    private List<Integer> buildSelectedIndicesForCurrentHand() {
        List<CardDTO> handDtos = appFacade.getCurrentHandCards();
        return selectedCards.stream()
                .map(vm -> findIndexById(vm.getCardId(), handDtos))
                .filter(i -> i >= 0)
                .toList();
    }

    private int findIndexById(String cardId, List<CardDTO> handDtos) {
        for (int i = 0; i < handDtos.size(); i++) {
            if (java.util.Objects.equals(handDtos.get(i).getCardId(), cardId)) {
                return i;
            }
        }
        return -1;
    }

    private void checkAndMaybeTransition() {
        if (transitionInProgress) return;

        PhaseTransitionTypeDTO transition = appFacade.checkAndMaybeAdvancePhase();
        System.out.println("[DEBUG] PhaseTransitionType result = " + transition);

        switch (transition) {
            case EXAM_SELECTION_REQUIRED, RETAKE_SELECTION_REQUIRED -> {
                transitionInProgress = true;
                System.out.println("[FlowUI] -> Wechsel zur Prüfungswahl");
                Platform.runLater(() -> {
                    sceneManager.showExamSelection();
                    transitionInProgress = false;
                });
            }

            case RETAKE_FLOW_STARTED -> {
                transitionInProgress = true;
                System.out.println("[FlowUI] -> Retake-Flow gestartet -> Prüfungswahl für Wiederholungen");
                Platform.runLater(() -> {
                    sceneManager.showExamSelection();
                    transitionInProgress = false;
                });
            }

            case REPEAT_EXAMINATION_STARTED -> {
                appFacade.beginNextTurn();
                GameStatusDTO status = appFacade.getGameStatusInfo();
                view.setPhase(computePhaseLabel(status));
                view.setRound(status.getTurn());
                // Hand & Module aktualisieren
                handCards.setAll(appFacade.getCurrentHandCards().stream().map(this::mapPlayerCardDTO).toList());
                selectedCards.clear();
                view.setEffectSummary("");

                bossCards.clear();
                updateBreakdowns();

                refreshModules();

                PlayerDTO p = appFacade.getPlayerDtoOrNull();
                if (p != null) view.setEnergyPreview(p.getEnergyCur(), p.getEnergyMax(), 0);
            }

            case LECTURE_BLOCK_CONTINUES -> {
                appFacade.beginNextTurn();

                // UI aktualisieren (Hand/Boss/Module/Status)
                handCards.setAll(appFacade.getCurrentHandCards().stream().map(this::mapPlayerCardDTO).toList());
                selectedCards.clear();
                view.setEffectSummary("");
                bossCards.clear();
                refreshModules();

                GameStatusDTO status = appFacade.getGameStatusInfo();
                view.setPhase(computePhaseLabel(status));
                view.setRound(status.getTurn());
            }

            case NEXT_SEMESTER_STARTED -> {
                transitionInProgress = true;
                System.out.println("[FlowUI] -> Neues Semester gestartet -> Studienmodulübersicht");

                // Kontext reset, damit keine alte Phase aktiv bleibt
                appFacade.refreshPlayerSnapshot();
                Platform.runLater(() -> {
                    sceneManager.showStudyModuleOverview();
                    transitionInProgress = false;
                });
            }

            case NONE -> {
                GameStatusDTO status = appFacade.getGameStatusInfo();
                view.setPhase(computePhaseLabel(status));
                view.setRound(status.getTurn());
                refreshModules();
            }
        }
    }

    private String computePhaseLabel(GameStatusDTO status) {
        String base = DtoMapper.toDisplayName(status.getPhase());
        if (status.getPhase() == RoundPhaseTypeDTO.LECTURE_PERIOD) {
            int block = Math.max(1, status.getLectureBlock());
            return base + " " + block;
        }
        return base;
    }


    // ---------- Currently not used ----------
    // Preview-API, die der Controller beim Hover/Klick aufruft
    public void onCardHovered(PlayerCardVM vm) { view.setDetailPreview(vm); }
    public void onCardHovered(BossCardVM vm) { view.setDetailPreview(vm); }
    public void onModuleTileHovered(ModuleProgressVM vm) { view.setDetailPreview(vm); }
    public void onHoverExit() { view.clearDetailPreview(); }
}
