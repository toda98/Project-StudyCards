package de.uniol.studycards.gamelogic.util;

import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

public class GameLogger {
    private static final Logger log = LoggerFactory.getLogger(GameLogger.class);

    public static void logPlayerSnapshot(Player p) {
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        ResourcePlayer s = p.get(ResourceType.STRESS);
        log.info("Player snapshot | PlayerID {} | Playername: {} | Current Energy: {} | Max Energy: {} | Current Stress: {} | Max Stress: {}",
                p.getPlayerId(), p.getPlayerName(), e.getCurrent(), e.getMax(), s.getCurrent(), s.getMax());
    }

    public static void logFieldOfStudySelection(Player p, FieldOfStudy fos) {
        log.info("FieldOfStudy set | PlayerID: {} | Playername: {} | FieldID: {} | FieldName: {}",
                p != null ? p.getPlayerId() : "null",
                p != null ? p.getPlayerName() : "null",
                fos != null ? fos.getFieldOfStudyId() : "null",
                fos != null ? fos.getFieldOfStudyName() : "null");
    }

    public static void logPlayerSkillsInitialized(Player p, List<Skill> skills) {
        int total = (skills == null) ? 0 : skills.size();
        int subj = 0, inter = 0;
        if (skills != null) {
            for (Skill s : skills) {
                if (s.getType() == SkillType.SUBJECT_SPECIFIC) subj++;
                else if (s.getType() == SkillType.INTERDISCIPLINARY) inter++;
            }
        }
        String playerId = (p != null ? p.getPlayerId() : "null");
        String playerName = (p != null ? p.getPlayerName() : "null");
        String fieldId = (p != null && p.getFieldOfStudy() != null)
                ? p.getFieldOfStudy().getFieldOfStudyId() : "n/a";

        log.info("Player skills initialized | PlayerID: {} | Playername: {} | FieldID: {} | Total Skills: {} | Subject-specific: {} | Interdisciplinary: {}",
                playerId, playerName, fieldId, total, subj, inter);
    }

    public static void logDeckBuild(String kind, EnumSet<CardPhaseType> phases) {
        log.info("Building {} deck for phases = {}",
                kind, phases);
    }

    public static void logIncrementSemester(int semester) {
        StackTraceElement[] trace = Thread.currentThread().getStackTrace();
        String callerInfo = Arrays.stream(trace)
                .skip(2) // skip getStackTrace + logIncrementSemester
                .limit(5) // nur die nächsten 5 Frames anzeigen
                .map(StackTraceElement::toString)
                .reduce((a, b) -> a + " <- " + b)
                .orElse("no caller");

        log.info("[Semester] Advanced to semester {} | caller={}", semester, callerInfo);
    }
}
