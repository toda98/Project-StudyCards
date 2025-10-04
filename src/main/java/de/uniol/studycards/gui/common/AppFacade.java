package de.uniol.studycards.gui.common;

import de.uniol.studycards.datastorage.storage.CurriculumStorage;
import de.uniol.studycards.gamelogic.PhaseTransitionType;
import de.uniol.studycards.gamelogic.RoundPhaseType;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.dto.*;
import de.uniol.studycards.gui.dto.enums.*;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public class AppFacade {
    private final GameService gameService;
    private Player runtimePlayer;

    private PlayerDTO playerDto;
    private List<String> selectedModuleIds = new ArrayList<>();

    private final Map<String, String> moduleNameCache = new HashMap<>();

    private List<CardDTO> cachedUnplayedForSelection = new ArrayList<>();
    private List<CardDTO> cachedLastBossCards = new ArrayList<>();

    private Runnable cardGameResumeHook;
    private Runnable cardSelectionResumeHook;

    public AppFacade(GameService gameService) {
        this.gameService = gameService;
    }

    // ---------- Player Creation ----------
    public void initializeNewSession(long seed) {
        if (runtimePlayer == null)
            throw new IllegalStateException("Player fehlt – Session kann nicht gestartet werden.");

        gameService.initializeNewSession(runtimePlayer, seed);
    }

    public void createPlayerFromDto(PlayerDTO dto) {
        runtimePlayer = gameService.createAndInitPlayer(dto.getName());
        dto.setId(runtimePlayer.getPlayerId());
        DtoMapper.syncDtoFromPlayer(dto, runtimePlayer);
        this.playerDto = dto;

        long seed = System.currentTimeMillis();
        initializeNewSession(seed);
    }


    // ---------- Field of Study ----------
    public boolean chooseFieldOfStudyById(PlayerDTO playerDto, String fieldId) {
        if (runtimePlayer == null) throw new IllegalStateException("Player fehlt");
        boolean ok = gameService.chooseFieldOfStudyById(runtimePlayer, fieldId);
        if (ok) {
            playerDto.setFieldOfStudyId(fieldId);   // UI-DTO spiegeln
        }
        return ok;
    }
    public List<FieldOfStudyDTO.Item> listFieldOfStudyItems() {
        return DtoMapper.mapFieldOfStudyList(gameService.getAllFieldOfStudy());
    }


    // ---------- CharacteristicRating & Skills ----------
    public List<CharacteristicDTO> listCharacteristicsWithStars(String playerId) {
        try {
            Map<String,Integer> stars = gameService.getCharacteristicStarsForPlayer(playerId);
            return DtoMapper.mapCharacteristics(gameService.getAllCharacteristics(), stars);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    public Map<SkillTypeDTO, List<CharSkillEffectLineDTO>> previewDeltasGrouped(String playerId) {
        try {
            var grouped = gameService.previewSkillDeltasGrouped(playerId);
            return DtoMapper.mapSkillPreviews(grouped);
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    public List<CharSkillEffectLineDTO> effectLinesForTrait(String traitId, String playerId) {
        try {
            int stars = gameService.getCharacteristicStarsForPlayer(playerId).getOrDefault(traitId, 0);
            return DtoMapper.mapTraitBonuses(
                    traitId,
                    stars,
                    gameService.getBonusesForCharacteristic(traitId),
                    gameService.getAllSkills()
            );
        } catch (Exception ignored) {
            return List.of();
        }
    }

    public Map<String,Integer> finalizeCharacteristics(String playerId) {
        if (runtimePlayer == null) throw new IllegalStateException("Player fehlt");
        try {
            return gameService.finalizeCharacteristicsAndApply(playerId, runtimePlayer);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<SkillDTO> listSubjectSkillsForCurrentPlayer() {
        return listSkillsFiltered(false);
    }

    public List<SkillDTO> listInterdisciplinarySkillsForCurrentPlayer() {
        return listSkillsFiltered(true);
    }


    // ---------- Curriculum & Modules ----------
    public List<CurriculumAreaDTO> buildCurriculumAreasWithModules() {
        if (!hasPlayerAndField()) return List.of();

        String fieldId  = getCurrentFieldOfStudyIdOrNull();
        String playerId = getCurrentPlayerIdOrNull();

        try {
            var reqs = gameService.getCreditRequirementsByArea(fieldId);
            var rows = gameService.getTypeAreaModulesOrdered(fieldId);
            var earnedByArea = gameService.getEarnedCreditsByArea(playerId, fieldId);
            return DtoMapper.mapCurriculum(reqs, rows, earnedByArea, gameService, playerId);
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<String> listModuleSkillRewardsAsText(String moduleId) {
        try {
            var rewards = gameService.moduleGetSkillRewardsForModule(moduleId);
            return DtoMapper.mapModuleSkillRewards(rewards, gameService.getAllSkills());
        } catch (Exception e) {
            return List.of();
        }
    }


    // ---------- ProgressOverView ----------
    public void startSemesterWithSelectedModules(long seed) {
        if (runtimePlayer == null) throw new IllegalStateException("Player fehlt");
        if (selectedModuleIds == null || selectedModuleIds.isEmpty())
            throw new IllegalStateException("Keine Module ausgewählt");

        // Module offiziell einschreiben (ModuleService)
        String pid = runtimePlayer.getPlayerId();
        gameService.enrollModulesForSemester(pid, selectedModuleIds, runtimePlayer);

        // Vorlesungsblock starten und erste Runde beginnen
        gameService.startLectureBlock(1);
        gameService.beginTurn();

        // UI-DTO refresh
        if (playerDto != null) DtoMapper.syncDtoFromPlayer(playerDto, runtimePlayer);
    }

    public List<ModuleItemDTO> listSelectedModuleItems() {
        if (!hasPlayerAndField()) return List.of();

        List<CurriculumAreaDTO> areas = buildCurriculumAreasWithModules();
        Map<String, ModuleItemDTO> moduleById = areas.stream()
                .flatMap(a -> a.getModules().stream())
                .collect(Collectors.toMap(ModuleItemDTO::getModuleId, x -> x, (a, b) -> a, LinkedHashMap::new));

        List<String> selectedIds = getSelectedModuleIds();
        List<ModuleItemDTO> result = new ArrayList<>();
        for (String mid : selectedIds) {
            ModuleItemDTO mi = moduleById.get(mid);
            if (mi != null) result.add(mi);
        }
        return result;
    }


    // ---------- CardGame ----------
    public GameStatusDTO getGameStatusInfo() {
        RoundPhaseTypeDTO phaseDto = DtoMapper.mapRoundPhase(gameService.getRoundPhase());
        int semester = gameService.getCurrentSemester();
        int turn = gameService.getCurrentTurnNumber();
        int lectureNumber = gameService.getLectureBlockIndex();

        return new GameStatusDTO(phaseDto, semester, turn, lectureNumber);
    }

    public PlayerDTO refreshPlayerSnapshot() {
        if (playerDto != null && runtimePlayer != null) {
            DtoMapper.syncDtoFromPlayer(playerDto, runtimePlayer);
        }
        return playerDto;
    }

    public List<CardDTO> getCurrentHandCards() {
        return DtoMapper.mapPlayerCards(gameService.getCurrentHand());
    }

    public SelectedCardsSummaryDTO buildSelectedCardsSummary(List<Integer> handIndices) {
        List<CardDTO> hand = getCurrentHandCards();
        ArrayList<CardDTO> selected = new ArrayList<>();
        if (hand != null && handIndices != null) {
            for (int idx : handIndices) {
                if (idx >= 0 && idx < hand.size()) {
                    selected.add(hand.get(idx));
                }
            }
        }

        GameService.AggregatedPreview agg = gameService.previewSelectedOrder(handIndices);
        ArrayList<CardEffectLineDTO> lines = new ArrayList<>();
        if (agg != null) {
            if (agg.learnProgress() != 0) {
                lines.add(new CardEffectLineDTO(ResourceTypeDTO.LEARN_PROGRESS, OperatorTypeDTO.ADDITION, (int) agg.learnProgress()));
            }
            if (agg.stressDelta() != 0) {
                OperatorTypeDTO op = (agg.stressDelta() >= 0)
                        ? OperatorTypeDTO.ADDITION
                        : OperatorTypeDTO.SUBTRACTION;
                lines.add(new CardEffectLineDTO(ResourceTypeDTO.STRESS, op, Math.abs(agg.stressDelta())));
            }
            if (agg.energyMaxDelta() != 0) {
                OperatorTypeDTO op = (agg.energyMaxDelta() >= 0)
                        ? OperatorTypeDTO.ADDITION
                        : OperatorTypeDTO.SUBTRACTION;
                lines.add(new CardEffectLineDTO(ResourceTypeDTO.ENERGY, op, Math.abs(agg.energyMaxDelta())));
            }
            if (agg.energyCost() != 0) {
                lines.add(new CardEffectLineDTO(ResourceTypeDTO.ENERGY_COST, OperatorTypeDTO.SUBTRACTION, agg.energyCost()));
            }
        }
        return new SelectedCardsSummaryDTO(selected, lines);
    }

    public List<CardDTO> getLastBossCards() {
        return DtoMapper.mapBossCards(gameService.getLastBossPlayed());
    }

    public List<CardDTO> getLastBossCardsCachedFirst() {
        if (cachedLastBossCards != null && !cachedLastBossCards.isEmpty()) {
            List<CardDTO> out = new ArrayList<>(cachedLastBossCards);
            cachedLastBossCards = new ArrayList<>();
            return out;
        }
        return getLastBossCards();
    }

    public List<CardDTO> getActiveEventCards() {
        return List.of();
    }

    public List<ModuleProgressDTO> getLectureModuleProgress() {
        if (!hasPlayerAndField()) return List.of();

        Map<String,Integer> cur = gameService.getLectureProgressSnapshot();
        Map<String,Integer> req = gameService.getLectureMinibossRequiredByModule();
        if (cur.isEmpty() && req.isEmpty()) return List.of();

        ensureModuleNameCache(getCurrentFieldOfStudyIdOrNull());
        ArrayList<ModuleProgressDTO> out = new ArrayList<>();
        for (String mid : gameService.getSemesterModuleIds()) {
            int c = cur.getOrDefault(mid, 0);
            int r = req.getOrDefault(mid, 0);
            String name = moduleNameCache.getOrDefault(mid, mid);
            out.add(new ModuleProgressDTO(mid, name, c, r));
        }
        return out;
    }

    public List<ModuleProgressDTO> getExamModuleProgress() {
        if (!hasPlayerAndField()) return List.of();

        String playerId = getCurrentPlayerIdOrNull();
        List<String> regs = gameService.listRegisteredModuleIds(playerId);
        if (regs == null || regs.isEmpty()) return List.of();

        Map<String,Integer> cur = gameService.getExamCurrentProgressByModule();
        Map<String,Integer> req = gameService.getExamRequiredByModule();

        ensureModuleNameCache(getCurrentFieldOfStudyIdOrNull());
        ArrayList<ModuleProgressDTO> out = new ArrayList<>();
        for (String mid : regs) {
            int c = cur.getOrDefault(mid, 0);
            int r = req.getOrDefault(mid, 0);
            String name = moduleNameCache.getOrDefault(mid, mid);
            out.add(new ModuleProgressDTO(mid, name, c, r));
        }
        return out;
    }

    public List<LearnBreakdownDTO> getLastPlayerLearnBreakdown() {
        Map<String,Integer> bd = gameService.getLastPlayerLearnBreakdown();
        if (bd == null || bd.isEmpty()) return List.of();
        ArrayList<LearnBreakdownDTO> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : bd.entrySet()) {
            out.add(new LearnBreakdownDTO(e.getKey(), e.getValue(), "Player"));
        }
        return out;
    }

    public List<LearnBreakdownDTO> getLastBossLearnBreakdown() {
        Map<String,Integer> bd = gameService.getLastBossLearnBreakdown();
        if (bd == null || bd.isEmpty()) return List.of();
        ArrayList<LearnBreakdownDTO> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : bd.entrySet()) {
            out.add(new LearnBreakdownDTO(e.getKey(), e.getValue(), "Boss"));
        }
        return out;
    }

    public List<String> getLastPlayerChoiceNotes() {
        List<String> notes = gameService.getLastPlayerChoiceNotes();
        return (notes == null) ? List.of() : notes;
    }

    public List<String> getLastBossChoiceNotes() {
        List<String> notes = gameService.getLastBossChoiceNotes();
        return (notes == null) ? List.of() : notes;
    }

    public boolean tryPlaySelectedInOrder(List<Integer> handIndices) {
        return gameService.tryPlaySelectedInOrder(handIndices);
    }

    public void endTurnWithKeep(List<Integer> keepIndicesFromUnplayed) {
        gameService.endTurnWithKeep(keepIndicesFromUnplayed);
        if (playerDto != null && runtimePlayer != null) {
            DtoMapper.syncDtoFromPlayer(playerDto, runtimePlayer);
        }
    }

    public void beginNextTurn() {
        gameService.beginTurn();
        if (playerDto != null && runtimePlayer != null) {
            DtoMapper.syncDtoFromPlayer(playerDto, runtimePlayer);
        }
    }

    public List<CardDTO> getLastUnplayedHand() {
        var list = gameService.getLastUnplayedPlayerCards();
        if (list == null || list.isEmpty()) return List.of();
        ArrayList<CardDTO> out = new ArrayList<>();
        for (var c : list) out.add(DtoMapper.mapPlayerCard(c));
        return out;
    }

    public boolean shouldGoToCardSelection() {
        return !getLastUnplayedHand().isEmpty();
    }

    public void processCardSelection(List<Integer> keepIndices) {
        endTurnWithKeep(keepIndices);
        cachedLastBossCards = new ArrayList<>(getLastBossCards());
        beginNextTurn();
    }

    public void stageUnplayedFromCurrentHand(List<Integer> selectedIndices) {
        // Domain-Hand direkt aus der GameLogic (stabil vor Mutationen)
        var hand = gameService.getCurrentHand(); // List<PlayerCard>
        if (hand == null || hand.isEmpty()) {
            cachedUnplayedForSelection = new ArrayList<>();
            return;
        }
        Set<Integer> sel = new HashSet<>();
        if (selectedIndices != null) sel.addAll(selectedIndices);

        List<CardDTO> unplayed = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (!sel.contains(i)) {
                unplayed.add(DtoMapper.mapPlayerCard(hand.get(i)));
            }
        }
        // IMMER modifizierbar halten
        cachedUnplayedForSelection = new ArrayList<>(unplayed);
    }

    public void beginExamPhase() {
        gameService.beginExamPhase();
        gameService.beginTurn();
    }

    public void registerExams(List<String> moduleIds) {
        gameService.registerExams(moduleIds);
    }

    public PhaseTransitionType checkAndMaybeAdvancePhase() {
        PhaseTransitionType t = gameService.checkAndAdvancePhase();
        System.out.println("[AppFacade] PhaseTransitionType = " + t + " | Aktuelle Phase = " + gameService.getRoundPhase());
        return t;
    }

    public void skipRetakeAndAdvanceSemester() {
        gameService.skipRetakeAndAdvanceSemester();
        gameService.beginTurn(); // neue VL-Phase starten
    }

    public void startRetakeFlowWithFailedModules(List<String> failedModules) {
        gameService.startRetakeFlowWithFailedModules(failedModules);
        gameService.beginTurn(); // VL-freie Phase sofort starten
    }


    // ---------- Register & Notify ----------
    public void registerCardGameResumeHook(Runnable hook) {
        this.cardGameResumeHook = hook;
    }

    public void notifyCardGameResumeRequested() {
        if (this.cardGameResumeHook != null) {
            this.cardGameResumeHook.run();
        }
    }

    public void registerCardSelectionResumeHook(Runnable hook) {
        this.cardSelectionResumeHook = hook;
    }

    public void notifyCardSelectionResumeRequested() {
        if (this.cardSelectionResumeHook != null) {
            this.cardSelectionResumeHook.run();
        }
    }


    // ---------- Private Helper-Methods ----------
    private void ensureModuleNameCache(String fieldOfStudyId) {
        if (fieldOfStudyId == null || fieldOfStudyId.isBlank()) return;
        if (!moduleNameCache.isEmpty()) return;

        try {
            List<CurriculumStorage.TypeAreaModuleRow> rows =
                    gameService.getTypeAreaModulesOrdered(fieldOfStudyId);
            for (var r : rows) {
                if (r.moduleId != null && r.moduleName != null) {
                    moduleNameCache.putIfAbsent(r.moduleId, r.moduleName);
                }
            }
        } catch (Exception ignored) {}
    }
    private List<SkillDTO> listSkillsFiltered(boolean excludeSubjectSpecific) {
        if (runtimePlayer == null) return List.of();
        try {
            // alle Skills für den Player holen und in DTOs umwandeln
            List<SkillDTO> all = DtoMapper.mapSkills(runtimePlayer,
                    gameService.getSkillsForPlayer(runtimePlayer));

            if (!excludeSubjectSpecific) {
                // nur fachspezifische zurückgeben
                return DtoMapper.mapSkills(runtimePlayer,
                        gameService.getSubjectSpecificSkillsForPlayer(runtimePlayer));
            }

            // fachspezifische IDs bestimmen
            List<SkillDTO> subject = DtoMapper.mapSkills(runtimePlayer,
                    gameService.getSubjectSpecificSkillsForPlayer(runtimePlayer));
            List<String> subjectIds = subject.stream().map(SkillDTO::getId).toList();

            // alles außer fachspezifische zurückgeben
            return all.stream()
                    .filter(s -> !subjectIds.contains(s.getId()))
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }


    // ---------- Getter & Setter ----------
    public boolean hasPlayer() {
        return this.runtimePlayer != null;
    }
    public boolean hasPlayerAndField() {
        return this.runtimePlayer != null
                && this.runtimePlayer.getFieldOfStudy() != null
                && this.runtimePlayer.getFieldOfStudy().getFieldOfStudyId() != null
                && !this.runtimePlayer.getFieldOfStudy().getFieldOfStudyId().isBlank();
    }
    public String getCurrentPlayerIdOrNull() {
        return (this.runtimePlayer != null ? this.runtimePlayer.getPlayerId() : null);
    }
    public String getCurrentFieldOfStudyIdOrNull() {
        if (this.runtimePlayer == null || this.runtimePlayer.getFieldOfStudy() == null) return null;
        return this.runtimePlayer.getFieldOfStudy().getFieldOfStudyId();
    }
    public PlayerDTO getPlayerDtoOrNull() { return playerDto; }
    public void setCharacteristicStars(String playerId, String traitId, int stars) {
        gameService.setCharacteristicStarsInCache(playerId, traitId, stars);
    }
    public void setSelectedModuleIds(List<String> moduleIds) {
        this.selectedModuleIds = (moduleIds == null) ? new ArrayList<>() : new ArrayList<>(moduleIds);
    }
    public List<String> getSelectedModuleIds() {
        return Collections.unmodifiableList(selectedModuleIds);
    }
    public ModuleStateDTO getModuleState(String moduleId) {
        String playerId = getCurrentPlayerIdOrNull();
        if (playerId == null) return ModuleStateDTO.LOCKED;
        return DtoMapper.mapModuleState(gameService.getModuleState(playerId, moduleId));
    }
    public List<CardDTO> getUnplayedHandCachedFirst() {
        if (cachedUnplayedForSelection != null && !cachedUnplayedForSelection.isEmpty()) {
            List<CardDTO> out = new ArrayList<>(cachedUnplayedForSelection);
            cachedUnplayedForSelection = new ArrayList<>();
            return out;
        }
        return getLastUnplayedHand();
    }


    // Not used, save to delete
    public void evaluateAllRegisteredExams() {
        gameService.evaluateAllRegisteredExams();
    }
    public boolean areAllSemesterModulesPrepared() {
        return gameService.areAllSemesterModulesPrepared();
    }
    public void startLectureFreeBlock(List<String> failedModules) {
        gameService.startLectureFreeBlock(failedModules);
        gameService.beginTurn();
    }
    public void beginRepeatExamPhase(List<String> failedModules) {
        gameService.beginRepeatExamPhase(failedModules);
        gameService.beginTurn();
    }
    public boolean hasFailedModules() {
        return gameService.hasFailedModules();
    }
    public void resetLectureProgress() {
        gameService.resetLectureProgress();
    }
    public void startLectureBlock(int index) {
        gameService.startLectureBlock(index);
    }

}
