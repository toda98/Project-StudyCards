package de.uniol.studycards.app;

import de.uniol.studycards.datastorage.storage.CurriculumStorage;
import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.RoundPhaseType;
import de.uniol.studycards.gamelogic.TurnResult;
import de.uniol.studycards.gamelogic.common.EffectText;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceGroup;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gamelogic.SemesterManager;
import de.uniol.studycards.gamelogic.TurnManager;

import java.util.*;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

/**
 * Vollständiger Konsolen-Durchlauf für StudyCards.
 */
public final class ConsolePlaythrough {

    private final GameService game;
    private final SemesterManager semesterManager;
    private final TurnManager turns;
    private final Scanner in;

    // Laufzeitzustand
    private Player player;
    private GameContext ctx;

    private static final String HAND_HDR = "Index | LearnProgress | Stress | Energy | EnergyCost | CardName";
    private static final String SUM_SEP = "---------------------------------------------------------------";

    public ConsolePlaythrough(GameService gameService) {
        this.game = Objects.requireNonNull(gameService);
        this.semesterManager = new SemesterManager(gameService);
        this.turns = semesterManager.getTurnManager();
        this.in = new Scanner(System.in);
    }

    public void run() {
        header("StudyCards – Console (Geführter Durchlauf)");

        // 1) Setup
        setupNewGameGuided();

        runSemesterLoop();
    }

    private void runSemesterCycle() {
        // VL-Block 1
        startLectureBlockFlowAuto(1);
        playPhaseManuallyUntilEnd("VL-Block 1");

        // Reset VL-Progress
        semesterManager.resetLectureProgress(ctx);

        // VL-Block 2 (falls nötig)
        if (!ctx.isAllSemesterModulesPreparedThisSemester()) {
            startLectureBlockFlowAuto(2);
            playPhaseManuallyUntilEnd("VL-Block 2");
        } else {
            ok("VL-Block 2 wird übersprungen (alle Minibosse in VL1 besiegt).");
        }

        // Prüfungswahl
        List<String> examIds = askExamSelectionFromSemesterModules();
        if (!examIds.isEmpty()) {
            semesterManager.registerExams(ctx, examIds);

            // Prüfungsphase starten
            beginExamPhaseFlow();
            playPhaseManuallyUntilEnd("Prüfungsphase");

            // Ergebnisse auswerten
            semesterManager.evaluateAllRegisteredExams(ctx);
        } else {
            warn("Keine Prüfungen gewählt – Prüfungsphase wird übersprungen.");
        }

        String pid = game.getCurrentPlayerId();
        List<String> failed = game.listFailedModuleIds(pid);
        if (!failed.isEmpty()) {
            // VL-freie Zeit auf Failed-Module umlenken (Backup/Restore der Semester-Module)
            List<String> backup = semesterManager.swapSemesterModules(ctx, failed);

            long seedLF = ctx.getSemesterSeed() * 13L + 5L;
            semesterManager.startLectureFreeBlock(ctx, failed, seedLF);
            ok("Vorlesungsfreie Zeit (Retake-Vorbereitung) gestartet.");
            playPhaseManuallyUntilEnd("Vorlesungsfreie Zeit");

            semesterManager.restoreSemesterModules(ctx, backup);

            // Wiederholungsprüfungen nur für Failed-Module
            long seedRE = ctx.getSemesterSeed() * 17L + 9L;
            semesterManager.beginRepeatExamPhase(ctx, failed, seedRE);
            ok("Wiederholungsprüfungen gestartet.");
            playPhaseManuallyUntilEnd("Wiederholungsprüfungsphase");

            // Ergebnisse der Wiederholungsprüfungen
            semesterManager.evaluateAllRegisteredExams(ctx);
        } else {
            info("Keine Wiederholungen nötig.");
        }

        // Semester++
        semesterManager.incrementSemester(ctx);
        ok("Semester abgeschlossen. Nächstes Semester startet wieder bei Modulauswahl.");
    }

