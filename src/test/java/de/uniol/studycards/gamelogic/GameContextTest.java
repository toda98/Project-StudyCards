package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameContextTest {

    private static Player newPlayer() {
        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESS, 10, 0)
        );
    }

    @Test
    @DisplayName("RoundPhase setzen/lesen funktioniert")
    void setGetRoundPhase() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        ctx.setRoundPhase(RoundPhaseType.LECTURE_PERIOD);
        assertEquals(RoundPhaseType.LECTURE_PERIOD, ctx.getRoundPhase());
        ctx.setRoundPhase(RoundPhaseType.EXAMINATION_PERIOD);
        assertEquals(RoundPhaseType.EXAMINATION_PERIOD, ctx.getRoundPhase());
    }

    @Test
    @DisplayName("Semester-Module werden gespeichert (immutable copy)")
    void semesterModuleIds() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        ctx.setSemesterModuleIds(List.of("inf030", "inf031"));
        List<String> ids = ctx.getSemesterModuleIds();
        assertEquals(2, ids.size());
        assertTrue(ids.contains("inf030"));
        assertThrows(UnsupportedOperationException.class, () -> ids.add("x")); // unmodifiable
    }

    @Test
    @DisplayName("Lecture-Progress: Pool-Verteilung schreibt ausschließlich in den VL-Puffer")
    void lectureProgressDistribution() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        ctx.setSemesterModuleIds(List.of("m1", "m2", "m3"));

        ctx.enableLectureProgressMode(true);

        int pool = 10;
        List<String> targets = ctx.getSemesterModuleIds();
        Random rng = ctx.getRng();
        int applied = 0;

        while (pool > 0 && !targets.isEmpty()) {
            String mid = targets.get(rng.nextInt(targets.size()));
            int chunk = Math.min(1 + rng.nextInt(Math.min(4, pool)), pool);
            ctx.addLectureProgress(mid, chunk);
            applied += chunk;
            pool -= chunk;
        }

        Map<String,Integer> snap = ctx.getLectureProgressSnapshot();
        assertFalse(snap.isEmpty(), "Lecture buffer should not be empty after distribution");
        int sum = snap.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(applied, sum, "Sum of VL-buffer entries must equal applied total");

        // Reset löscht Puffer
        ctx.resetLectureProgress();
        assertTrue(ctx.getLectureProgressSnapshot().isEmpty(), "Lecture buffer should be empty after reset");
    }

    @Test
    @DisplayName("RNG ist deterministisch bei gleichem Seed")
    void rngDeterministic() {
        GameContext a = new GameContext(newPlayer(), 123L);
        GameContext b = new GameContext(newPlayer(), 123L);

        Random ra = a.getRng();
        Random rb = b.getRng();

        // vergleiche die ersten paar Werte
        for (int i = 0; i < 5; i++) {
            assertEquals(ra.nextInt(), rb.nextInt(), "RNG sequence mismatch at i = " + i);
        }
    }

    @Test
    @DisplayName("activeModuleId Getter/Setter")
    void activeModuleId() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        assertNull(ctx.getActiveModuleId());
        ctx.setActiveModuleId("inf800");
        assertEquals("inf800", ctx.getActiveModuleId());
    }

    @Test
    @DisplayName("Platzhalter-Methoden liefern false und werfen keine Exception")
    void placeholdersAreSafe() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        assertFalse(ctx.hasDefeatedAllMiniBosses());
        assertFalse(ctx.hasSkill("SK_ANY"));
        assertFalse(ctx.hasStatus("STAT_ANY"));

        // sollten nur loggen, keine Exception
        ctx.scheduleDelayedEffect("dummy");
        ctx.fireEvent(null);
    }

    @Test
    @DisplayName("")
    void lectureBufferWriteAndReset() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        ctx.setSemesterModuleIds(List.of("m1","m2"));
        ctx.enableLectureProgressMode(true);

        // einfacher driver: Punkte direkt in den Puffer schreiben
        Random r = ctx.getRng();
        int pool = 10, applied = 0;
        while (pool > 0) {
            String mid = ctx.getSemesterModuleIds().get(r.nextInt(ctx.getSemesterModuleIds().size()));
            int chunk = Math.min(1 + r.nextInt(Math.min(4, pool)), pool);
            ctx.addLectureProgress(mid, chunk);
            applied += chunk;
            pool -= chunk;
        }

        Map<String,Integer> snap = ctx.getLectureProgressSnapshot();
        int sum = snap.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(applied, sum);
        ctx.resetLectureProgress();
        assertTrue(ctx.getLectureProgressSnapshot().isEmpty());
    }

    @Test
    @DisplayName("")
    void minibossMarkers() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        assertFalse(ctx.isLectureMinibossCleared("m1"));
        ctx.markLectureMinibossCleared("m1");
        assertTrue(ctx.isLectureMinibossCleared("m1"));
        assertTrue(ctx.getLectureMinibossCleared().contains("m1"));
        ctx.clearLectureMinibossCleared();
        assertFalse(ctx.isLectureMinibossCleared("m1"));
    }
}

