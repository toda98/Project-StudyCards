package de.uniol.studycards.gui.common;

import de.uniol.studycards.datastorage.storage.CurriculumStorage;
import de.uniol.studycards.gamelogic.RoundPhaseType;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.dto.*;

import java.sql.SQLException;
import java.util.*;

public class AppFacade {
    private final GameService gameService;
    private Player runtimePlayer;

    private PlayerDTO playerDto;
    private List<String> selectedModuleIds = new ArrayList<>();

    private final Map<String, String> moduleNameCache = new HashMap<>();

    public AppFacade(GameService gameService) {
        this.gameService = gameService;
    }

    public void createPlayerFromDto(PlayerDTO dto) {
        runtimePlayer = gameService.createAndInitPlayer(dto.getName());
        dto.setId(runtimePlayer.getPlayerId());
        syncDtoFromPlayer(dto, runtimePlayer);
        this.playerDto = dto;
    }

    public boolean chooseFieldOfStudyById(PlayerDTO playerDto, String fieldId) {
        if (runtimePlayer == null) throw new IllegalStateException("Player fehlt");
        boolean ok = gameService.chooseFieldOfStudyById(runtimePlayer, fieldId);
        if (ok) {
            playerDto.setFieldOfStudyId(fieldId);   // UI-DTO spiegeln
            gameService.logPlayerSnapshot(runtimePlayer);
        }
        return ok;
    }

    public List<FieldOfStudyDTO.Item> listFieldOfStudyItems() {
        ArrayList<FieldOfStudyDTO.Item> out = new ArrayList<>();
        for (FieldOfStudy f : gameService.getAllFieldOfStudy()) {
            out.add(new FieldOfStudyDTO.Item(f.getFieldOfStudyId(), f.getFieldOfStudyName()));
        }
        return out;
    }

    public List<CharacteristicDTO> listCharacteristicsWithStars(String playerId) {
        List<CharacteristicDTO> out = new ArrayList<>();
        try {
            Map<String,Integer> stars = gameService.getCharacteristicStarsForPlayer(playerId);
            for (Characteristic c : gameService.getAllCharacteristics()) {
                int s = stars.getOrDefault(c.getCharacteristicId(), 0);
                out.add(new CharacteristicDTO(
                        c.getCharacteristicId(),
                        c.getCharacteristicName(),
                        c.getCharacteristicDescription(),
                        s
                ));
            }
        } catch (Exception ignored) {

        }
        return out;
    }

    public Map<SkillType, List<EffectLineDTO>> previewDeltasGrouped(String playerId) {
        Map<SkillType, List<EffectLineDTO>> out = new EnumMap<>(SkillType.class);
        try {
            Map<SkillType, List<GameService.SkillPreview>> grouped = gameService.previewSkillDeltasGrouped(playerId); // liefert Skill + delta
            for (Map.Entry<SkillType, List<GameService.SkillPreview>> e : grouped.entrySet()) {
                List<EffectLineDTO> lines = new ArrayList<>();
                for (GameService.SkillPreview sp : e.getValue()) {
                    String skillName = sp.skill.getSkillName();
                    lines.add(new EffectLineDTO(sp.skill.getSkillId(), skillName, sp.delta));
                }
                out.put(e.getKey(), lines);
            }
        } catch (Exception ignored) {}
        return out;
    }

