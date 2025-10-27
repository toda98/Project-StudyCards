package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.effect.EffectEventTrigger;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

import java.util.*;

/**
 * Execution context for a running session.
 * Holds the Player, RNG, current RoundPhase, active module, semester counter,
 * and an optional lecture-period buffer.
 */
public class GameContext {
    private final Player player;
    private final Random rng;

    private RoundPhaseType currentRoundPhase;

    private String activeModuleId;

    // Semester & Seeds
    private int semester = 1;
    private long semesterSeed = 0L;

    // Vorlesungszeit: separater Zwischenspeicher je Modul
    private int lectureBlockIndex = 0;
    private final Map<String,Integer> lectureProgress = new LinkedHashMap<>();
    private boolean lectureProgressMode = false;
    private List<String> semesterModuleIds = List.of();
    private boolean allSemesterModulesPreparedThisSemester = false;
    private final Set<String> lectureMinibossCleared = new LinkedHashSet<>();

    private int accumulatedLearnProgressPlayer = 0;
    private int accumulatedLearnProgressBoss   = 0;

    private final List<String> lastPlayerChoiceNotes = new ArrayList<>();
    private final List<String> lastBossChoiceNotes = new ArrayList<>();

    private int currentTurnNo = 0;
    private final List<EnergyMaxMod> energyMaxMods = new ArrayList<>();
    private final List<EnergyMaxMod> pendingNextPhaseEnergyMaxMods = new ArrayList<>();
    private final List<EnergyMaxMod> pendingNextSemesterEnergyMaxMods = new ArrayList<>();

    private int pendingNextPhaseStress = 0;
    private final List<StressTickMod> stressTickMods = new ArrayList<>();
    private final List<StressTickMod> pendingNextPhaseStressMods = new ArrayList<>();
    private final List<StressTickMod> pendingNextSemesterStressMods = new ArrayList<>();

    public GameContext(Player player, long seed) {
        this.player = player;
        this.rng = new Random(seed);
        this.semesterSeed = seed;
    }

    public EnumSet<CardPhaseType> getActiveCardPhasesForRound() {
        return switch (currentRoundPhase) {
            case LECTURE_PERIOD, LECTURE_FREE_PERIOD -> EnumSet.of(CardPhaseType.LECTURE, CardPhaseType.BOTH);
            case EXAMINATION_PERIOD, REPEAT_EXAMINATION -> EnumSet.of(CardPhaseType.EXAM, CardPhaseType.BOTH);
        };
    }


    // ---------- Vorlesungs-Puffer ----------
    public void setLectureBufferModeEnabled(boolean enabled) { this.lectureProgressMode = enabled; }

    public void addLectureBuffer(String moduleId, int delta) {
        if (!lectureProgressMode || moduleId == null || delta <= 0) return;
        lectureProgress.merge(moduleId, Math.max(0, delta), Integer::sum);
    }
    public int takeLectureBuffer(String moduleId, int amount) {
        if (!lectureProgressMode || moduleId == null || amount <= 0) return 0;
        int before = lectureProgress.getOrDefault(moduleId, 0);
        int effective = Math.min(amount, before);
        if (effective <= 0) return 0;
        lectureProgress.put(moduleId, before - effective);
        return effective;
    }
    public void resetLectureBuffer() { lectureProgress.clear(); }

    public Map<String,Integer> getLectureBufferSnapshot() { return Map.copyOf(lectureProgress); }

    public boolean isLectureMinibossCleared(String moduleId) {
        return moduleId != null && lectureMinibossCleared.contains(moduleId);
    }
    public void markLectureMinibossCleared(String moduleId) {
        if (moduleId != null) lectureMinibossCleared.add(moduleId);
    }
    public Set<String> getLectureMinibossCleared() {
        return Collections.unmodifiableSet(lectureMinibossCleared);
    }
    public void clearLectureMinibossCleared() {
        lectureMinibossCleared.clear();
    }


    // ---------- Energie - temporäre Max-Wert-Mods ----------
    public void scheduleEnergyMaxModForOneTurn(int delta) {
        scheduleEnergyMaxModForTurns(delta, 1);
    }
    public void scheduleEnergyMaxModForTurns(int delta, int turns) {
        if (delta == 0 || turns <= 0) return;
        ResourcePlayer e = player.get(ResourceType.ENERGY);
        e.addToMax(delta); // sofort aktivieren
        energyMaxMods.add(new EnergyMaxMod(delta, turns + 1)); // turns = verbleibende Züge
    }
    public void expireEnergyMaxModsAtTurnEnd() {
        if (energyMaxMods.isEmpty()) return;

        ResourcePlayer e = player.get(ResourceType.ENERGY);
        Iterator<EnergyMaxMod> it = energyMaxMods.iterator();
        while (it.hasNext()) {
            EnergyMaxMod m = it.next();
            m.remainingTurns -= 1;
            if (m.remainingTurns <= 0) {
                e.addToMax(-m.delta); // revert
                it.remove();
            }
        }
    }