    private void runSemesterLoop() {
        boolean keepGoing = true;

        while (keepGoing) {
            runSemesterCycle();

            // BAM-Abbruch prüfen
            if (isBamPassed()) {
                ok("Bachelorarbeit bestanden! Spielende erreicht.");
                break;
            }

            // Spieler fragen, ob er weitermachen möchte
            keepGoing = yesNo("Weiteres Semester spielen? [j/n]");
            if (keepGoing) {
                // Neue Module für das nächste Semester wählen
                pickSemesterModulesFlow();

                // Neues Semester initialisieren
                long newSeed = System.currentTimeMillis();
                semesterManager.startNewSemester(ctx, newSeed);
                ctx.setSemesterSeed(newSeed);
            }
        }

        ok("Spiel beendet. Danke fürs Spielen!");
    }

    private boolean isBamPassed() {
        try {
            String pid = game.getCurrentPlayerId();
            var state = game.getModuleState(pid, "bam");
            return state == ModuleState.PASSED;
        } catch (Exception ex) {
            warn("BAM-Check fehlgeschlagen: " + ex.getMessage());
            return false;
        }
    }

    private void beginExamPhaseFlow() {
        long seed = ctx.getSemesterSeed() * 37L + 7L;
        semesterManager.beginExamPhase(ctx, seed);
        ok("Prüfungsphase gestartet.");
    }


    // ----------------------------- Darstellung -----------------------------
    private void showIndexed(List<PlayerCard> list) {
        for (int i = 0; i < list.size(); i++) {
            PlayerCard c = list.get(i);
            System.out.printf("[%d] %s (%s)%n", i + 1, c.getCardName(), c.getCardId());
        }
    }

    private void printTurnResult(String title, TurnResult tr) {
        sub(title);
        if (tr == null) { warn("Kein Ergebnis."); return; }
        System.out.println("PhaseEnded = " + tr.phaseEnded());
    }


    // ----------------------------- Private Helpers -----------------------------
    private List<String> parseIds(String input) {
        if (input == null || input.isBlank()) return List.of();
        return Arrays.stream(input.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toList());
    }