    public List<EffectLineDTO> effectLinesForTrait(String traitId, String playerId) {
        List<EffectLineDTO> out = new ArrayList<>();
        try {
            Map<String, Skill> byId = new HashMap<>();
            for (Skill s : gameService.getAllSkills()) byId.put(s.getSkillId(), s);

            // aktuelle Sterne aus Cache
            int stars = gameService.getCharacteristicStarsForPlayer(playerId).getOrDefault(traitId, 0);

            for (CharTraitSkillBonus b : gameService.getBonusesForCharacteristic(traitId)) {
                int clamped = b.clamp(stars);
                int delta = clamped * b.perStar();
                if (b.operator == OperatorType.SUBTRACTION) {
                    delta = -delta;
                } else if (b.operator != OperatorType.ADDITION) {
                    continue; // nur +/-
                }
                Skill sk = byId.get(b.skillId);
                String name = (sk != null ? sk.getSkillName() : b.skillId);
                out.add(new EffectLineDTO(b.skillId, name, delta));
            }
        } catch (Exception ignored) {}
        return out;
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
        Player p = getRuntimePlayerOrNull();
        if (p == null) return List.of();
        try {
            List<Skill> skills = gameService.getSubjectSpecificSkillsForPlayer(p);
            return mapSkills(p, skills);
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<SkillDTO> listInterdisciplinarySkillsForCurrentPlayer() {
        Player p = getRuntimePlayerOrNull();
        if (p == null) return List.of();
        try {
            List<Skill> subject = gameService.getSubjectSpecificSkillsForPlayer(p);
            Set<String> subjIds = new HashSet<>();
            for (Skill s : subject) subjIds.add(s.getSkillId());

            List<Skill> all = gameService.getSkillsForPlayer(p);
            List<Skill> inter = new ArrayList<>();
            for (Skill s : all) if (!subjIds.contains(s.getSkillId())) inter.add(s);

            return mapSkills(p, inter);
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<CurriculumAreaDTO> buildCurriculumAreasWithModules() {
        Player p = getRuntimePlayerOrNull();
        if (p == null || p.getFieldOfStudy() == null) return List.of();

        String fieldId  = p.getFieldOfStudy().getFieldOfStudyId();
        String playerId = p.getPlayerId();

        try {
            // KP Anforderungen je Bereich
            List<CurriculumStorage.AreaRequirementRow> reqs = gameService.getCreditRequirementsByArea(fieldId);

            // Modulstruktur geordnet
            List<CurriculumStorage.TypeAreaModuleRow> rows = gameService.getTypeAreaModulesOrdered(fieldId);

            // Erreichte KP je Bereich
            Map<String,Integer> earnedByArea = gameService.getEarnedCreditsByArea(playerId, fieldId);

            // Module pro Bereich sammeln
            Map<String, List<ModuleItemDTO>> byArea = new LinkedHashMap<>();

            for (CurriculumStorage.TypeAreaModuleRow r : rows) {
                if (r.moduleId == null) continue;

                int credits   = (r.moduleCredits != null) ? r.moduleCredits : 0;
                ModuleState st = gameService.getModuleState(playerId, r.moduleId);
                int attempts   = gameService.getModuleAttemptsOrZero(playerId, r.moduleId);

                ModuleItemDTO dto = new ModuleItemDTO(
                        r.moduleId, r.moduleName, credits, attempts, st, r.areaId, r.areaName
                );
                byArea.computeIfAbsent(r.areaId, k -> new ArrayList<>()).add(dto);
            }

            // Bereiche in der Reihenfolge der Anforderungen zusammensetzen
            List<CurriculumAreaDTO> out = new ArrayList<>();
            for (CurriculumStorage.AreaRequirementRow req : reqs) {
                String areaId   = req.areaId;
                String areaName = req.areaName;
                String ctId     = req.curriculumTypeId;

                // required: bevorzugt requiredCredits; wenn 0, nimm maxRequired; wenn null, nimm minRequired; sonst 0
                int required = req.requiredCredits;
                if (required <= 0) {
                    if (req.maxRequired != null) required = req.maxRequired;
                    else if (req.minRequired != null) required = req.minRequired;
                    else required = 0;
                }

                int earned = earnedByArea.getOrDefault(areaId, 0);
                List<ModuleItemDTO> modules = byArea.getOrDefault(areaId, List.of());
                out.add(new CurriculumAreaDTO(areaId, areaName, ctId, earned, required, modules));
            }
            return out;

        } catch (Exception e) {
            return List.of();
        }
    }

    public List<String> listModuleSkillRewardsAsText(String moduleId) {
        try {
            Map<String,Integer> map = gameService.moduleGetSkillRewardsForModule(moduleId);
            if (map == null || map.isEmpty()) return List.of();

            // Skill-Namen auflösen
            Map<String,String> nameById = new HashMap<>();
            for (Skill s : gameService.getAllSkills()) {
                nameById.put(s.getSkillId(), s.getSkillName());
            }

            List<String> lines = new ArrayList<>();
            for (Map.Entry<String, Integer> e : map.entrySet()) {
                String skillName = nameById.getOrDefault(e.getKey(), e.getKey());
                int delta = e.getValue();
                String sign = delta >= 0 ? "+" : "";
                lines.add(sign + delta + " in " + skillName);
            }
            // stabile Reihenfolge
            lines.sort(String::compareTo);
            return lines;
        } catch (Exception e) {
            return List.of();
        }
    }


    // ---------- CardGame ----------
    public GameStatusDTO getGameStatusInfo(){
        RoundPhaseType phase = gameService.getRoundPhase();
        int turn = gameService.getCurrentTurnNumber();
        String phaseName = (phase == null) ? "-" : switch (phase) {
            case LECTURE_PERIOD -> "Vorlesungszeit";
            case EXAMINATION_PERIOD -> "Prüfungsphase";
            case LECTURE_FREE_PERIOD -> "Vorlesungsfreie Zeit";
            case REPEAT_EXAMINATION -> "Wiederholungsprüfungen";
        };
        return new GameStatusDTO(phaseName, turn);
    }

    public PlayerDTO refreshPlayerSnapshot() {
        Player p = getRuntimePlayerOrNull();
        if (p == null) return playerDto;
        syncDtoFromPlayer(playerDto, p);
        return playerDto;
    }

    public List<CardDTO> getCurrentHandCards() {
        List<de.uniol.studycards.gamelogic.domain.card.PlayerCard> hand = gameService.getCurrentHand();
        if (hand == null || hand.isEmpty()) return List.of();
        ArrayList<CardDTO> out = new ArrayList<>();
        for (var c : hand) out.add(mapPlayerCard(c));
        return out;
    }

    public SelectedCardsSummaryDTO buildSelectedCardsSummary(List<Integer> handIndices) {
        // gewählte Karten als DTOs
        List<de.uniol.studycards.gamelogic.domain.card.PlayerCard> hand = gameService.getCurrentHand();
        ArrayList<CardDTO> selected = new ArrayList<>();
        if (hand != null && handIndices != null) {
            for (int idx : handIndices) {
                if (idx >= 0 && idx < hand.size()) {
                    selected.add(mapPlayerCard(hand.get(idx)));
                }
            }
        }

        // aggregierte Effekte via Service-Preview
        var agg = gameService.previewSelectedOrder(handIndices);
        ArrayList<EffectLineDTO> lines = new ArrayList<>();
        if (agg != null) {
            if (agg.learnProgress() != 0) {
                long v = agg.learnProgress();
                lines.add(new EffectLineDTO("LEARN_PROGRESS", "Lernfortschritt", (int)Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, v))));
            }
            if (agg.stressDelta() != 0) {
                lines.add(new EffectLineDTO("STRESS", "Stress", agg.stressDelta()));
            }
            if (agg.energyMaxDelta() != 0) {
                lines.add(new EffectLineDTO("ENERGY_MAX", "Max-Energie (temporär)", agg.energyMaxDelta()));
            }
            // Energie-Kosten als Info-Zeile (delta = -cost)
            if (agg.energyCost() != 0) {
                lines.add(new EffectLineDTO("ENERGY_COST", "Energie (Kosten)", -agg.energyCost()));
            }
        }
        return new SelectedCardsSummaryDTO(selected, lines);
    }

    public List<CardDTO> getLastBossCards() {
        List<de.uniol.studycards.gamelogic.domain.card.BossCard> list = gameService.getLastBossPlayed();
        if (list == null || list.isEmpty()) return List.of();
        ArrayList<CardDTO> out = new ArrayList<>();
        for (var c : list) out.add(mapBossCard(c));
        return out;
    }

    public List<CardDTO> getActiveEventCards() {
        return List.of();
    }

    public List<ModuleProgressDTO> getLectureModuleProgress() {
        Player p = getRuntimePlayerOrNull();
        if (p == null || p.getFieldOfStudy() == null) return List.of();

        Map<String,Integer> cur = gameService.getLectureProgressSnapshot();
        Map<String,Integer> req = gameService.getLectureMinibossRequiredByModule();
        if (cur.isEmpty() && req.isEmpty()) return List.of();

        ensureModuleNameCache(p.getFieldOfStudy().getFieldOfStudyId());
        ArrayList<ModuleProgressDTO> out = new ArrayList<>();
        // Nur Semester-Module anzeigen (stabile Reihenfolge)
        for (String mid : gameService.getSemesterModuleIds()) {
            int c = cur.getOrDefault(mid, 0);
            int r = req.getOrDefault(mid, 0);
            String name = moduleNameCache.getOrDefault(mid, mid);
            out.add(new ModuleProgressDTO(mid, name, c, r));
        }
        return out;
    }

    public List<ModuleProgressDTO> getExamModuleProgress() {
        Player p = getRuntimePlayerOrNull();
        if (p == null || p.getFieldOfStudy() == null) return List.of();

        List<String> regs = gameService.listRegisteredModuleIds(runtimePlayer.getPlayerId());
        if (regs == null || regs.isEmpty()) return List.of();

        Map<String,Integer> cur = gameService.getExamCurrentProgressByModule();
        Map<String,Integer> req = gameService.getExamRequiredByModule();

        ensureModuleNameCache(p.getFieldOfStudy().getFieldOfStudyId());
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
        for (var e : bd.entrySet()) {
            out.add(new LearnBreakdownDTO(e.getKey(), e.getValue(), "Player"));
        }
        return out;
    }

    public List<LearnBreakdownDTO> getLastBossLearnBreakdown() {
        Map<String,Integer> bd = gameService.getLastBossLearnBreakdown();
        if (bd == null || bd.isEmpty()) return List.of();
        ArrayList<LearnBreakdownDTO> out = new ArrayList<>();
        for (var e : bd.entrySet()) {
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


    // ---------- Private Helper-Methods ----------
    private static void syncDtoFromPlayer(PlayerDTO dto, Player p) {
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        ResourcePlayer s = p.get(ResourceType.STRESS);
        dto.setEnergyCur(e.getCurrent()); dto.setEnergyMax(e.getMax());
        dto.setStressCur(s.getCurrent()); dto.setStressMax(s.getMax());
    }

    private List<SkillDTO> mapSkills(Player p, List<Skill> skills) {
        ArrayList<SkillDTO> out = new ArrayList<>();
        for (Skill s : skills) {
            Skill src = (p.getSkillById(s.getSkillId()) != null) ? p.getSkillById(s.getSkillId()) : s;
            out.add(new SkillDTO(
                    src.getSkillId(),
                    src.getSkillName(),
                    src.getType(),
                    src.getSkillCurrentValue(),
                    src.getSkillMaxValue()
            ));
        }
        return out;
    }

    private void ensureModuleNameCache(String fieldOfStudyId) {
        if (fieldOfStudyId == null || fieldOfStudyId.isBlank()) return;
        if (!moduleNameCache.isEmpty()) return;

        try {
            List<de.uniol.studycards.datastorage.storage.CurriculumStorage.TypeAreaModuleRow> rows =
                    gameService.getTypeAreaModulesOrdered(fieldOfStudyId);
            for (var r : rows) {
                if (r.moduleId != null && r.moduleName != null) {
                    moduleNameCache.putIfAbsent(r.moduleId, r.moduleName);
                }
            }
        } catch (Exception ignored) {}
    }

    private CardDTO mapPlayerCard(de.uniol.studycards.gamelogic.domain.card.PlayerCard c) {
        if (c == null) return null;
        String id = c.getCardId();
        String name = safeName(c.getCardName(), id);
        String desc = safeText(c.getCardDescription());
        int energy = Math.max(0, c.getEnergyConsumption());
        String img = "/images/cards/player_placeholder.png"; // Platzhalter
        List<EffectLineDTO> eff = effectLinesFromEffects(c.getCardEffect());
        return new CardDTO(id, name, desc, energy, img, eff);
    }

    private CardDTO mapBossCard(de.uniol.studycards.gamelogic.domain.card.BossCard c) {
        if (c == null) return null;
        String id = c.getCardId();
        String name = safeName(c.getCardName(), id);
        String desc = safeText(c.getCardDescription());
        int energy = 0; // Boss hat keine Kosten
        String img = "/images/cards/boss_placeholder.png"; // Platzhalter
        List<EffectLineDTO> eff = effectLinesFromEffects(c.getCardEffect());
        return new CardDTO(id, name, desc, energy, img, eff);
    }

    private List<EffectLineDTO> effectLinesFromEffects(de.uniol.studycards.gamelogic.domain.effect.Effect[] effects) {
        if (effects == null || effects.length == 0) return List.of();
        ArrayList<EffectLineDTO> lines = new ArrayList<>();
        for (var e : effects) {
            if (e == null) continue;
            int v = e.getEffectValue();
            de.uniol.studycards.gamelogic.common.OperatorType op =
                    (e.getOperatorType() != null) ? e.getOperatorType() : de.uniol.studycards.gamelogic.common.OperatorType.ADDITION;

            int signed = switch (op) {
                case ADDITION ->  v;
                case SUBTRACTION -> -v;
                case MULTIPLICATION -> v;  // für Anzeige behalten wir Rohwert
                case DIVISION -> v == 0 ? 0 : v; // Darstellung: "/ v"
                default -> v;
            };

            String label;
            String id;

            switch (e.getAffectedResourceType()) {
                case LEARN_PROGRESS -> { id = "LEARN_PROGRESS"; label = "Lernfortschritt"; }
                case STRESS        -> { id = "STRESS";         label = "Stress"; }
                case ENERGY        -> { id = "ENERGY_MAX";     label = "Max-Energie (temporär)"; }
                default -> {
                    // Unbekannte/irrelevante Ressourcen überspringen oder generisch ausgeben
                    id = String.valueOf(e.getAffectedResourceType());
                    label = id;
                }
            }

            lines.add(new EffectLineDTO(id, label, signed));
        }
        return lines;
    }

    private static String safeName(String name, String fallback) {
        return (name != null && !name.isBlank()) ? name : (fallback != null ? fallback : "Card");
    }
    private static String safeText(String s) {
        return (s != null) ? s : "";
    }


    // ---------- Getter & Setter ----------
    public Player getRuntimePlayerOrNull() {
        return runtimePlayer;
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
    public ModuleState getModuleState(String moduleId) {
        Player p = getRuntimePlayerOrNull();
        if (p == null) return ModuleState.LOCKED;
        return gameService.getModuleState(p.getPlayerId(), moduleId);
    }
}
