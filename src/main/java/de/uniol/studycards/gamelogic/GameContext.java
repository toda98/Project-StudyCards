package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.effect.EffectEventTrigger;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

import java.util.*;

/**
 * Execution context für eine laufende Session.
 * Hält Player, RNG, aktuelle RoundPhase, aktives Modul, Semesterzähler
 * und optional einen Vorlesungszeit-Zwischenspeicher.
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
    private final List<TempEnergyMod> tempEMods = new ArrayList<>();
    private final List<TempEnergyMod> pendingNextPhaseEnergyMods = new ArrayList<>();
    private final List<TempEnergyMod> pendingNextSemesterEnergyMods = new ArrayList<>();

    private int pendingNextPhaseStress = 0;
    private final List<TempStressMod> tempSMods = new ArrayList<>();
    private final List<TempStressMod> pendingNextPhaseStressMods = new ArrayList<>();
    private final List<TempStressMod> pendingNextSemesterStressMods = new ArrayList<>();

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

    public void enableLectureProgressMode(boolean enabled) { this.lectureProgressMode = enabled; }

    public void addLectureProgress(String moduleId, int delta) {
        if (!lectureProgressMode || moduleId == null || delta <= 0) return;
        lectureProgress.merge(moduleId, Math.max(0, delta), Integer::sum);
    }

    public void resetLectureProgress() { lectureProgress.clear(); }
    public Map<String,Integer> getLectureProgressSnapshot() { return Map.copyOf(lectureProgress); }

    public void applyTempEnergyMaxDeltaForOneTurn(int delta) {
        scheduleEnergyMaxDeltaForTurns(delta, 1);
    }

    // ----- NEW: einheitliche Turn-Ende-Methoden (+ Backwards-Compat-Wrappers) -----
    public void expireEnergyModsAtTurnEnd() { maybeExpireTempEnergyAtEndOfTurn(); }
    public void tickAndExpireStressModsAtTurnEnd() { tickAndExpireStressModsAtEndOfTurn(); }
    // --------------------------------------------------------------------------------

    public void maybeExpireTempEnergyAtEndOfTurn() {
        if (tempEMods.isEmpty()) return;

        var e = player.get(ResourceType.ENERGY);
        Iterator<TempEnergyMod> it = tempEMods.iterator();
        while (it.hasNext()) {
            TempEnergyMod m = it.next();
            m.remainingTurns -= 1;
            if (m.remainingTurns <= 0) {
                e.addToMax(-m.delta); // revert
                it.remove();
            }
        }
    }

    public void enqueueEnergyModForNextPhase(int delta, int turns) {
        if (delta == 0 || turns <= 0) return;
        pendingNextPhaseEnergyMods.add(new TempEnergyMod(delta, turns));
    }

    public void activatePendingPhaseEnergyMods() {
        if (pendingNextPhaseEnergyMods.isEmpty()) return;
        for (TempEnergyMod m : pendingNextPhaseEnergyMods) {
            scheduleEnergyMaxDeltaForTurns(m.delta, m.remainingTurns);
        }
        pendingNextPhaseEnergyMods.clear();
    }

    public void enqueueEnergyModForNextSemester(int delta, int turns) {
        if (delta == 0 || turns <= 0) return;
        pendingNextSemesterEnergyMods.add(new TempEnergyMod(delta, turns));
    }

    public void activatePendingNextSemesterEnergyMods() {
        if (pendingNextSemesterEnergyMods.isEmpty()) return;
        for (TempEnergyMod m : pendingNextSemesterEnergyMods) {
            scheduleEnergyMaxDeltaForTurns(m.delta, m.remainingTurns);
        }
        pendingNextSemesterEnergyMods.clear();
    }

    public void scheduleStressPerTurnForTurns(int amount, int turns) {
        if (amount == 0 || turns <= 0) return;
        tempSMods.add(new TempStressMod(amount, turns));
    }

    public void enqueueStressForNextPhase(int delta) {
        if (delta != 0) pendingNextPhaseStress += delta;
    }

    public void enqueueStressPerTurnForNextPhase(int amount, int turns) {
        if (amount == 0 || turns <= 0) return;
        pendingNextPhaseStressMods.add(new TempStressMod(amount, turns));
    }

    public void enqueueStressPerTurnForNextSemester(int amount, int turns) {
        if (amount == 0 || turns <= 0) return;
        pendingNextSemesterStressMods.add(new TempStressMod(amount, turns));
    }

    public void activatePendingPhaseStressPerTurn() {
        if (pendingNextPhaseStressMods.isEmpty()) return;
        tempSMods.addAll(pendingNextPhaseStressMods);
        pendingNextPhaseStressMods.clear();
    }

    public void activatePendingNextSemesterStressPerTurn() {
        if (pendingNextSemesterStressMods.isEmpty()) return;
        tempSMods.addAll(pendingNextSemesterStressMods);
        pendingNextSemesterStressMods.clear();
    }

    public void applyTurnStartStressMods() {
        if (tempSMods.isEmpty()) return;
        for (TempStressMod m : tempSMods) {
            player.applyToCurrentResource(ResourceType.STRESS, OperatorType.ADDITION, m.amount);
        }
    }

    public void tickAndExpireStressModsAtEndOfTurn() {
        if (tempSMods.isEmpty()) return;
        tempSMods.removeIf(m -> (--m.remainingTurns) <= 0);
    }

    public void activatePendingPhaseStress() {
        if (pendingNextPhaseStress == 0) return;
        player.applyToCurrentResource(ResourceType.STRESS, OperatorType.ADDITION, pendingNextPhaseStress);
        pendingNextPhaseStress = 0;
    }

    public void applyHalfOfPendingPhaseStressAtSemesterStart() {
        if (pendingNextPhaseStress == 0) return;
        int half = pendingNextPhaseStress / 2;
        if (half != 0) {
            player.applyToCurrentResource(ResourceType.STRESS, OperatorType.ADDITION, half);
        }
        pendingNextPhaseStress = 0;
    }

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

    public Map<String,Integer> subtractLecturePoolRandomWithBreakdown(int pool, List<String> moduleIds, Random random) {
        Map<String,Integer> bd = new LinkedHashMap<>();
        if (!lectureProgressMode || pool <= 0 || moduleIds == null || moduleIds.isEmpty()) return bd;

        int debt = pool;
        List<String> candidates = new ArrayList<>(moduleIds);
        Random r = (random != null ? random : new Random());

        while (debt > 0 && !candidates.isEmpty()) {
            String mid = candidates.get(r.nextInt(candidates.size()));

            if (isLectureMinibossCleared(mid)) {
                candidates.remove(mid);
                continue;
            }

            int before = lectureProgress.getOrDefault(mid, 0);
            if (before <= 0) {
                candidates.remove(mid);
                continue;
            }
            int chunk = Math.min(4, Math.min(debt, before)); // gleiche Chunk-Logik wie positiv
            int after = before - chunk;
            lectureProgress.put(mid, after);
            debt -= chunk;

            bd.merge(mid, -chunk, Integer::sum); // negative Einträge im Breakdown
            if (after <= 0) candidates.remove(mid);
        }
        return bd;
    }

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

    public void scheduleEnergyMaxDeltaForTurns(int delta, int turns) {
        if (delta == 0 || turns <= 0) return;
        ResourcePlayer e = player.get(ResourceType.ENERGY);
        e.addToMax(delta); // sofort aktivieren
        tempEMods.add(new TempEnergyMod(delta, turns + 1)); // turns = verbleibende Züge
    }

    public List<String> snapshotSemesterModuleIds() {
        return List.copyOf(semesterModuleIds);
    }

    public void restoreSemesterModuleIds(List<String> snapshot) {
        setSemesterModuleIds(snapshot);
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

    // ---------- NEW: Phasen-/Semester-Resets ----------
    /** Wird zu Beginn einer Phase vom TurnManager aufgerufen. */
    public void phaseReset() {
        this.currentTurnNo = 0;
        // absichtlich KEIN Reset von lectureProgress etc. (das passiert gezielt an anderen Stellen)
    }

    /** Wird vom SemesterManager beim Start eines neuen Semesters verwendet. */
    public void semesterReset() {
        resetLectureBlockIndex();
        setAllSemesterModulesPreparedThisSemester(false);
        clearLectureMinibossCleared();
        resetLectureProgress();
        // Semester-Module-IDs bleiben erhalten; UI/Flow setzt sie neu beim Enroll
    }
    // ---------------------------------------------------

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

    public void markLectureMinibossCleared(String moduleId) {
        if (moduleId != null) lectureMinibossCleared.add(moduleId);
    }
    public boolean isLectureMinibossCleared(String moduleId) {
        return moduleId != null && lectureMinibossCleared.contains(moduleId);
    }

    public Set<String> getLectureMinibossCleared() {
        return Collections.unmodifiableSet(lectureMinibossCleared);
    }
    public void clearLectureMinibossCleared() {
        lectureMinibossCleared.clear();
    }

    public void notifyStartOfTurn(int turnNo) {
        this.currentTurnNo = turnNo;
    }

    // ---------- Private Helper ----------
    private static final class TempEnergyMod {
        final int delta;
        int remainingTurns;
        TempEnergyMod(int delta, int remainingTurns) {
            this.delta = delta;
            this.remainingTurns = Math.max(0, remainingTurns);
        }
    }

    private static final class TempStressMod {
        final int amount;
        int remainingTurns;
        TempStressMod(int amount, int remainingTurns) {
            this.amount = amount;
            this.remainingTurns = Math.max(0, remainingTurns);
        }
    }

    // ---------- For ConsoleTestMethods ----------
    public boolean isLectureProgressMode() { return lectureProgressMode; }
}
