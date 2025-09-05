package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;

import java.util.List;

public final class TurnManager {

    private final GameService gameService;
    private final GameParameters params;

    private Deck playerDeck;
    private int turnCounter;

    public TurnManager(GameService gameService) {
        this.gameService = gameService;
        this.params = gameService.getGameParameters();
    }

    // Startet eine Phase, setzt Zähler zurück und baut das Spieler-Deck für diese Phase
    public void startPhase(GameContext ctx, CardPhaseType phase, long seed) {
        ctx.setCurrentPhase(phase);
        turnCounter = 0;
        // processTriggers(TriggerTiming.ON_PHASE_START, ctx) --> später
        this.playerDeck = gameService.buildDeckForPhase(phase, seed);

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
            var energy = ctx.getPlayer().get(ResourceType.ENERGY);
            int newVal = Math.min(energy.getMax(), energy.getCurrent() + refill);
            energy.setCurrent(newVal);
        }

        //Stress-Tick: params.getPlayerStressIncreaseRate() --> später
    }

    private void playerPhase(GameContext ctx) {
        if (playerDeck == null) return;

        // Handkarten ziehen
        List<PlayerCard> hand = playerDeck.drawHand();

        // TODO Auswahl + Energiekostenprüfung + Vorschau
        // Spielt fürs erste alle Handkarten nach Reihenfolge
        for (PlayerCard c : hand) {
            gameService.playCard(c, ctx);
        }

        // TODO Discard/Keep & echte Auswahl/UI.  --> später
    }

    private void onPlayerActionEnd(GameContext ctx) {
        // TODO processTriggers(TriggerTiming.ON_PLAYER_ACTION_END, ctx) --> später
    }

    private void bossPhase(GameContext ctx) {
        // TODO BossDeck ziehen + BossCard.play(ctx) --> später
    }

    private void onBossActionEnd(GameContext ctx) {
        // TODO processTriggers(TriggerTiming.ON_BOSS_ACTION_END, ctx) --> später
    }

    private boolean onTurnEnd(GameContext ctx) {
        // TODO processTriggers(TriggerTiming.ON_TURN_END, ctx) --> später

        // Maximale Anzahl der Züge in den Phasen aus GameParamters holen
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
    }

    public int getTurnCounter() { return turnCounter; }
}
