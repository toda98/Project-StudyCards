package de.uniol.studycards.gui.common;

import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.common.i18n.I18nService;
import de.uniol.studycards.gui.common.i18n.I18nJsonLoader;
import de.uniol.studycards.gui.dto.*;
import de.uniol.studycards.gui.dto.enums.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Bridge between the domain {@link GameService} and the GUI.
 * Uses {@link DtoMapper} to translate domain objects into DTOs,
 * exposes DTO-based queries/commands for presenters, and keeps UI code free of game logic/DB access.
 * Also provides light UI caching and small coordination hooks (e.g., resume callbacks).
 */
public class AppFacade {
    private final I18nService i18n;

    private final GameService gameService;

    private PlayerDTO playerDto;
    private List<String> selectedModuleIds = new ArrayList<>();

    private final Map<String, String> moduleNameCache = new HashMap<>();

    private List<CardDTO> cachedUnplayedForSelection = new ArrayList<>();
    private List<CardDTO> cachedLastBossCards = new ArrayList<>();

    private Runnable cardGameResumeHook;
    private Runnable cardSelectionResumeHook;

    private PhaseTransitionTypeDTO lastTransitionType = PhaseTransitionTypeDTO.NONE;

    public AppFacade(GameService gameService) {
        I18nJsonLoader loader = new I18nJsonLoader();
        this.i18n = new I18nService(loader::load, this::findDbI18nText);
        this.gameService = gameService;

        // Default Sprache beim Start
        i18n.setLocale(Locale.GERMAN);
    }

    public I18nService i18n() { return i18n; }


    // ---------- Player Creation ----------
    public void createPlayerFromDto(PlayerDTO dto) {
        if (dto == null) throw new IllegalArgumentException("PlayerDTO darf nicht null sein.");
        long seed = System.currentTimeMillis();
        String playerId = gameService.createAndStartNewSession(dto.getName(), seed);
        dto.setId(playerId);
        this.playerDto = dto;
        refreshPlayerSnapshot();
    }