    public void enqueueEnergyMaxModForNextPhase(int delta, int turns) {
        if (delta == 0 || turns <= 0) return;
        pendingNextPhaseEnergyMaxMods.add(new EnergyMaxMod(delta, turns));
    }
    public void activateEnergyMaxModsForPhase() {
        if (pendingNextPhaseEnergyMaxMods.isEmpty()) return;
        for (EnergyMaxMod m : pendingNextPhaseEnergyMaxMods) {
            scheduleEnergyMaxModForTurns(m.delta, m.remainingTurns);
        }
        pendingNextPhaseEnergyMaxMods.clear();
    }

    public void enqueueEnergyMaxModForNextSemester(int delta, int turns) {
        if (delta == 0 || turns <= 0) return;
        pendingNextSemesterEnergyMaxMods.add(new EnergyMaxMod(delta, turns));
    }
    public void activateEnergyMaxModsForNextSemester() {
        if (pendingNextSemesterEnergyMaxMods.isEmpty()) return;
        for (EnergyMaxMod m : pendingNextSemesterEnergyMaxMods) {
            scheduleEnergyMaxModForTurns(m.delta, m.remainingTurns);
        }
        pendingNextSemesterEnergyMaxMods.clear();
    }


    // ---------- Stress - Sofort-Stress & Ticks ----------
    public void scheduleStressTicksForTurns(int amount, int turns) {
        if (amount == 0 || turns <= 0) return;
        stressTickMods.add(new StressTickMod(amount, turns));
    }
    public void applyTurnStartStressTicks() {
        if (stressTickMods.isEmpty()) return;
        for (StressTickMod m : stressTickMods) {
            player.applyToCurrentResource(ResourceType.STRESS, OperatorType.ADDITION, m.amount);
        }
    }
    public void tickAndExpireStressTicksAtTurnEnd() {
        if (stressTickMods.isEmpty()) return;
        stressTickMods.removeIf(m -> (--m.remainingTurns) <= 0);
    }

    public void enqueueStressInstantForNextPhase(int delta) {
        if (delta != 0) pendingNextPhaseStress += delta;
    }
    public void applyEnqueuedStressInstantForPhase() {
        if (pendingNextPhaseStress == 0) return;
        player.applyToCurrentResource(ResourceType.STRESS, OperatorType.ADDITION, pendingNextPhaseStress);
        pendingNextPhaseStress = 0;
    }
    public void enqueueStressTicksForNextPhase(int amount, int turns) {
        if (amount == 0 || turns <= 0) return;
        pendingNextPhaseStressMods.add(new StressTickMod(amount, turns));
    }
    public void activateStressTicksForPhase() {
        if (pendingNextPhaseStressMods.isEmpty()) return;
        stressTickMods.addAll(pendingNextPhaseStressMods);
        pendingNextPhaseStressMods.clear();
    }

    public void enqueueStressTicksForNextSemester(int amount, int turns) {
        if (amount == 0 || turns <= 0) return;
        pendingNextSemesterStressMods.add(new StressTickMod(amount, turns));
    }
    public void activateStressTicksForNextSemester() {
        if (pendingNextSemesterStressMods.isEmpty()) return;
        stressTickMods.addAll(pendingNextSemesterStressMods);
        pendingNextSemesterStressMods.clear();
    }
    public void applyHalfOfEnqueuedStressInstantAtSemesterStart() {
        if (pendingNextPhaseStress == 0) return;
        int half = pendingNextPhaseStress / 2;
        if (half != 0) {
            player.applyToCurrentResource(ResourceType.STRESS, OperatorType.ADDITION, half);
        }
        pendingNextPhaseStress = 0;
    }


