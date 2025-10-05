package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gamelogic.service.ModuleService;

import java.util.*;

/**
 * Steuert die Züge innerhalb einer Phase.
 * Reine Logik + Getter für Hand-/Played-/Unplayed-Karten; keine UI-Abhängigkeiten.
 * <p>
 * Änderungen (2025-09-21):
 * - VL-Verteilung: "capped & overflow" (keine Lernpunkte gehen verloren; Überlauf wird weiterverteilt)
 * - Einheitlicher Frühabbruch in onTurnEnd(..) (Minibosse/Prüfungen erfüllt)
 */
public final class TurnManager {

    private final GameService gameService;
    private final GameParameters params;

    private Deck<PlayerCard> playerDeck;
    private Deck<BossCard> bossDeck;
    private int turnCounter;

    private List<PlayerCard> currentHand = List.of();
    private List<PlayerCard> lastPlayed = List.of();
    private List<PlayerCard> lastUnplayed = List.of();
    private List<PlayerCard> carryOverKept = List.of();

    private List<BossCard> lastBossPlayed = List.of();
    private Map<String,Integer> lastPlayerLearnBreakdown = Map.of();
    private Map<String,Integer> lastBossLearnBreakdown = Map.of();

    private List<String> lastPlayerChoiceNotes = List.of();
    private List<String> lastBossChoiceNotes = List.of();

    private boolean playerActionFinalizedThisTurn = false;

    public TurnManager(GameService gameService) {
        this.gameService = gameService;
        this.params = gameService.getGameParameters();
    }


    // ---------- Round Lifecycle ----------
    public void startRound(GameContext ctx, long seed) {
        if (ctx.getRoundPhase() == null) {
            throw new IllegalStateException("RoundPhaseType must be set on GameContext before startRound().");
        }

        turnCounter = 0;
        ctx.phaseReset();
        currentHand   = List.of();
        lastPlayed    = List.of();
        lastUnplayed  = List.of();
        carryOverKept = List.of();
        lastBossPlayed = List.of();
        lastPlayerLearnBreakdown = Map.of();
        lastBossLearnBreakdown   = Map.of();
        lastPlayerChoiceNotes = List.of();
        lastBossChoiceNotes   = List.of();
        playerActionFinalizedThisTurn = false;

        // Decks für die aktuelle Phase bauen
        this.playerDeck = gameService.buildPlayerCardDeckForRound(ctx, seed);
        this.bossDeck   = gameService.buildBossCardDeckForRound(ctx, seed + 1L);

        int rounds = 1;
        int maxTurns = rounds * params.getPhaseTurnsPerRound();
        System.out.println("[TurnManager] RoundPhase = " + ctx.getRoundPhase()
                + " | rounds = " + rounds
                + " | turnsPerRound = " + params.getPhaseTurnsPerRound()
                + " | maxTurns = " + maxTurns);
    }

    public void endPhase(GameContext ctx) {
        currentHand   = List.of();
        lastPlayed    = List.of();
        lastUnplayed  = List.of();
        carryOverKept = List.of();
        lastBossPlayed = List.of();
        lastPlayerLearnBreakdown = Map.of();
        lastBossLearnBreakdown   = Map.of();
        lastPlayerChoiceNotes = List.of();
        lastBossChoiceNotes   = List.of();
        playerActionFinalizedThisTurn = false;
    }


    // ---------- Turn ----------
    public void beginTurn(GameContext ctx) {
        turnCounter++;
        ctx.notifyStartOfTurn(turnCounter);
        ctx.applyTurnStartStressMods();
        refillEnergy(ctx);

        playerActionFinalizedThisTurn = false;

        List<PlayerCard> hand = new ArrayList<>(carryOverKept);
        carryOverKept = List.of(); // consumed

        int need = Math.max(0, playerDeck.getHandSize() - hand.size());
        if (need > 0) {
            List<PlayerCard> drawn = playerDeck.drawCards(need);
            hand.addAll(drawn);
        }
        currentHand = hand;

        lastPlayerChoiceNotes = List.of();
        lastBossChoiceNotes   = List.of();
    }

    public void playSelectedInOrder(GameContext ctx, List<Integer> indexOrder) {
        if (indexOrder == null) indexOrder = List.of();
        validateSelectionOrThrow(indexOrder, currentHand.size());

        int energyAvail = ctx.getPlayer().get(ResourceType.ENERGY).getCurrent();
        int totalCost = sumEnergyCost(currentHand, indexOrder);
        if (totalCost > energyAvail) {
            throw new IllegalStateException("Auswahl zu teuer: benötigte Energie = " + totalCost + " > verfügbar = " + energyAvail);
        }
        playSelectionInternal(ctx, indexOrder);
    }

    public boolean tryPlaySelectedInOrder(GameContext ctx, List<Integer> indexOrder) {
        if (indexOrder == null) indexOrder = List.of();
        if (!canAffordSelection(ctx, indexOrder)) return false;
        playSelectionInternal(ctx, indexOrder);
        return true;
    }