    private List<Integer> parseIndexList(String input, int size) {
        if (input == null || input.isBlank()) return List.of();
        List<Integer> out = new ArrayList<>();
        for (String part : input.split(",")) {
            try {
                int v = Integer.parseInt(part.trim());
                if (v >= 1 && v <= size) out.add(v - 1);
            } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    private List<Integer> resolveIndices(String input, List<PlayerCard> list) {
        // Erlaubt Indizes (1..n) oder echte IDs gemischt
        if (input == null || input.isBlank()) return List.of();
        List<Integer> out = new ArrayList<>();
        Set<Integer> used = new HashSet<>();

        String[] parts = input.split(",");
        for (String raw : parts) {
            String s = raw.trim();
            if (s.isEmpty()) continue;

            // Index?
            try {
                int v = Integer.parseInt(s);

                // 0-basig passend?
                if (v >= 0 && v < list.size()) {
                    if (used.add(v)) out.add(v);
                    continue;
                }
                // 1-basig passend?
                int idx0 = v - 1;
                if (idx0 >= 0 && idx0 < list.size()) {
                    if (used.add(idx0)) out.add(idx0);
                    continue;
                }
                // sonst ignorieren und als ID versuchen
            } catch (NumberFormatException ignored) {}

            // ID?
            int byId = -1;
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).getCardId().equalsIgnoreCase(s)) { byId = i; break; }
            }
            if (byId >= 0 && used.add(byId)) out.add(byId);
        }
        return out;
    }

    private String ask(String prompt) {
        System.out.print(prompt + " ");
        return in.nextLine().trim();
    }

    private int askIndex(int min, int max, String label) {
        while (true) {
            System.out.printf("%s [%d-%d]: ", label, min, max);
            String s = in.nextLine().trim();
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) {}
            warn("Bitte Zahl im gültigen Bereich eingeben.");
        }
    }

    private void header(String s) { System.out.println("\n=== " + s + " ==="); }
    private void sub(String s)    { System.out.println("\n-- " + s + " --"); }
    private void info(String s)   { System.out.println("[i] " + s); }
    private void ok(String s)     { System.out.println("[ok] " + s); }
    private void warn(String s)   { System.out.println("[!] " + s); }

    private static <T> T safe(Callable<T> op, T fallback) {
        try {
            return op.call();
        } catch (Exception e) {
            return fallback;
        }
    }

    private void pickSemesterModulesFlow() {
        sub("Curriculum-Übersicht & Einschreibung");

        // Bereichsübersicht: KP earned / required
        String fieldId = player.getFieldOfStudy().getFieldOfStudyId();
        Map<String,Integer> earnedByArea = safe(() -> game.getEarnedCreditsByArea(game.getCurrentPlayerId(), fieldId), Map.of());
        List<CurriculumStorage.AreaRequirementRow> reqs = safe(() -> game.getCreditRequirementsByArea(fieldId), List.of());

        System.out.println("Areas (earned / required):");
        int totalEarned = 0;
        for (var r : reqs) {
            int have = earnedByArea.getOrDefault(r.areaId, 0);
            totalEarned += have;

            // Manche Curricula haben min/max statt eines festen Wertes
            String requiredText;
            if (r.minRequired != null || r.maxRequired != null) {
                Integer min = (r.minRequired != null ? r.minRequired : 0);
                Integer max = (r.maxRequired != null ? r.maxRequired : min);
                requiredText = min + ".." + max;
            } else {
                // Wenn dein Modell hier ein int ist: r.requiredCredits (ohne null-check)
                int required = r.requiredCredits;
                requiredText = String.valueOf(required);
            }

            System.out.printf("  • %s: %d / %s KP%n", r.areaName, have, requiredText);
        }
        System.out.printf("  » Gesamt KP: %d / 180%n%n", totalEarned);

        System.out.println();

        // Modulliste pro Area (geordnet)
        List<CurriculumStorage.TypeAreaModuleRow> rows = safe(() -> game.getTypeAreaModulesOrdered(fieldId), List.of());
        String curArea = null;
        for (var row : rows) {
            if (row.areaId != null && !Objects.equals(curArea, row.areaId)) {
                curArea = row.areaId;
                System.out.println("\n== " + row.areaName + " ==");
            }
            if (row.moduleId == null) continue;

            String mid = row.moduleId;
            String name = row.moduleName != null ? row.moduleName : mid;
            int kp = (row.moduleCredits != null ? row.moduleCredits : 0);
            ModuleState st = game.getModuleState(game.getCurrentPlayerId(), mid);
            int attempts = game.getModuleAttemptsOrZero(game.getCurrentPlayerId(), mid);

            System.out.printf("%s | %s | %d KP | %s | Attempts %d%n",
                    mid, name, kp, st, attempts);
        }

        System.out.println();
        info("Module zum Einschreiben (Komma-separierte IDs, leer = Abbruch):");
        String line = in.nextLine().trim();
        if (line.isBlank()) return;

        List<String> ids = parseIds(line);
        if (ids.isEmpty()) { warn("Keine gültigen IDs."); return; }

        game.enrollModulesForSemester(game.getCurrentPlayerId(), ids, player);
        ok("Einschreibung abgeschlossen: " + ids);

        // Semester-Module ins Context setzen (für VL-Verteilung)
        ctx.setSemesterModuleIds(ids);
    }

    private void handTable(List<PlayerCard> cards) {
        System.out.println(HAND_HDR);
        for (int i = 0; i < cards.size(); i++) {
            PlayerCard c = cards.get(i);
            System.out.println(rowForCard(i, c));
        }
    }

    private String rowForCard(int index, PlayerCard c) {
        String lp = "", st = "", en = "";
        int cost = Math.max(0, c.getEnergyConsumption());

        var effs = (c.getCardEffect() != null) ? Arrays.asList(c.getCardEffect()) : List.<Effect>of();
        for (Effect e : effs) {
            if (e == null) continue;
            String sign = opToString(e.getOperatorType());
            int val = e.getEffectValue();

            switch (e.getAffectedResourceType()) {
                case LEARN_PROGRESS -> lp = sign + val;
                case STRESS        -> st = sign + val;
                case ENERGY        -> en = sign + val;  // Max-Änderung (temporär)
                default -> {}
            }
        }
        String base = String.format("%5d | %12s  | %6s | %6s | %10d | %s",
                index, lp, st, en, cost, safeName(c.getCardName(), c.getCardId()));

        String choice = readableChoiceGroupSummary(c.getChoiceGroups());
        return base + (choice.isEmpty() ? "" : choice);
    }

    private String opToString(OperatorType op) {
        if (op == null) return "+";
        return switch (op) {
            case ADDITION -> "+";
            case SUBTRACTION -> "-";
            case MULTIPLICATION -> "*";
            case DIVISION -> "/";
            default -> "";
        };
    }

    private String safeName(String name, String fallback) {
        if (name != null && !name.isBlank()) return name;
        return (fallback != null ? fallback : "Card");
    }

    private PreviewSum computePreviewSumInOrder(List<PlayerCard> hand, List<Integer> indexOrder) {
        int energyCost = 0;
        long lp = 0; // Lernprogress kann wachsen (Multiplikation), long zur Sicherheit
        int stress = 0;
        int energyMaxDelta = 0;

        for (int idx : indexOrder) {
            PlayerCard c = hand.get(idx);
            energyCost += Math.max(0, c.getEnergyConsumption());

            var effs = (c.getCardEffect() != null) ? Arrays.asList(c.getCardEffect()) : List.<Effect>of();
            for (Effect e : effs) {
                if (e == null) continue;
                int v = e.getEffectValue();
                OperatorType op = (e.getOperatorType() != null) ? e.getOperatorType() : OperatorType.ADDITION;

                switch (e.getAffectedResourceType()) {
                    case LEARN_PROGRESS -> lp = applySeq(lp, op, v);   // sequentiell: +1, +2, *3 => 9
                    case STRESS        -> stress = (int)applySeq(stress, op, v);
                    case ENERGY        -> energyMaxDelta = (int)applySeq(energyMaxDelta, op, v); // additiv sinnvoll
                    default -> {}
                }
            }
        }
        return new PreviewSum(lp, stress, energyMaxDelta, energyCost);
    }

    private long applySeq(long cur, OperatorType op, int v) {
        if (op == null) op = OperatorType.ADDITION;
        return switch (op) {
            case ADDITION       -> cur + v;
            case SUBTRACTION    -> cur - v;
            case MULTIPLICATION -> cur * v;
            case DIVISION       -> (v == 0 ? cur : cur / v);
            default             -> cur;
        };
    }

    private record PreviewSum(long learn, int stress, int energyMaxDelta, int energyCost) {}

    private TurnResult manualTurnFlow() {
        turns.beginTurn(ctx);
        sub("Spielzug " + turns.getTurnCounter() + " – " + ctx.getRoundPhase());

        List<PlayerCard> hand = turns.getCurrentHand();
        if (hand.isEmpty()) {
            warn("Leere Hand.");
            return new TurnResult(true); // sicherheitshalber Phase beenden
        }

        var e = player.get(ResourceType.ENERGY);
        var s = player.get(ResourceType.STRESS);

        while (true) {
            // Status + Hand anzeigen
            sub("Aktuelle Hand");
            System.out.printf("Energie %d/%d | Stress %d/%d%n", e.getCurrent(), e.getMax(), s.getCurrent(), s.getMax());
            handTable(hand);

            String sel = ask("Reihenfolge (Indizes 0..n-1 oder IDs, Komma; leer = erneut wählen):");
            if (sel.isBlank()) {
                // einfach erneut fragen, ohne Turn zu verlieren
                continue;
            }
            List<Integer> indexOrder = resolveIndices(sel, hand);
            if (indexOrder.isEmpty()) {
                warn("Keine gültige Auswahl.");
                continue;
            }

            // Preview
            sub("Preview");
            System.out.println(HAND_HDR);
            for (int idx : indexOrder) {
                PlayerCard c = hand.get(idx);
                System.out.println(rowForCard(idx, c));
            }
            System.out.println(SUM_SEP);
            PreviewSum sum = computePreviewSumInOrder(hand, indexOrder);
            System.out.printf(" SUM  | %12d  | %6d | %6d | %10d | %s%n",
                    sum.learn(), sum.stress(), sum.energyMaxDelta(), sum.energyCost(), "—");

            if (!yesNo("Diese Karten so spielen? [j/n]")) {
                // erneut Auswahl treffen
                continue;
            }

            // Vorher-Snapshot
            StateSnap before = snapshotForSummary();

            // Karten spielen — bei Energiefehler erneut Auswahl fragen (ohne neuen Turn zu starten!)
            try {
                turns.playSelectedInOrder(ctx, indexOrder);
            } catch (Exception ex) {
                warn("Fehler beim Ausspielen: " + ex.getMessage());
                // Zurück zur Auswahlschleife mit derselben Hand
                continue;
            }

            // Keep aus ungespielten auswählen (optional)
            List<PlayerCard> unplayed = turns.getLastUnplayed();
            List<Integer> keepIdx = List.of();
            if (!unplayed.isEmpty()) {
                info("Ungespielte Karten:");
                showIndexed(unplayed);
                String keepSel = ask("Indices zum Behalten (Komma, leer = kein Keep):");
                keepIdx = keepSel.isBlank() ? List.of() : parseIndexList(keepSel, unplayed.size());
            }

            // Endturn: flusht Player-Pool, Boss spielt, Boss-Pool flusht, Ende prüfen
            TurnResult tr = turns.endTurnWithKeep(ctx, keepIdx);

            // Nachher-Snapshot
            StateSnap after = snapshotForSummary();
            StateSnap playerAfterLogical = applyPlayerPreviewToBefore(before, sum);

            boolean lectureLike = (ctx.getRoundPhase() == RoundPhaseType.LECTURE_PERIOD
                    || ctx.getRoundPhase() == RoundPhaseType.LECTURE_FREE_PERIOD);

            // Spieler-Zusammenfassung
            sub("Spieler-Zusammenfassung (dieser Zug)");
            printPlayerDelta(before, playerAfterLogical, turns.getLastPlayerLearnBreakdown());
            List<String> pChoices = turns.getLastPlayerChoiceNotes();
            if (pChoices != null && !pChoices.isEmpty()) {
                System.out.println(" Zufallsentscheidungen (Spieler):");
                for (String pC : pChoices) System.out.println("   • " + pC);
            }
            if (lectureLike) {
                List<String> ids = ctx.getSemesterModuleIds();
                Map<String,Integer> curBefore = buildLectureCurFromSnap(before, ids);
                Map<String,Integer> curAfterPlayer = applyDelta(curBefore, turns.getLastPlayerLearnBreakdown());
                Map<String,Integer> req = buildLectureReq(ids);
                printModuleTable("Module (nach Spieler)", ids, curAfterPlayer, req);
            } else {
                List<String> ids = safe(() -> game.listRegisteredModuleIds(game.getCurrentPlayerId()), List.of());
                Map<String,Integer> curBefore = before.exam;
                Map<String,Integer> curBeforeNorm = new LinkedHashMap<>();
                for (String id : ids) curBeforeNorm.put(id, curBefore.getOrDefault(id, 0));
                Map<String,Integer> curAfterPlayer = applyDelta(curBeforeNorm, turns.getLastPlayerLearnBreakdown());
                Map<String,Integer> req = buildExamReq(ids);
                printModuleTable("Module (nach Spieler)", ids, curAfterPlayer, req);
            }

            // Boss-Zusammenfassung
            sub("Boss-Zusammenfassung (dieser Zug)");
            printBossTableAndSum(turns.getLastBossPlayed());
            List<String> bChoices = turns.getLastBossChoiceNotes();
            if (bChoices != null && !bChoices.isEmpty()) {
                System.out.println(" Zufallsentscheidungen (Boss):");
                for (String bC : bChoices) System.out.println("   • " + bC);
            }
            printBossDelta(playerAfterLogical, after, turns.getLastBossLearnBreakdown());

            if (lectureLike) {
                List<String> ids = ctx.getSemesterModuleIds();
                Map<String,Integer> curAfter = ctx.getLectureProgressSnapshot();
                Map<String,Integer> req = buildLectureReq(ids);
                Map<String,Integer> curFilt = new LinkedHashMap<>();
                for (String id : ids) curFilt.put(id, curAfter.getOrDefault(id, 0));
                printModuleTable("Module (nach Boss)", ids, curFilt, req);
            } else {
                List<String> ids = safe(() -> game.listRegisteredModuleIds(game.getCurrentPlayerId()), List.of());
                Map<String,Integer> curAfter = buildExamCur(ids);
                Map<String,Integer> req = buildExamReq(ids);
                printModuleTable("Module (nach Boss)", ids, curAfter, req);
            }

            ctx.maybeExpireTempEnergyAtEndOfTurn();
            printTurnResult("Zug beendet", tr);
            return tr;
        }
    }

    private static final class StateSnap {
        final int energyCur, energyMax, stress;
        final Map<String,Integer> vl;      // VL-Puffer (Lecture)
        final Map<String,Integer> exam;    // Exam-Progress (registered modules only)
        StateSnap(int eCur, int eMax, int st, Map<String,Integer> vl, Map<String,Integer> ex) {
            this.energyCur = eCur; this.energyMax = eMax; this.stress = st;
            this.vl = vl; this.exam = ex;
        }
    }

    private StateSnap snapshotForSummary() {
        var e = player.get(ResourceType.ENERGY);
        var s = player.get(ResourceType.STRESS);
        Map<String,Integer> vl = ctx.isLectureProgressMode()
                ? ctx.getLectureProgressSnapshot()
                : Map.of();

        // Nur registrierte Module (Exam-Phase)
        List<String> regs = safe(() -> game.listRegisteredModuleIds(game.getCurrentPlayerId()), List.of());
        Map<String,Integer> ex = new LinkedHashMap<>();
        for (String mid : regs) {
            int[] pr = safe(() -> game.moduleProgressAndRequired(game.getCurrentPlayerId(), mid, player), new int[]{0,0});
            ex.put(mid, pr[0]);
        }
        return new StateSnap(e.getCurrent(), e.getMax(), s.getCurrent(), vl, ex);
    }

    private void printPlayerDelta(StateSnap before, StateSnap after, Map<String,Integer> learnBd) {
        // Ressourcen
        System.out.printf(" Energie: %d/%d -> %d/%d%n", before.energyCur, before.energyMax, after.energyCur, after.energyMax);
        System.out.printf(" Stress : %d -> %d%n", before.stress, after.stress);

        // Lernen
        if (ctx.isLectureProgressMode()) {
            if (learnBd == null || learnBd.isEmpty()) { System.out.println(" VL-Lernen: —"); return; }
            System.out.println(" VL-Lernen (Breakdown):");
            learnBd.forEach((mid, v) -> System.out.printf("   • %s: %+d%n", mid, v));
        } else {
            if (learnBd == null || learnBd.isEmpty()) { System.out.println(" Exam-Lernen: —"); return; }
            System.out.println(" Exam-Lernen (Breakdown):");
            learnBd.forEach((mid, v) -> System.out.printf("   • %s: %+d%n", mid, v));
        }
    }

    private void printBossDelta(StateSnap before, StateSnap after, Map<String,Integer> learnBd) {
        // Ressourcen (zeigen „nach Boss“)
        System.out.printf(" Energie: %d/%d -> %d/%d (inkl. Boss)%n", before.energyCur, before.energyMax, after.energyCur, after.energyMax);
        System.out.printf(" Stress : %d -> %d (inkl. Boss)%n", before.stress, after.stress);

        if (learnBd == null || learnBd.isEmpty()) { System.out.println(" Lernen (Boss): —"); return; }
        System.out.println(" Lernen (Boss) Breakdown:");
        learnBd.forEach((mid, v) -> System.out.printf("   • %s: %+d%n", mid, v));
    }

    private boolean yesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " ");
            String s = in.nextLine().trim().toLowerCase(Locale.ROOT);
            if (s.isEmpty()) return true;
            if (s.startsWith("j") || s.equals("y") || s.equals("yes")) return true;
            if (s.startsWith("n") || s.equals("no")) return false;
            System.out.println("Bitte 'j' oder 'n' eingeben.");
        }
    }

    private void setupNewGameGuided() {
        sub("Neues Spiel");
        String name = ask("Spielername:");
        this.player = game.createAndInitPlayer(name);

        // FoS wählen
        List<FieldOfStudy> fosList = game.getAllFieldOfStudy();
        if (fosList.isEmpty()) throw new IllegalStateException("Keine Studiengänge vorhanden.");
        for (int i = 0; i < fosList.size(); i++) {
            FieldOfStudy f = fosList.get(i);
            System.out.printf("[%d] %s (%s)%n", i + 1, f.getFieldOfStudyName(), f.getFieldOfStudyId());
        }
        int idx = askIndex(1, fosList.size(), "Studienfach wählen");
        FieldOfStudy chosen = fosList.get(idx - 1);
        if (!game.chooseFieldOfStudyById(player, chosen.getFieldOfStudyId())) {
            throw new IllegalStateException("Studienfach konnte nicht gesetzt werden.");
        }

        long seed = System.currentTimeMillis();
        this.ctx = new GameContext(player, seed);

        // Deine Semester-Module – du wählst; inkl. Areas/„Gesamt KP“
        pickSemesterModulesFlow();

        // Semester initialisieren
        semesterManager.startNewSemester(ctx, seed);

        ok("Spiel gestartet als '%s' | FoS=%s | Seed=%d".formatted(
                player.getPlayerName(), chosen.getFieldOfStudyId(), seed));
    }

    private void startLectureBlockFlowAuto(int vlIndex) {
        ctx.setRoundPhase(RoundPhaseType.LECTURE_PERIOD); // Phase darf nicht null sein
        long seed = ctx.getSemesterSeed() + (vlIndex == 1 ? 111L : 222L);
        semesterManager.startLectureBlock(ctx, seed);
        ok("Vorlesungsblock " + vlIndex + " gestartet.");
    }

    private void playPhaseManuallyUntilEnd(String label) {
        while (true) {
            TurnResult tr = manualTurnFlow(); // zeigt Hand, fragt Reihenfolge (mit Retry), Bossphase läuft am Ende mit
            if (tr != null && tr.phaseEnded()) {
                // Phase sauber schließen
                semesterManager.getTurnManager().endPhase(ctx);
                // Nur für VL-Phasen nötig (Miniboss-Status aktualisieren etc.)
                if (ctx.getRoundPhase() == RoundPhaseType.LECTURE_PERIOD
                        || ctx.getRoundPhase() == RoundPhaseType.LECTURE_FREE_PERIOD) {
                    semesterManager.endLectureBlock(ctx);
                }
                break;
            }
        }
    }

    private List<String> askExamSelectionFromSemesterModules() {
        List<String> sem = ctx.getSemesterModuleIds();
        if (sem == null || sem.isEmpty()) return List.of();

        sub("Prüfungsanmeldung");
        System.out.println("Semester-Module: " + String.join(", ", sem));
        String line = ask("Module für PRÜFUNGSANMELDUNG (Komma, leer = keine):");
        if (line.isBlank()) return List.of();

        List<String> ids = parseIds(line);
        ids.removeIf(id -> !sem.contains(id)); // nur Semester-Module erlauben
        return ids;
    }

    private StateSnap applyPlayerPreviewToBefore(StateSnap before, PreviewSum sum) {
        int eMax = before.energyMax + sum.energyMaxDelta(); // temp Max-Energie-Differenz
        // Energy current: Kosten wurden während playSelectedInOrder schon abgezogen,
        // aber für die reine Spieler-Zusammenfassung verwenden wir die deterministische Vorschau:
        int eCur = Math.max(0, before.energyCur - sum.energyCost()); // nicht unter 0
        // Stress clampen gegen Max aus 'before' (Stress-Max ändert sich nicht durch Player-Karten)
        int st   = Math.max(0, before.stress + sum.stress());

        return new StateSnap(eCur, eMax, st, before.vl, before.exam);
    }

    private void printBossTableAndSum(List<BossCard> cards) {
        if (cards == null || cards.isEmpty()) {
            System.out.println(" Bosskarten: —");
            return;
        }
        System.out.println(HAND_HDR); // gleiche Kopfzeile wiederverwenden
        for (int i = 0; i < cards.size(); i++) {
            System.out.println(rowForBossCard(i, cards.get(i)));
        }
        System.out.println(SUM_SEP);
        BossSum bsum = computeBossSumInOrder(cards);
        System.out.printf(" SUM  | %12d  | %6d | %6d | %10d | %s%n",
                bsum.learn(), bsum.stress(), bsum.energyMaxDelta(), 0, "—");
    }

    private String rowForBossCard(int index, BossCard c) {
        String lp = "", st = "", en = "";
        var effs = (c.getCardEffect() != null) ? Arrays.asList(c.getCardEffect()) : List.<Effect>of();
        for (Effect e : effs) {
            if (e == null) continue;
            String sign = opToString(e.getOperatorType());
            int val = e.getEffectValue();
            switch (e.getAffectedResourceType()) {
                case LEARN_PROGRESS -> lp = sign + val;
                case STRESS        -> st = sign + val;
                case ENERGY        -> en = sign + val;   // Boss ändert dein Max (temporär)
                default -> {}
            }
        }
        return String.format("%5d | %12s  | %6s | %6s | %10d | %s",
                index, lp, st, en, 0, safeName(c.getCardName(), c.getCardId()));
    }

    private record BossSum(long learn, int stress, int energyMaxDelta) {}

    private BossSum computeBossSumInOrder(List<BossCard> cards) {
        long lp = 0;
        int stress = 0;
        int energyMaxDelta = 0;
        for (BossCard c : cards) {
            var effs = (c.getCardEffect() != null) ? Arrays.asList(c.getCardEffect()) : List.<Effect>of();
            for (Effect e : effs) {
                if (e == null) continue;
                int v = e.getEffectValue();
                OperatorType op = (e.getOperatorType() != null) ? e.getOperatorType() : OperatorType.ADDITION;
                switch (e.getAffectedResourceType()) {
                    case LEARN_PROGRESS -> lp = applySeq(lp, op, v);
                    case STRESS        -> stress = (int)applySeq(stress, op, v);
                    case ENERGY        -> energyMaxDelta = (int)applySeq(energyMaxDelta, op, v);
                    default -> {}
                }
            }
        }
        return new BossSum(lp, stress, energyMaxDelta);
    }

    private void printModuleTable(String title, List<String> ids, Map<String,Integer> cur, Map<String,Integer> req) {
        if (ids == null || ids.isEmpty()) return;
        sub(title);
        System.out.println("moduleId | curLP | reqLP");
        for (String id : ids) {
            int c = cur.getOrDefault(id, 0);
            int r = req.getOrDefault(id, 0);
            System.out.printf("%s | %d | %d%n", id, c, r);
        }
        System.out.println();
    }

    private Map<String,Integer> applyDelta(Map<String,Integer> base, Map<String,Integer> delta) {
        Map<String,Integer> out = new LinkedHashMap<>();
        if (base != null) out.putAll(base);
        if (delta != null) {
            for (var e : delta.entrySet()) {
                out.merge(e.getKey(), e.getValue(), Integer::sum);
            }
        }
        return out;
    }

    private Map<String,Integer> buildLectureCurFromSnap(StateSnap snap, List<String> ids) {
        Map<String,Integer> cur = new LinkedHashMap<>();
        if (ids == null) return cur;
        for (String id : ids) {
            int v = (snap.vl != null) ? snap.vl.getOrDefault(id, 0) : 0;
            cur.put(id, v);
        }
        return cur;
    }

    private Map<String,Integer> buildLectureReq(List<String> ids) {
        Map<String,Integer> req = new LinkedHashMap<>();
        if (ids == null) return req;
        for (String id : ids) {
            int r = safe(() -> game.moduleGetMinibossRequiredLearning(game.getCurrentPlayerId(), id, player), 0);
            req.put(id, r);
        }
        return req;
    }

    private Map<String,Integer> buildExamCur(List<String> ids) {
        Map<String,Integer> cur = new LinkedHashMap<>();
        if (ids == null) return cur;
        for (String id : ids) {
            int[] pr = safe(() -> game.moduleProgressAndRequired(game.getCurrentPlayerId(), id, player), new int[]{0,0});
            cur.put(id, pr[0]);
        }
        return cur;
    }

    private Map<String,Integer> buildExamReq(List<String> ids) {
        Map<String,Integer> req = new LinkedHashMap<>();
        if (ids == null) return req;
        for (String id : ids) {
            int[] pr = safe(() -> game.moduleProgressAndRequired(game.getCurrentPlayerId(), id, player), new int[]{0,0});
            req.put(id, pr[1]);
        }
        return req;
    }

    private String readableChoiceGroupSummary(List<EffectChoiceGroup> groups) {
        if (groups == null || groups.isEmpty()) return "";
        List<String> parts = new ArrayList<>();
        for (EffectChoiceGroup g : groups) {
            parts.add(EffectText.summarizeChoiceGroup(g)); // nur einmal, mit korrekter %-Normalisierung
        }
        return " | ~ Choice: " + String.join(" ; ", parts);
    }
}