    // ---------- Lernfortschritt ----------
    public void applyLearnProgressEffect(OperatorType op, int value, LearnSource src) {
        if (op == null || value == 0 || src == null) return;

        if (src == LearnSource.PLAYER) {
            switch (op) {
                case ADDITION -> accumulatedLearnProgressPlayer += value;
                case SUBTRACTION -> accumulatedLearnProgressPlayer -= value;
                case MULTIPLICATION -> accumulatedLearnProgressPlayer *= value;
                case DIVISION -> {
                    if (value == 0) throw new IllegalArgumentException("Division by zero in learn-progress effect");
                    accumulatedLearnProgressPlayer /= value;
                }
                default -> {}
            }
        } else if (src == LearnSource.BOSS) {
            switch (op) {
                case ADDITION -> accumulatedLearnProgressBoss += value;
                case SUBTRACTION -> accumulatedLearnProgressBoss -= value;
                case MULTIPLICATION -> accumulatedLearnProgressBoss *= value;
                case DIVISION -> {
                    if (value == 0) throw new IllegalArgumentException("Division by zero in learn-progress effect");
                    accumulatedLearnProgressBoss /= value;
                }
                default -> {}
            }
        }
    }
    public int drainPendingLearnProgressFromPlayer() {
        int total = accumulatedLearnProgressPlayer;
        accumulatedLearnProgressPlayer = 0;
        return total;
    }
    public int drainPendingLearnProgressFromBoss() {
        int total = accumulatedLearnProgressBoss;
        accumulatedLearnProgressBoss = 0;
        return total;
    }


    // ---------- Choice-Notes (für UI/Breakdown) ----------
    public void addChoiceNote(boolean fromBoss, String note) {
        if (note == null || note.isBlank()) return;
        (fromBoss ? lastBossChoiceNotes : lastPlayerChoiceNotes).add(note);
    }
    public List<String> drainPlayerChoiceNotes() {
        List<String> out = new ArrayList<>(lastPlayerChoiceNotes);
        lastPlayerChoiceNotes.clear();
        return out;
    }
    public List<String> drainBossChoiceNotes() {
        List<String> out = new ArrayList<>(lastBossChoiceNotes);
        lastBossChoiceNotes.clear();
        return out;
    }


    // ---------- Phasen-/Semester-Resets ----------
    public void notifyStartOfTurn(int turnNo) {
        this.currentTurnNo = turnNo;
    }
    public void phaseReset() {
        this.currentTurnNo = 0;
    }


    // ---------- Platzhalter für besondere Effekte ---------- // TODO
    public boolean hasDefeatedAllMiniBosses() { return false; }
    public boolean hasSkill(String skillId) { return false; }
    public boolean hasStatus(String statusId) { return false; }
    public void scheduleDelayedEffect(Object delayedEffect) {
        System.out.println("Scheduled delayed effect: " + delayedEffect); // TODO
    }
    public void fireEvent(EffectEventTrigger trig) {
        System.out.println("Triggered event: " + trig); // TODO
    }


    // ---------- Getter & Setter ----------
    public Player getPlayer() { return player; }
    public Random getRng() { return rng; }

    public RoundPhaseType getRoundPhase() { return currentRoundPhase; }
    public void setRoundPhase(RoundPhaseType r) { this.currentRoundPhase = r; }

    public String getActiveModuleId() { return activeModuleId; }
    public void setActiveModuleId(String mid) { this.activeModuleId = mid; }

    public int getSemester() { return semester; }
    public void setSemester(int semester) {
        this.semester = Math.max(1, semester);
    }
    public long getSemesterSeed() { return semesterSeed; }
    public void setSemesterSeed(long seed) { this.semesterSeed = seed; }

    public List<String> getSemesterModuleIds() { return semesterModuleIds; }
    public void setSemesterModuleIds(List<String> ids) {
        this.semesterModuleIds = (ids == null) ? List.of() : List.copyOf(ids);
    }

    public int getLectureBlockIndex() {
        return lectureBlockIndex;
    }
    public void setLectureBlockIndex(int lectureBlockIndex) {
        this.lectureBlockIndex = lectureBlockIndex;
    }
    public void resetLectureBlockIndex() {
        this.lectureBlockIndex = 0;
    }

    public boolean isAllSemesterModulesPreparedThisSemester() {
        return allSemesterModulesPreparedThisSemester;
    }
    public void setAllSemesterModulesPreparedThisSemester(boolean v) {
        this.allSemesterModulesPreparedThisSemester = v;
    }


    // ---------- Private Class ----------
    private static final class EnergyMaxMod {
        final int delta;
        int remainingTurns;
        EnergyMaxMod(int delta, int remainingTurns) {
            this.delta = delta;
            this.remainingTurns = Math.max(0, remainingTurns);
        }
    }
    private static final class StressTickMod {
        final int amount;
        int remainingTurns;
        StressTickMod(int amount, int remainingTurns) {
            this.amount = amount;
            this.remainingTurns = Math.max(0, remainingTurns);
        }
    }
}
