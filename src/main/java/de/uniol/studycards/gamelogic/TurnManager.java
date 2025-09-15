package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gui.dto.HandViewModel;
import de.uniol.studycards.gui.dto.UiCard;
import de.uniol.studycards.gamelogic.service.GameService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TurnManager {

    private final GameService gameService;
    private final GameParameters params;

    private Deck<PlayerCard> playerDeck;
    private Deck<BossCard> bossDeck;
    private int turnCounter;

    private List<PlayerCard> currentHand = List.of();
    private List<PlayerCard> lastPlayed   = List.of();
    private List<PlayerCard> lastUnplayed = List.of();
    private List<PlayerCard> carryOverKept = List.of();

    public TurnManager(GameService gameService) {
        this.gameService = gameService;
        this.params = gameService.getGameParameters();
    }

    // Startet eine Phase, setzt Zähler zurück und baut das Spieler-Deck für diese Phase
    public void startPhase(GameContext ctx, CardPhaseType phase, long seed) {
        ctx.setCurrentPhase(phase);
        turnCounter = 0;
        // processTriggers(TriggerTiming.ON_PHASE_START, ctx) --> später
        this.playerDeck = gameService.buildPlayerCardDeckForPhase(phase, seed);
        this.bossDeck   = gameService.buildBossCardDeckForPhase(phase, seed + 1L);

        //Für die Konsolenausgabe
        int rounds = switch (phase) {
            case LECTURE -> params.getPhaseLectureRounds();
            case EXAM    -> params.getPhaseExamRounds();
            case BAM     -> params.getPhaseRetakeExamRounds();
            case BOTH    -> (params.getPhaseLectureRounds() + params.getPhaseExamRounds());
        };
        int maxTurns = rounds * params.getPhaseTurnsPerRound();
        System.out.println("[TurnManager] Phase = " + phase
                + " | rounds = " + rounds
                + " | turnsPerRound = " + params.getPhaseTurnsPerRound()
                + " | maxTurns = " + maxTurns);
    }

    public HandViewModel beginTurn(GameContext ctx) {
        turnCounter++;
        // Energie pro Zug
        int refill = params.getPlayerEnergyPerTurn();
        if (refill > 0) {
            ResourcePlayer e = ctx.getPlayer().get(ResourceType.ENERGY);
            e.setCurrent(Math.min(e.getMax(), e.getCurrent() + refill));
        }

        // Hand konstruieren: zuerst kept übernehmen, dann nachziehen bis Handgröße
        List<PlayerCard> hand = new ArrayList<>(carryOverKept);
        carryOverKept = List.of(); // consumed

        int need = Math.max(0, playerDeck.getHandSize() - hand.size());
        if (need > 0) {
            List<PlayerCard> drawn = playerDeck.drawCards(need);
            hand.addAll(drawn);
        }
        currentHand = hand;

        return buildHandVM(ctx, currentHand);
    }

    public void playSelectedInOrder(GameContext ctx, List<Integer> indexOrder) {
        if (indexOrder == null) indexOrder = List.of();
        validateSelectionOrThrow(indexOrder, currentHand.size());

        // Energiekosten prüfen
        int energyAvail = ctx.getPlayer().get(ResourceType.ENERGY).getCurrent();
        int totalCost = sumEnergyCost(currentHand, indexOrder);
        if (totalCost > energyAvail) {
            throw new IllegalStateException("Auswahl zu teuer: benötigte Energie=" + totalCost + " > verfügbar=" + energyAvail);
        }

        // Ausführen
        List<PlayerCard> played = new ArrayList<>(indexOrder.size());
        for (int idx : indexOrder) {
            PlayerCard card = currentHand.get(idx);
            int cost = Math.max(0, card.getEnergyConsumption());
            if (cost > 0) {
                ctx.getPlayer().applyToCurrentResource(ResourceType.ENERGY, OperatorType.SUBTRACTION, cost);
            }
            gameService.playPlayerCard(card, ctx);
            played.add(card);
        }
        lastPlayed = played;

        // Unplayed ermitteln
        Set<Integer> chosen = new HashSet<>(indexOrder);
        List<PlayerCard> unplayed = new ArrayList<>();
        for (int i = 0; i < currentHand.size(); i++) {
            if (!chosen.contains(i)) unplayed.add(currentHand.get(i));
        }
        lastUnplayed = unplayed;
    }

    public TurnResult endTurnWithKeep(GameContext ctx, List<Integer> keepIndicesFromUnplayed) {
        if (keepIndicesFromUnplayed == null) keepIndicesFromUnplayed = List.of();
        validateSelectionOrThrow(keepIndicesFromUnplayed, lastUnplayed.size());

        // kept sammeln
        List<PlayerCard> kept = new ArrayList<>(keepIndicesFromUnplayed.size());
        for (int idx : keepIndicesFromUnplayed) kept.add(lastUnplayed.get(idx));
        carryOverKept = kept;

        // zurück ins Deck: gespielt + (unplayed \ kept)
        List<PlayerCard> toReturn = new ArrayList<>(lastPlayed);
        for (int i = 0; i < lastUnplayed.size(); i++) {
            if (!keepIndicesFromUnplayed.contains(i)) {
                toReturn.add(lastUnplayed.get(i));
            }
        }
        if (!toReturn.isEmpty()) {
            playerDeck.reshuffle(toReturn);
        }

        // Runde beenden
        lastPlayed = List.of();
        lastUnplayed = List.of();
        currentHand = List.of();

        boolean phaseEnded = onTurnEnd(ctx);
        return new TurnResult(phaseEnded);
    }

    // Führt genau einen vollständigen Zug aus: Spieler → Boss → Cleanup
    public TurnResult runSingleTurn(GameContext ctx) {
        onTurnStart(ctx);

        playerPhase(ctx);      // Karten ziehen, auswählen, spielen
        onPlayerActionEnd(ctx);

        bossPhase(ctx);        // TODO BossCards (Datenbank holen, Logik, Effekte) implementieren
        onBossActionEnd(ctx);

        boolean phaseEnded = onTurnEnd(ctx);
        return new TurnResult(phaseEnded);
    }

    private void onTurnStart(GameContext ctx) {
        turnCounter++;
        //processTriggers(TriggerTiming.ON_TURN_START, ctx) --> später

        // Energie pro Zug auffüllen (clamped auf Max)
        int refill = params.getPlayerEnergyPerTurn();
        if (refill > 0) {
            ResourcePlayer energy = ctx.getPlayer().get(ResourceType.ENERGY);
            int newVal = Math.min(energy.getMax(), energy.getCurrent() + refill);
            energy.setCurrent(newVal);
        }

        //Stress-Tick: params.getPlayerStressIncreaseRate() --> später
    }

    private void playerPhase(GameContext ctx) {
        if (playerDeck == null) return;

        // Handkarten ziehen
        List<PlayerCard> hand = playerDeck.drawHand();
        if (hand.isEmpty()) return;

        // TODO Auswahl + Energiekostenprüfung + Vorschau
        // Spielt fürs erste alle Handkarten nach Reihenfolge
        for (PlayerCard c : hand) {
            gameService.playPlayerCard(c, ctx);
        }

        // TODO Discard/Keep & echte Auswahl/UI.  --> später
    }

    private void onPlayerActionEnd(GameContext ctx) {
        // TODO processTriggers(TriggerTiming.ON_PLAYER_ACTION_END, ctx) --> später
    }

    private void bossPhase(GameContext ctx) {
        if (bossDeck == null) return;

        int n = Math.max(1, params.getBossMaxActiveCards());
        List<BossCard> drawn = bossDeck.drawCards(n);   // niemals null
        if (drawn.isEmpty()) return;

        String pid = gameService.getCurrentPlayerId();
        for (BossCard card : drawn) {
            gameService.playBossCard(card, ctx, pid);
        }
        bossDeck.reshuffle(drawn); // Reset Deck
    }

    private void playBossCard(BossCard card, GameContext ctx) {
        if (card.getCardEffect() != null) {
            for (Effect eff : card.getCardEffect()) {
                eff.applyEffect(ctx.getPlayer()); // Stress/Energie wirken sofort
                // LEARN_PROGRESS --> ModuleService, analog wie bei PlayerCards
            }
        }
    }

    private void onBossActionEnd(GameContext ctx) {
        // TODO processTriggers(TriggerTiming.ON_BOSS_ACTION_END, ctx) --> später
    }

    private boolean onTurnEnd(GameContext ctx) {
        // TODO processTriggers(TriggerTiming.ON_TURN_END, ctx) --> später

        // Maximale Anzahl der Züge in den Phasen aus GameParameters holen
        int maxTurns = switch (ctx.getCurrentPhase()) {
            case LECTURE -> params.getPhaseLectureRounds() * params.getPhaseTurnsPerRound();
            case EXAM    -> params.getPhaseExamRounds() * params.getPhaseTurnsPerRound();
            case BAM     -> params.getPhaseRetakeExamRounds() * params.getPhaseTurnsPerRound();
            case BOTH    -> (params.getPhaseLectureRounds() + params.getPhaseExamRounds())
                    * params.getPhaseTurnsPerRound();
        };
        boolean reachedLimit = turnCounter >= maxTurns;

        boolean deckEmpty = (playerDeck == null) || playerDeck.deckIsEmpty();

        // TODO Alternative Abbruchbedingung: alle Module bestanden? --> später mit ModuleService
        boolean allModulesDone = false;

        return reachedLimit || deckEmpty || allModulesDone;
    }

    public void endPhase(GameContext ctx) {
        // TODO processTriggers(TriggerTiming.ON_PHASE_END, ctx) --> später
        currentHand = List.of();
        lastPlayed = List.of();
        lastUnplayed = List.of();
        carryOverKept = List.of();
    }

    // Getter & Setter
    public int getTurnCounter() { return turnCounter; }



    // Helpers
    private static void validateSelectionOrThrow(List<Integer> idxOrder, int handSize) {
        Set<Integer> used = new HashSet<>();
        for (int idx : idxOrder) {
            if (idx < 0 || idx >= handSize) throw new IllegalArgumentException("Ungültiger Kartenindex: " + idx);
            if (!used.add(idx)) throw new IllegalArgumentException("Duplizierter Index: " + idx);
        }
    }

    private static int sumEnergyCost(List<PlayerCard> hand, List<Integer> idxOrder) {
        int sum = 0;
        for (int idx : idxOrder) {
            int c = hand.get(idx).getEnergyConsumption();
            if (c > 0) sum += c;
        }
        return sum;
    }

    private HandViewModel buildHandVM(GameContext ctx, List<PlayerCard> hand) {
        List<UiCard> ui = new ArrayList<>(hand.size());
        for (PlayerCard c : hand) {
            TurnManager.Preview prev = previewCardImmediate(c);
            ui.add(new UiCard(
                    c.getCardId(),
                    c.getCardName(),
                    c.getEnergyConsumption(),
                    prev.deltaEnergy, prev.deltaStress, prev.deltaLearn
            ));
        }
        ResourcePlayer e = ctx.getPlayer().get(ResourceType.ENERGY);
        ResourcePlayer s = ctx.getPlayer().get(ResourceType.STRESS);
        return new HandViewModel(ui, e.getCurrent(), e.getMax(), s.getCurrent(), s.getMax());
    }

    private static final class Preview { int deltaEnergy, deltaStress, deltaLearn; }
    private static Preview previewCardImmediate(PlayerCard card) {
        Preview p = new Preview();
        Effect[] effects = card.getCardEffect();
        if (effects == null) return p;
        for (Effect eff : effects) {
            ResourceType rt = eff.getAffectedResourceType();
            OperatorType op = eff.getOperatorType();
            int val = eff.getEffectValue();
            int sign = (op == OperatorType.SUBTRACTION) ? -1 : 1;
            switch (rt) {
                case ENERGY -> p.deltaEnergy += sign * val;
                case STRESS -> p.deltaStress += sign * val;
                case LEARN_PROGRESS -> p.deltaLearn += sign * val;
                default -> {}
            }
        }
        return p;
    }

    // For GUI
    public List<UiCard> getLastUnplayedAsUiCards(GameContext ctx) {
        List<UiCard> ui = new ArrayList<>(lastUnplayed.size());
        for (PlayerCard c : lastUnplayed) {
            TurnManager.Preview prev = previewCardImmediate(c);
            ui.add(new UiCard(c.getCardId(), c.getCardName(), c.getEnergyConsumption(),
                    prev.deltaEnergy, prev.deltaStress, prev.deltaLearn));
        }
        return ui;
    }

    public List<UiCard> getCurrentHandAsUiCards(GameContext ctx) {
        List<UiCard> ui = new ArrayList<>(currentHand.size());
        for (PlayerCard c : currentHand) {
            TurnManager.Preview prev = previewCardImmediate(c);
            ui.add(new UiCard(
                    c.getCardId(),
                    c.getCardName(),
                    c.getEnergyConsumption(),
                    prev.deltaEnergy, prev.deltaStress, prev.deltaLearn
            ));
        }
        return ui;
    }
}
