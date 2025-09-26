package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.effect.EffectEventTrigger;
import de.uniol.studycards.gamelogic.domain.player.Player;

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
    private final Map<String,Integer> lectureProgress = new LinkedHashMap<>();
    private boolean lectureProgressMode = false; // true innerhalb VL-Blöcke, false sonst
    private List<String> semesterModuleIds = List.of();
    private boolean allSemesterModulesPreparedThisSemester = false;
    private final Set<String> lectureMinibossCleared = new LinkedHashSet<>();

    private int accumulatedLearnProgress = 0;

    public GameContext(Player player, long seed) {
        this.player = player;
        this.rng = new Random(seed);
        this.semesterSeed = seed;
    }

    /** Welche Card-Phasen gelten in dieser Spielrunde? (Mapping Round --> CardPhaseType) */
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

    public void applyLearnProgressEffect(OperatorType op, int value) {
        if (op == null) return;
        switch (op) {
            case ADDITION       -> accumulatedLearnProgress += value;
            case SUBTRACTION    -> accumulatedLearnProgress -= value;
            case MULTIPLICATION -> accumulatedLearnProgress *= value;
            case DIVISION -> {
                if (value == 0) throw new IllegalArgumentException("Division by zero in learn-progress effect");
                accumulatedLearnProgress /= value;
            }
            default -> { /* no-op */ }
        }
    }

    public int drainPendingLearnProgress() {
        int total = accumulatedLearnProgress;
        accumulatedLearnProgress = 0;
        return total;
    }

    public int subtractLecturePoolRandom(int pool, List<String> moduleIds, Random random) {
        if (!lectureProgressMode || pool <= 0 || moduleIds == null || moduleIds.isEmpty()) return 0;

        int removedTotal = 0;
        List<String> candidates = new ArrayList<>(moduleIds);
        while (pool > 0 && !candidates.isEmpty()) {
            String mid = candidates.get(random.nextInt(candidates.size()));
            int before = lectureProgress.getOrDefault(mid, 0);
            if (before <= 0) {
                candidates.remove(mid);
                continue;
            }
            int chunk = Math.min(Math.min(4, pool), before);
            int after = before - chunk;
            lectureProgress.put(mid, after);
            pool         -= chunk;
            removedTotal += chunk;

            if (after <= 0) {
                candidates.remove(mid);
            }
        }
        return removedTotal;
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
    public void setSemester(int semester) { this.semester = Math.max(1, semester); }
    public long getSemesterSeed() { return semesterSeed; }
    public void setSemesterSeed(long seed) { this.semesterSeed = seed; }

    public List<String> getSemesterModuleIds() { return semesterModuleIds; }
    public void setSemesterModuleIds(List<String> ids) {
        this.semesterModuleIds = (ids == null) ? List.of() : List.copyOf(ids);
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


    // ---------- For ConsoleTestMethods ----------
    public boolean isLectureProgressMode() { return lectureProgressMode; }
}