    public TurnResult endTurnWithKeep(GameContext ctx, List<Integer> keepIndicesFromUnplayed) {
        if (keepIndicesFromUnplayed == null) keepIndicesFromUnplayed = List.of();
        validateSelectionOrThrow(keepIndicesFromUnplayed, lastUnplayed.size());

        // End-of-player-action: Akkumulator --> Verteilung
        if (!playerActionFinalizedThisTurn) {
            onPlayerActionEnd(ctx);
            playerActionFinalizedThisTurn = true;
        }

        // Frühabbruch bereits hier prüfen (keine Keep-/Bossphase mehr)
        if (isEarlyDone(ctx)) {
            commitEarlyTurnEndWithoutKeep(ctx);
            return new TurnResult(true);
        }

        // Keep-Logik & Reshuffle
        List<PlayerCard> kept = new ArrayList<>(keepIndicesFromUnplayed.size());
        for (int idx : keepIndicesFromUnplayed) kept.add(lastUnplayed.get(idx));
        carryOverKept = kept;

        List<PlayerCard> toReturn = new ArrayList<>(lastPlayed);
        for (int i = 0; i < lastUnplayed.size(); i++) {
            if (!keepIndicesFromUnplayed.contains(i)) toReturn.add(lastUnplayed.get(i));
        }
        if (!toReturn.isEmpty()) {
            playerDeck.reshuffle(toReturn);
        }

        lastPlayed = List.of();
        lastUnplayed = List.of();
        currentHand = List.of();

        // Bossphase
        bossPhase(ctx);
        onBossActionEnd(ctx);

        boolean phaseEnded = onTurnEnd(ctx);
        playerActionFinalizedThisTurn = false;
        return new TurnResult(phaseEnded);
    }

    public boolean finalizePlayerActionAndCheckEarlyDone(GameContext ctx) {
        if (!playerActionFinalizedThisTurn) {
            onPlayerActionEnd(ctx);
            playerActionFinalizedThisTurn = true;
        }
        return isEarlyDone(ctx);
    }

    public void commitEarlyTurnEndWithoutKeep(GameContext ctx) {
        carryOverKept = List.of();
        lastPlayed = List.of();
        lastUnplayed = List.of();
        currentHand = List.of();
        playerActionFinalizedThisTurn = false;
    }

    // ---------- Getter (für View/Presenter via GameService/AppFacade) ----------
    public int getTurnCounter() { return turnCounter; }
    public List<PlayerCard> getCurrentHand() { return currentHand; }
    public List<PlayerCard> getLastUnplayed() { return lastUnplayed; }
    public List<PlayerCard> getCarryOverKept() { return carryOverKept; }
    public List<BossCard> getLastBossPlayed() { return lastBossPlayed; }

    public Map<String,Integer> getLastPlayerLearnBreakdown() { return lastPlayerLearnBreakdown; }
    public Map<String,Integer> getLastBossLearnBreakdown() { return lastBossLearnBreakdown; }

    public List<String> getLastPlayerChoiceNotes() { return lastPlayerChoiceNotes; }
    public List<String> getLastBossChoiceNotes()   { return lastBossChoiceNotes; }


    // ---------- Private Helper ----------
    private void onPlayerActionEnd(GameContext ctx) {
        int pool = ctx.drainPendingLearnProgressFromPlayer();
        if (pool == 0) {
            lastPlayerLearnBreakdown = Map.of();
            lastPlayerChoiceNotes = ctx.drainPlayerChoiceNotes();
            return;
        }

        Map<String,Integer> bd = distributeLearnPoolForCurrentPhase(ctx, pool);
        lastPlayerLearnBreakdown = bd;
        lastPlayerChoiceNotes = ctx.drainPlayerChoiceNotes();

        boolean lectureLike = (ctx.getRoundPhase() == RoundPhaseType.LECTURE_PERIOD
                || ctx.getRoundPhase() == RoundPhaseType.LECTURE_FREE_PERIOD);
        if (lectureLike) {
            String pid = gameService.getCurrentPlayerId();
            Player p = gameService.getCurrentPlayer();
            for (Map.Entry<String, Integer> e : bd.entrySet()) {
                String mid = e.getKey();
                int need = gameService.moduleGetMinibossRequiredLearning(pid, mid, p);
                int have = ctx.getLectureProgressSnapshot().getOrDefault(mid, 0);
                if (have >= need && need > 0) {
                    ctx.markLectureMinibossCleared(mid);
                }
            }
        }
    }

    private void bossPhase(GameContext ctx) {
        lastBossPlayed = List.of();
        if (bossDeck == null) return;

        int n = Math.max(1, params.getBossMaxActiveCards());
        List<BossCard> drawn = bossDeck.drawCards(n);
        if (drawn.isEmpty()) return;

        String pid = gameService.getCurrentPlayerId();
        for (BossCard card : drawn) {
            gameService.playBossCard(card, ctx, pid);
        }
        lastBossPlayed = drawn;
        bossDeck.reshuffle(drawn);
    }