    // ---------- Field of Study ----------
    public boolean chooseFieldOfStudyById(PlayerDTO playerDto, String fieldId) {
        boolean ok = gameService.chooseFieldOfStudyById(fieldId);
        if (ok && playerDto != null) {
            playerDto.setFieldOfStudyId(fieldId);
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
            return DtoMapper.mapSkillPreviews(gameService.previewSkillDeltasGrouped(playerId));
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
        try {
            return gameService.finalizeCharacteristicsAndApply(playerId);
        } catch (Exception e) {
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
            Map<String, Integer> earnedByArea = gameService.getEarnedCreditsByArea(playerId, fieldId);
            return DtoMapper.mapCurriculum(fieldId, earnedByArea, gameService, playerId);
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<String> listModuleSkillRewardsAsText(String moduleId) {
        try {
            Map<String, Integer> rewards = gameService.moduleGetSkillRewardsForModule(moduleId);
            return DtoMapper.mapModuleSkillRewards(rewards, gameService.getAllSkills());
        } catch (Exception e) {
            return List.of();
        }
    }


    // ---------- ProgressOverView ----------
    public void startSemesterWithSelectedModules(long seed) {
        if (selectedModuleIds == null || selectedModuleIds.isEmpty())
            throw new IllegalStateException("Keine Module ausgewählt");

        cachedUnplayedForSelection = new ArrayList<>();
        cachedLastBossCards = new ArrayList<>();

        gameService.enrollModulesForSemester(selectedModuleIds);

        // Vorlesungsblock starten und erste Runde beginnen
        gameService.startLectureBlock(1);
        gameService.beginTurn();

        refreshPlayerSnapshot();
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
        if (playerDto != null) {
            playerDto.setEnergyCur(gameService.getEnergyCur());
            playerDto.setEnergyMax(gameService.getEnergyMax());
            playerDto.setStressCur(gameService.getStressCur());
            playerDto.setStressMax(gameService.getStressMax());
            String fosId = gameService.getCurrentFieldOfStudyId();
            if (fosId != null && (playerDto.getFieldOfStudyId() == null || !fosId.equals(playerDto.getFieldOfStudyId()))) {
                playerDto.setFieldOfStudyId(fosId);
            }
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
                int lp = (int) agg.learnProgress();
                if (lp != 0) {
                    OperatorTypeDTO op = (lp >= 0) ? OperatorTypeDTO.ADDITION : OperatorTypeDTO.SUBTRACTION;
                    lines.add(new CardEffectLineDTO(ResourceTypeDTO.LEARN_PROGRESS, op, Math.abs(lp)));
                }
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
        refreshPlayerSnapshot();
    }

    public void beginNextTurn() {
        gameService.beginTurn();
        refreshPlayerSnapshot();
    }

    public List<CardDTO> getLastUnplayedHand() {
        return new ArrayList<>(DtoMapper.mapPlayerCards(gameService.getLastUnplayedPlayerCards()));
    }

    public boolean shouldGoToCardSelection() {
        return !getLastUnplayedHand().isEmpty();
    }

    public void processCardSelection(List<Integer> keepIndices) {
        if (gameService.getRoundPhase() == null) {
            cachedUnplayedForSelection = new ArrayList<>();
            cachedLastBossCards = new ArrayList<>();
            return;
        }

        endTurnWithKeep(keepIndices);
        cachedLastBossCards = new ArrayList<>(getLastBossCards());
        beginNextTurn();
    }

    public void stageUnplayedFromCurrentHand(List<Integer> selectedIndices) {
        List<CardDTO> hand = getCurrentHandCards();
        if (hand == null || hand.isEmpty()) {
            cachedUnplayedForSelection = new ArrayList<>();
            return;
        }
        Set<Integer> sel = new HashSet<>();
        if (selectedIndices != null) sel.addAll(selectedIndices);

        List<CardDTO> unplayed = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (!sel.contains(i)) {
                unplayed.add(hand.get(i));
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

    public PhaseTransitionTypeDTO checkAndMaybeAdvancePhase() {
        PhaseTransitionTypeDTO t = DtoMapper.mapPhaseTransitionType(gameService.checkAndAdvancePhase());
        RoundPhaseTypeDTO phaseDto = DtoMapper.mapRoundPhase(gameService.getRoundPhase());
        this.lastTransitionType = t;
        System.out.println("[AppFacade] PhaseTransitionTypeDTO = " + t + " | Aktuelle Phase = " + phaseDto);
        return t;
    }

    public void skipRetakeAndAdvanceSemester() {
        gameService.skipRetakeAndAdvanceSemester();

        cachedUnplayedForSelection = new ArrayList<>();
        cachedLastBossCards = new ArrayList<>();
    }

    public void startRetakeFlowWithFailedModules(List<String> failedModules) {
        gameService.startRetakeFlowWithFailedModules(failedModules);
        gameService.beginTurn(); // VL-freie Phase sofort starten
    }

    public boolean hasFailedModules() {
        return gameService.hasFailedModules();
    }

    public boolean tryFinalizeAndSkipKeepIfDone() {
        if (gameService.getRoundPhase() == null) return false;
        return gameService.finalizePlayerActionAndMaybeSkipKeep();
    }


    // ---------- ExamSelection ----------
    public boolean hasRetakeCandidates() {
        String pid = getCurrentPlayerIdOrNull();
        if (pid == null) return false;
        return !gameService.getRetakeCandidateModuleIds(pid).isEmpty();
    }

    public List<ModuleItemDTO> listRetakeCandidateModuleItems() {
        if (!hasPlayerAndField()) return List.of();

        String pid = getCurrentPlayerIdOrNull();
        if (pid == null) return List.of();

        List<String> candidateIds = gameService.getRetakeCandidateModuleIds(pid);
        if (candidateIds == null || candidateIds.isEmpty()) return List.of();

        List<CurriculumAreaDTO> areas = buildCurriculumAreasWithModules();
        Map<String, ModuleItemDTO> byId = areas.stream()
                .flatMap(a -> a.getModules().stream())
                .collect(Collectors.toMap(
                        ModuleItemDTO::getModuleId,
                        m -> m,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));

        List<ModuleItemDTO> result = new ArrayList<>();
        for (String mid : candidateIds) {
            ModuleItemDTO mi = byId.get(mid);
            if (mi != null) {
                result.add(mi);
            }
        }
        return result;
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
    private Optional<String> findDbI18nText(String key, Locale locale) {
        // später mit GameService/I18nStorage, sobald DB genutzt wird
        // return gameService.findI18nMessage(key, locale.getLanguage());
        return Optional.empty();
    }

    private void ensureModuleNameCache(String fieldOfStudyId) {
        if (fieldOfStudyId == null || fieldOfStudyId.isBlank()) return;
        if (!moduleNameCache.isEmpty()) return;

        try {
            Map<String,String> names = gameService.getModuleNameMapForField(fieldOfStudyId);
            moduleNameCache.putAll(names);
        } catch (Exception ignored) {}
    }
    private List<SkillDTO> listSkillsFiltered(boolean excludeSubjectSpecific) {
        try {
            List<SkillDTO> all = DtoMapper.mapSkills(gameService.getSkillsForCurrentPlayer());
            if (!excludeSubjectSpecific) {
                return DtoMapper.mapSkills(gameService.getSubjectSpecificSkillsForCurrentPlayer());
            }
            // IDs der fachspezifischen bestimmen
            List<String> subjectIds = DtoMapper.mapSkills(gameService.getSubjectSpecificSkillsForCurrentPlayer())
                    .stream().map(SkillDTO::getId).toList();

            // alles außer fachspezifische zurückgeben
            return all.stream()
                    .filter(s -> !subjectIds.contains(s.getId()))
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }


    // ---------- Getter & Setter ----------
    public boolean hasPlayerAndField() {
        String fosId = gameService.getCurrentFieldOfStudyId();
        return gameService.getCurrentPlayerId() != null
                && fosId != null && !fosId.isBlank();
    }
    public String getCurrentPlayerIdOrNull() {
        return gameService.getCurrentPlayerId();
    }
    public String getCurrentFieldOfStudyIdOrNull() {
        return gameService.getCurrentFieldOfStudyId();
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
    public List<CardDTO> getUnplayedHandCachedFirst() {
        if (cachedUnplayedForSelection != null && !cachedUnplayedForSelection.isEmpty()) {
            List<CardDTO> out = new ArrayList<>(cachedUnplayedForSelection);
            cachedUnplayedForSelection = new ArrayList<>();
            return out;
        }
        return getLastUnplayedHand();
    }
    public PhaseTransitionTypeDTO getLastPhaseTransitionType() {
        return lastTransitionType;
    }
}
