package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gamelogic.service.ModuleService;

import java.util.*;

/**
 * Steuert die Züge innerhalb einer Phase.
 * Reine Logik + Getter für Hand-/Played-/Unplayed-Karten; keine UI-Abhängigkeiten.
 *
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

    private List<PlayerCard> currentHand   = List.of();
    private List<PlayerCard> lastPlayed    = List.of();
    private List<PlayerCard> lastUnplayed  = List.of();
    private List<PlayerCard> carryOverKept = List.of();

    public TurnManager(GameService gameService) {
        this.gameService = gameService;
        this.params = gameService.getGameParameters();
    }

    // Startet eine Phase, setzt Zähler zurück und baut das Spieler- & Boss-Deck für diese Phase
    public void startRound(GameContext ctx, RoundPhaseType round, long seed) {
        ctx.setRoundPhase(round);
        turnCounter = 0;

        // Decks direkt per Round bauen
        this.playerDeck = gameService.buildPlayerCardDeckForRound(round, seed);
        this.bossDeck   = gameService.buildBossCardDeckForRound(round, seed + 1L);

        int rounds = 1;
        int maxTurns = rounds * params.getPhaseTurnsPerRound();
        System.out.println("[TurnManager] RoundPhase = " + round
                + " | rounds = " + rounds
                + " | turnsPerRound = " + params.getPhaseTurnsPerRound()
                + " | maxTurns = " + maxTurns);
    }

    /** Startet Spielerzug: Energie-Refill, Hand auffüllen (inkl. 'kept'). */
    public void beginTurn(GameContext ctx) {
        turnCounter++;

        int refill = params.getPlayerEnergyPerTurn();
        if (refill > 0) {
            ResourcePlayer e = ctx.getPlayer().get(ResourceType.ENERGY);
            e.setCurrent(Math.min(e.getMax(), e.getCurrent() + refill));
        }

        List<PlayerCard> hand = new ArrayList<>(carryOverKept);
        carryOverKept = List.of(); // consumed

        int need = Math.max(0, playerDeck.getHandSize() - hand.size());
        if (need > 0) {
            List<PlayerCard> drawn = playerDeck.drawCards(need);
            hand.addAll(drawn);
        }
        currentHand = hand;
    }

    /** Spielt die gewählten Karten in Reihenfolge; berechnet Energie-Kosten und wendet Effekte an. */
    public void playSelectedInOrder(GameContext ctx, List<Integer> indexOrder) {
        if (indexOrder == null) indexOrder = List.of();
        validateSelectionOrThrow(indexOrder, currentHand.size());

        int energyAvail = ctx.getPlayer().get(ResourceType.ENERGY).getCurrent();
        int totalCost = sumEnergyCost(currentHand, indexOrder);
        if (totalCost > energyAvail) {
            throw new IllegalStateException("Auswahl zu teuer: benötigte Energie=" + totalCost + " > verfügbar=" + energyAvail);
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

    /**
     * Beendet den Zug und übernimmt "keep"-Karten aus den ungespielten Karten.
     * Alle anderen (gespielt + ungespielt ohne Keep) gehen zurück ins Deck und werden gemischt.
     */
    public TurnResult endTurnWithKeep(GameContext ctx, List<Integer> keepIndicesFromUnplayed) {
        if (keepIndicesFromUnplayed == null) keepIndicesFromUnplayed = List.of();
        validateSelectionOrThrow(keepIndicesFromUnplayed, lastUnplayed.size());

        // End-of-turn: Akkumulator → Verteilung
        onPlayerActionEnd(ctx);

        // Frühabbruch hier schon prüfen (zusätzlich erfolgt es in onTurnEnd(..))
        boolean earlyDone = isEarlyDone(ctx);
        if (earlyDone) {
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

        boolean phaseEnded = onTurnEnd(ctx);
        return new TurnResult(phaseEnded);
    }

    /** Kompletten Zug ausführen (Spieleraktionen müssen vorher via playSelectedInOrder erfolgt sein). */
    public TurnResult runSingleTurn(GameContext ctx) {
        onTurnStart(ctx);
        onPlayerActionEnd(ctx);
        bossPhase(ctx);
        onBossActionEnd(ctx);
        boolean phaseEnded = onTurnEnd(ctx);
        return new TurnResult(phaseEnded);
    }

    private void onTurnStart(GameContext ctx) {
        turnCounter++;
        int refill = params.getPlayerEnergyPerTurn();
        if (refill > 0) {
            ResourcePlayer energy = ctx.getPlayer().get(ResourceType.ENERGY);
            int newVal = Math.min(energy.getMax(), energy.getCurrent() + refill);
            energy.setCurrent(newVal);
        }
    }

    /**
     * Verarbeitet den während des Spielerzugs akkumulierten LEARN_PROGRESS:
     * - In VL-Phasen: capped am Miniboss-Threshold je Modul, Überlauf wird weiterverteilt (keine Verluste).
     * - In Prüfungsphasen: direkte Verteilung via ModuleService (applyCappedAddition/distributeLearningPoolRandom).
     */
    private void onPlayerActionEnd(GameContext ctx) {
        int pool = ctx.drainPendingLearnProgress();
        if (pool == 0) return;

        String pid = gameService.getCurrentPlayerId();
        ModuleService ms = gameService.getModuleService();
        if (ms == null) return;

        boolean lectureLike = (ctx.getRoundPhase() == RoundPhaseType.LECTURE_PERIOD
                || ctx.getRoundPhase() == RoundPhaseType.LECTURE_FREE_PERIOD);
        String tag = lectureLike ? "LECTURE" : "EXAM";

        if (lectureLike) {
            // -------- Vorlesungszeit: in VL-Puffer (GameContext) verteilen, capped am Miniboss-Threshold --------
            List<String> semesterMods = ctx.getSemesterModuleIds();
            String focus = ctx.getActiveModuleId();

            if ((semesterMods == null || semesterMods.isEmpty()) && focus == null) {
                System.out.println("[Info] " + tag + " LEARN_PROGRESS ignored (no targets/focus). " + pool);
                return;
            }
            if (pool < 0) {
                // Later for Subtraction Cards
                System.out.println("[Debug] " + tag + " LEARN_PROGRESS: negative pool in lecture mode is ignored: " + pool);
                return;
            }

            Map<String,Integer> bd;
            if (semesterMods != null && !semesterMods.isEmpty()) {
                bd = gameService.distributeLectureBufferCappedWithBreakdown(ctx, pool, semesterMods, ctx.getRng());
                int applied = bd.values().stream().mapToInt(Integer::intValue).sum();
                System.out.println("[Debug] " + tag + " LEARN_PROGRESS: +" + pool
                        + " (buffered, capped) -> applied=" + applied
                        + " across " + semesterMods.size() + " modules"
                        + " | breakdown=" + bd);
            } else {
                // Fokus-Fallback (ein Modul)
                bd = gameService.distributeLectureBufferCappedWithBreakdown(ctx, pool, Collections.singletonList(focus), ctx.getRng());
                int applied = bd.values().stream().mapToInt(Integer::intValue).sum();
                System.out.println("[Debug] " + tag + " LEARN_PROGRESS (focus, capped): +" + pool
                        + " -> " + focus + " | applied=" + applied
                        + " | breakdown=" + bd);
            }
            return;
        }

        // -------- Prüfungsphase: direkt ins ModuleService verteilen --------
        List<String> targets = gameService.listRegisteredModuleIds(pid);
        String focus = ctx.getActiveModuleId();

        if ((targets == null || targets.isEmpty()) && focus == null) {
            System.out.println("[Info] " + tag + " LEARN_PROGRESS ignored (no targets/focus). " + pool);
            return;
        }

        if (pool > 0) {
            if (targets != null && !targets.isEmpty()) {
                Map<String,Integer> bd = ms.distributeLearningPoolRandomWithBreakdown(
                        pid, ctx.getPlayer(), pool, targets, ctx.getRng());
                int applied = bd.values().stream().mapToInt(Integer::intValue).sum();
                System.out.println("[Debug] " + tag + " LEARN_PROGRESS: +" + pool
                        + " -> applied=" + applied + " across " + targets.size() + " modules"
                        + " | breakdown=" + bd);
            } else {
                int[] prBefore = ms.getProgressAndRequired(pid, focus, ctx.getPlayer());
                ms.applyLearning(pid, focus, ctx.getPlayer(), OperatorType.ADDITION, pool);
                int[] prAfter = ms.getProgressAndRequired(pid, focus, ctx.getPlayer());
                int applied = Math.max(0, prAfter[0] - prBefore[0]);
                Map<String,Integer> bd = new LinkedHashMap<>();
                if (applied > 0) bd.put(focus, applied);

                System.out.println("[Debug] " + tag + " LEARN_PROGRESS (focus): +" + pool
                        + " -> " + focus + " | applied=" + applied
                        + " | breakdown=" + bd);
            }
        } else { // pool < 0 -> sichere Subtraktion (bestehende Logik beibehalten)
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

                System.out.println("[Debug] " + tag + " LEARN_PROGRESS: applied subtraction " + (Math.abs(pool))
                        + " across " + (targets != null ? targets.size() : 0) + " modules"
                        + " | breakdown=" + bd);
            } else {
                int before = ms.getProgressAndRequired(pid, focus, ctx.getPlayer())[0];
                int chunk = Math.min(before, Math.abs(pool));
                if (chunk > 0) {
                    ms.applyLearning(pid, focus, ctx.getPlayer(), OperatorType.SUBTRACTION, chunk);
                }
                Map<String,Integer> bd = new LinkedHashMap<>();
                if (chunk > 0) bd.put(focus, -chunk);

                System.out.println("[Debug] " + tag + " LEARN_PROGRESS (focus subtraction): " + pool
                        + " -> " + focus + " | applied=" + (-chunk)
                        + " | breakdown=" + bd);
            }
        }
    }

    private void bossPhase(GameContext ctx) {
        if (bossDeck == null) return;

        int n = Math.max(1, params.getBossMaxActiveCards());
        List<BossCard> drawn = bossDeck.drawCards(n);
        if (drawn.isEmpty()) return;

        String pid = gameService.getCurrentPlayerId();
        for (BossCard card : drawn) {
            gameService.playBossCard(card, ctx, pid);
        }
        bossDeck.reshuffle(drawn);
    }

    private void onBossActionEnd(GameContext ctx) {
        // TODO Trigger-Hooks
    }

    private boolean onTurnEnd(GameContext ctx) {
        int maxTurns = params.getPhaseTurnsPerRound();
        boolean reachedLimit = (turnCounter >= maxTurns);
        boolean stressBreak = ctx.getPlayer().isStressMaxed();
        boolean earlyDone   = isEarlyDone(ctx);

        return reachedLimit || stressBreak || earlyDone;
    }

    /** Konsolidierte Logik: ist die Phase vorzeitig „erledigt“? */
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

    public void endPhase(GameContext ctx) {
        currentHand   = List.of();
        lastPlayed    = List.of();
        lastUnplayed  = List.of();
        carryOverKept = List.of();
    }

    // ---------- Getter für View/Presenter ----------
    public int getTurnCounter() { return turnCounter; }
    public List<PlayerCard> getCurrentHand() { return currentHand; }
    public List<PlayerCard> getLastPlayed() { return lastPlayed; }
    public List<PlayerCard> getLastUnplayed() { return lastUnplayed; }
    public List<PlayerCard> getCarryOverKept() { return carryOverKept; }

    // ---------- Private Helpers ----------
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

    /**
     * VL-Verteilung mit Chunking (1..4), Capping am Miniboss-Threshold je Modul
     * und Weiterverteilung des Überlaufs. Keine Lernpunkte gehen verloren.
     */

    public int distributeLecturePoolRandomCapped(GameContext ctx, int pool, List<String> moduleIds, Random rng) {
        if (pool <= 0 || moduleIds == null || moduleIds.isEmpty()) return 0;

        String pid = gameService.getCurrentPlayerId();
        int appliedTotal = 0;

        List<String> candidates = new ArrayList<>(moduleIds);
        while (pool > 0 && !candidates.isEmpty()) {
            int idx = rng.nextInt(candidates.size());
            String mid = candidates.get(idx);

            int buffered = ctx.getLectureProgressSnapshot().getOrDefault(mid, 0);
            int required = gameService.moduleGetMinibossRequiredLearning(pid, mid, ctx.getPlayer());
            int remaining = Math.max(0, required - buffered);
            if (remaining <= 0) { candidates.remove(idx); continue; }

            int chunk = 1 + rng.nextInt(Math.min(4, Math.max(1, pool)));
            int applied = Math.min(chunk, remaining);

            if (applied > 0) {
                ctx.addLectureProgress(mid, applied);
                appliedTotal += applied;
                pool -= applied;
            }
            if (applied >= remaining) {
                candidates.remove(idx);
            }
        }
        return appliedTotal;
    }

    // ---------- Interne Preview-Struktur ----------
    private static final class Preview { int deltaEnergy, deltaStress, deltaLearn; }
    @SuppressWarnings("unused")
    private static Preview previewCardImmediate(PlayerCard card) {
        Preview p = new Preview();
        Effect[] effects = card.getCardEffect();
        if (effects == null) return p;
        for (Effect eff : effects) {
            switch (eff.getAffectedResourceType()) {
                case ENERGY -> p.deltaEnergy += (eff.getOperatorType() == OperatorType.SUBTRACTION ? -1 : 1) * eff.getEffectValue();
                case STRESS -> p.deltaStress += (eff.getOperatorType() == OperatorType.SUBTRACTION ? -1 : 1) * eff.getEffectValue();
                case LEARN_PROGRESS -> p.deltaLearn += (eff.getOperatorType() == OperatorType.SUBTRACTION ? -1 : 1) * eff.getEffectValue();
                default -> {}
            }
        }
        return p;
    }
}