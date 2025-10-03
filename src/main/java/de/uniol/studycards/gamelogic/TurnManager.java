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

    public TurnManager(GameService gameService) {
        this.gameService = gameService;
        this.params = gameService.getGameParameters();
    }

    public void startRound(GameContext ctx, long seed) {
        if (ctx.getRoundPhase() == null) {
            throw new IllegalStateException("RoundPhaseType must be set on GameContext before startRound().");
        }
        turnCounter = 0;

        // Decks direkt per Round bauen
        this.playerDeck = gameService.buildPlayerCardDeckForRound(ctx, seed);
        this.bossDeck = gameService.buildBossCardDeckForRound(ctx, seed + 1L);

        int rounds = 1;
        int maxTurns = rounds * params.getPhaseTurnsPerRound();
        System.out.println("[TurnManager] RoundPhase = " + ctx.getRoundPhase()
                + " | rounds = " + rounds
                + " | turnsPerRound = " + params.getPhaseTurnsPerRound()
                + " | maxTurns = " + maxTurns);
    }

    public void beginTurn(GameContext ctx) {
        turnCounter++;
        ctx.notifyStartOfTurn(turnCounter);
        ctx.applyTurnStartStressMods();
        refillEnergy(ctx);

        List<PlayerCard> hand = new ArrayList<>(carryOverKept);
        carryOverKept = List.of(); // consumed

        int need = Math.max(0, playerDeck.getHandSize() - hand.size());
        if (need > 0) {
            List<PlayerCard> drawn = playerDeck.drawCards(need);
            hand.addAll(drawn);
        }
        currentHand = hand;

        lastPlayerChoiceNotes = List.of();
        lastBossChoiceNotes = List.of();
    }

    public void playSelectedInOrder(GameContext ctx, List<Integer> indexOrder) {
        if (indexOrder == null) indexOrder = List.of();
        validateSelectionOrThrow(indexOrder, currentHand.size());

        int energyAvail = ctx.getPlayer().get(ResourceType.ENERGY).getCurrent();
        int totalCost = sumEnergyCost(currentHand, indexOrder);
        if (totalCost > energyAvail) {
            throw new IllegalStateException("Auswahl zu teuer: benötigte Energie = " + totalCost + " > verfügbar = " + energyAvail);
        }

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

    public boolean tryPlaySelectedInOrder(GameContext ctx, List<Integer> indexOrder) {
        if (!canAffordSelection(ctx, indexOrder)) {
            return false;
        }
        applySelectedInOrder(ctx, indexOrder);
        return true;
    }

    public TurnResult endTurnWithKeep(GameContext ctx, List<Integer> keepIndicesFromUnplayed) {
        if (keepIndicesFromUnplayed == null) keepIndicesFromUnplayed = List.of();
        validateSelectionOrThrow(keepIndicesFromUnplayed, lastUnplayed.size());

        // End-of-turn: Akkumulator --> Verteilung
        onPlayerActionEnd(ctx);

        // Frühabbruch hier schon prüfen (zusätzlich erfolgt es in onTurnEnd(..))
        if (isEarlyDone(ctx)) {
            carryOverKept = List.of();
            lastPlayed = List.of();
            lastUnplayed = List.of();
            currentHand = List.of();
            return new TurnResult(true);
        }

        // Keep-Logik & Reshuffle (nur wenn kein Frühabbruch)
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

        bossPhase(ctx);
        onBossActionEnd(ctx);

        boolean phaseEnded = onTurnEnd(ctx);
        return new TurnResult(phaseEnded);
    }

    public void endPhase(GameContext ctx) {
        currentHand   = List.of();
        lastPlayed    = List.of();
        lastUnplayed  = List.of();
        carryOverKept = List.of();
    }

    // ---------- Getter und Setter ----------
    public List<BossCard> getLastBossPlayed() { return lastBossPlayed; }

    public Map<String,Integer> getLastPlayerLearnBreakdown() { return lastPlayerLearnBreakdown; }
    public Map<String,Integer> getLastBossLearnBreakdown() { return lastBossLearnBreakdown; }

    public List<String> getLastPlayerChoiceNotes() { return lastPlayerChoiceNotes; }
    public List<String> getLastBossChoiceNotes()   { return lastBossChoiceNotes; }


    // ---------- Getter für View/Presenter ----------
    public int getTurnCounter() { return turnCounter; }
    public List<PlayerCard> getCurrentHand() { return currentHand; }
    public List<PlayerCard> getLastPlayed() { return lastPlayed; }
    public List<PlayerCard> getLastUnplayed() { return lastUnplayed; }
    public List<PlayerCard> getCarryOverKept() { return carryOverKept; }


    // ---------- Private Helpers ----------
    private void onPlayerActionEnd(GameContext ctx) {
        int pool = ctx.drainPendingLearnProgressFromPlayer();
        if (pool == 0) {
            lastPlayerLearnBreakdown = Map.of();
            return;
        }

        boolean lectureLike = (ctx.getRoundPhase() == RoundPhaseType.LECTURE_PERIOD
                || ctx.getRoundPhase() == RoundPhaseType.LECTURE_FREE_PERIOD);

        Map<String,Integer> bd = lectureLike
                ? distributeLecturePool(ctx, pool)
                : distributeExamPool(ctx, pool);

        lastPlayerLearnBreakdown = bd;
        lastPlayerChoiceNotes = ctx.drainPlayerChoiceNotes();

        if (lectureLike) {
            String pid = gameService.getCurrentPlayerId();
            Player p = gameService.getCurrentPlayer();
            for (var e : bd.entrySet()) {
                String mid = e.getKey();
                int need = gameService.moduleGetMinibossRequiredLearning(pid, mid, p);
                int have = ctx.getLectureProgressSnapshot().getOrDefault(mid, 0);
                if (have >= need && need > 0) {
                    ctx.markLectureMinibossCleared(mid);
                }
            }
        }
    }

    private Map<String,Integer> distributeLecturePool(GameContext ctx, int pool) {
        List<String> semesterMods = ctx.getSemesterModuleIds();
        String focus = ctx.getActiveModuleId();
        List<String> targets = (semesterMods != null && !semesterMods.isEmpty())
                ? semesterMods
                : (focus != null ? List.of(focus) : List.of());

        if (targets.isEmpty()) {
            System.out.println("[Info] LECTURE LEARN_PROGRESS ignored (no targets/focus). " + pool);
            return Map.of();
        }

        if (pool > 0) {
            Map<String,Integer> bd = gameService.distributeLectureBufferCappedWithBreakdown(
                    ctx, pool, targets, ctx.getRng());
            return bd;
        } else if (pool < 0) {
            Map<String,Integer> bd = ctx.subtractLecturePoolRandomWithBreakdown(
                    Math.abs(pool), targets, (ctx.getRng() != null ? ctx.getRng() : new Random()));
            return bd;
        } else {
            return Map.of();
        }
    }

    private Map<String,Integer> distributeExamPool(GameContext ctx, int pool) {
        String pid = gameService.getCurrentPlayerId();
        ModuleService ms = gameService.getModuleService();
        List<String> targets = gameService.listRegisteredModuleIds(pid);
        String focus = ctx.getActiveModuleId();

        if ((targets == null || targets.isEmpty()) && focus == null) {
            System.out.println("[Info] EXAM LEARN_PROGRESS ignored (no targets/focus). " + pool);
            return Map.of();
        }
        if (pool > 0) {
            if (targets != null && !targets.isEmpty()) {
                Map<String,Integer> bd = ms.distributeLearningPoolRandomWithBreakdown(pid, ctx.getPlayer(), pool, targets, ctx.getRng());
                int applied = bd.values().stream().mapToInt(Integer::intValue).sum();
                return bd;
            } else {
                int[] prBefore = ms.getProgressAndRequired(pid, focus, ctx.getPlayer());
                ms.applyLearning(pid, focus, ctx.getPlayer(), OperatorType.ADDITION, pool);
                int[] prAfter = ms.getProgressAndRequired(pid, focus, ctx.getPlayer());
                int applied = Math.max(0, prAfter[0] - prBefore[0]);
                Map<String,Integer> bd = new LinkedHashMap<>();
                if (applied > 0) bd.put(focus, applied);
                return bd;
            }
        } else {
            return distributeExamPoolNegative(ctx, pool, targets, focus);
        }
    }

    private Map<String,Integer> distributeExamPoolNegative(GameContext ctx, int pool, List<String> targets, String focus) {
        String pid = gameService.getCurrentPlayerId();
        ModuleService ms = gameService.getModuleService();
        int debt = Math.abs(pool);
        Random r = (ctx.getRng() != null ? ctx.getRng() : new Random());

        if (targets != null && !targets.isEmpty()) {
            List<String> candidates = new ArrayList<>(targets);
            Map<String,Integer> bd = new LinkedHashMap<>();
            while (debt > 0 && !candidates.isEmpty()) {
                String mid = candidates.get(r.nextInt(candidates.size()));
                int before = ms.getProgressAndRequired(pid, mid, ctx.getPlayer())[0];
                if (before <= 0) { candidates.remove(mid); continue; }
                int chunk = Math.min(4, Math.min(debt, before));
                ms.applyLearning(pid, mid, ctx.getPlayer(), OperatorType.SUBTRACTION, chunk);
                int after = ms.getProgressAndRequired(pid, mid, ctx.getPlayer())[0];
                int effective = Math.max(0, before - after);
                if (effective == 0) { candidates.remove(mid); continue; }
                bd.merge(mid, -effective, Integer::sum);
                debt -= effective;
            }
            return bd;
//            System.out.println("[Debug] EXAM LEARN_PROGRESS: applied subtraction " + Math.abs(pool) + " | breakdown = " + bd);
        } else {
            int before = ms.getProgressAndRequired(pid, focus, ctx.getPlayer())[0];
            int chunk = Math.min(before, Math.abs(pool));
            if (chunk > 0) ms.applyLearning(pid, focus, ctx.getPlayer(), OperatorType.SUBTRACTION, chunk);
            Map<String,Integer> bd = new LinkedHashMap<>();
            if (chunk > 0) bd.put(focus, -chunk);
            return bd;
//            System.out.println("[Debug] EXAM LEARN_PROGRESS (focus subtraction): " + pool + " -> " + focus + " | breakdown = " + bd);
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
        // TODO Trigger-Hooks
        int pool = ctx.drainPendingLearnProgressFromBoss();
        if (pool == 0) {
            lastBossLearnBreakdown = Map.of();
            return;
        }

        boolean lectureLike = (ctx.getRoundPhase() == RoundPhaseType.LECTURE_PERIOD
                || ctx.getRoundPhase() == RoundPhaseType.LECTURE_FREE_PERIOD);

        Map<String,Integer> bd = lectureLike
                ? distributeLecturePool(ctx, pool)
                : distributeExamPool(ctx, pool);

        lastBossLearnBreakdown = bd;
        lastBossChoiceNotes = ctx.drainBossChoiceNotes();
    }

    private void onTurnStart(GameContext ctx) {
        turnCounter++;
        ctx.notifyStartOfTurn(turnCounter);
        refillEnergy(ctx);
    }

    private boolean isEarlyDone(GameContext ctx) {
        return switch (ctx.getRoundPhase()) {
            case EXAMINATION_PERIOD, REPEAT_EXAMINATION ->
                    gameService.areAllRegisteredModulesComplete(gameService.getCurrentPlayerId(), ctx.getPlayer());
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
        if (indexOrder == null) indexOrder = List.of();
        validateSelectionOrThrow(indexOrder, currentHand.size());
        int energyAvail = ctx.getPlayer().get(ResourceType.ENERGY).getCurrent();
        int totalCost = sumEnergyCost(currentHand, indexOrder);
        return totalCost <= energyAvail;
    }

    private void applySelectedInOrder(GameContext ctx, List<Integer> indexOrder) {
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
        ctx.maybeExpireTempEnergyAtEndOfTurn();
        ctx.tickAndExpireStressModsAtEndOfTurn();
        return new TurnResult(phaseEnded);
    }


    // ---------- For ConsolePlaythrough ----------


}