    private void onBossActionEnd(GameContext ctx) {
        int pool = ctx.drainPendingLearnProgressFromBoss();
        if (pool == 0) {
            lastBossLearnBreakdown = Map.of();
            lastBossChoiceNotes = ctx.drainBossChoiceNotes();
            return;
        }

        Map<String,Integer> bd = distributeLearnPoolForCurrentPhase(ctx, pool);
        lastBossLearnBreakdown = bd;
        lastBossChoiceNotes = ctx.drainBossChoiceNotes();
    }

    private Map<String,Integer> distributeLearnPoolForCurrentPhase(GameContext ctx, int pool) {
        boolean lectureLike = (ctx.getRoundPhase() == RoundPhaseType.LECTURE_PERIOD
                || ctx.getRoundPhase() == RoundPhaseType.LECTURE_FREE_PERIOD);

        String pid = gameService.getCurrentPlayerId();
        Player player = gameService.getCurrentPlayer();
        List<String> targets;

        if (lectureLike) {
            List<String> semesterMods = ctx.getSemesterModuleIds();
            String focus = ctx.getActiveModuleId();
            targets = (semesterMods != null && !semesterMods.isEmpty())
                    ? semesterMods
                    : (focus != null ? List.of(focus) : List.of());
            if (targets.isEmpty()) return Map.of();
        } else {
            List<String> regs = gameService.listRegisteredModuleIds(pid);
            String focus = ctx.getActiveModuleId();
            targets = (regs != null && !regs.isEmpty())
                    ? regs
                    : (focus != null ? List.of(focus) : List.of());
            if (targets.isEmpty()) return Map.of();
        }

        return gameService.getModuleService()
                .distributeLearnPool(ctx, pid, player, pool, targets, ctx.getRng(), lectureLike);
    }

    private boolean isEarlyDone(GameContext ctx) {
        RoundPhaseType phase = ctx.getRoundPhase();
        if (phase == null) return false;

        return switch (phase) {
            case EXAMINATION_PERIOD, REPEAT_EXAMINATION ->
                    gameService.areAllRegisteredModulesComplete(
                            gameService.getCurrentPlayerId(), ctx.getPlayer());
            case LECTURE_PERIOD, LECTURE_FREE_PERIOD -> {
                List<String> sem = ctx.getSemesterModuleIds();
                if (sem == null || sem.isEmpty()) yield false;
                yield gameService.areAllSemesterModulesPrepared(
                        gameService.getCurrentPlayerId(), ctx.getPlayer(), sem, ctx);
            }
        };
    }

    private boolean onTurnEnd(GameContext ctx) {
        int maxTurns = params.getPhaseTurnsPerRound();
        boolean reachedLimit = (turnCounter >= maxTurns);
        boolean stressBreak = ctx.getPlayer().isStressMaxed();
        boolean earlyDone   = isEarlyDone(ctx);
        return reachedLimit || stressBreak || earlyDone;
    }

    private void refillEnergy(GameContext ctx) {
        int refill = params.getPlayerEnergyPerTurn();
        if (refill <= 0) return;
        ResourcePlayer e = ctx.getPlayer().get(ResourceType.ENERGY);
        e.setCurrent(Math.min(e.getMax(), e.getCurrent() + refill));
    }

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

    private boolean canAffordSelection(GameContext ctx, List<Integer> indexOrder) {
        validateSelectionOrThrow(indexOrder, currentHand.size());
        int energyAvail = ctx.getPlayer().get(ResourceType.ENERGY).getCurrent();
        int totalCost = sumEnergyCost(currentHand, indexOrder);
        return totalCost <= energyAvail;
    }

    private void playSelectionInternal(GameContext ctx, List<Integer> indexOrder) {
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

        // Unplayed bestimmen
        Set<Integer> chosen = new HashSet<>(indexOrder);
        List<PlayerCard> unplayed = new ArrayList<>();
        for (int i = 0; i < currentHand.size(); i++) {
            if (!chosen.contains(i)) unplayed.add(currentHand.get(i));
        }
        lastUnplayed = unplayed;
    }


    // ---------- For ConsoleTestMethods ----------
    public TurnResult runSingleTurn(GameContext ctx) {
        beginTurn(ctx);
        onPlayerActionEnd(ctx);
        bossPhase(ctx);
        onBossActionEnd(ctx);
        boolean phaseEnded = onTurnEnd(ctx);
        // Turn-Ende: temporäre Mods ticken/ablaufen lassen (nur hier intern, sonst macht es GameService)
        ctx.expireEnergyModsAtTurnEnd();
        ctx.tickAndExpireStressModsAtTurnEnd();
        return new TurnResult(phaseEnded);
    }
}