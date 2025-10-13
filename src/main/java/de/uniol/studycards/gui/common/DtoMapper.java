package de.uniol.studycards.gui.common;

import de.uniol.studycards.gamelogic.PhaseTransitionType;
import de.uniol.studycards.gamelogic.RoundPhaseType;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumArea;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumModuleEntry;
import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceGroup;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceOption;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.dto.*;
import de.uniol.studycards.gui.dto.enums.*;

import java.util.*;

/**
 * Central mapping utility between domain model and GUI DTOs.
 * Provides static, null-safe converters
 * Stateless (no caching or I/O); does not access the DB or services
 * except via data passed in.
 */
public final class DtoMapper {
    private DtoMapper() {}


    // ---------- Field of Study ----------
    public static List<FieldOfStudyDTO.Item> mapFieldOfStudyList(List<FieldOfStudy> fields) {
        if (fields == null) return List.of();
        ArrayList<FieldOfStudyDTO.Item> out = new ArrayList<>();
        for (FieldOfStudy f : fields) {
            out.add(new FieldOfStudyDTO.Item(f.getFieldOfStudyId(), f.getFieldOfStudyName()));
        }
        return out;
    }


    // ---------- Characteristic & Skills ----------
    public static List<CharacteristicDTO> mapCharacteristics(List<Characteristic> chars, Map<String,Integer> stars) {
        if (chars == null) return List.of();
        ArrayList<CharacteristicDTO> out = new ArrayList<>();
        for (Characteristic c : chars) {
            int s = stars.getOrDefault(c.getCharacteristicId(), 0);
            out.add(new CharacteristicDTO(
                    c.getCharacteristicId(),
                    c.getCharacteristicName(),
                    c.getCharacteristicDescription(),
                    s
            ));
        }
        return out;
    }

    public static List<CharSkillEffectLineDTO> mapTraitBonuses(
            String traitId,
            int stars,
            List<CharTraitSkillBonus> bonuses,
            List<Skill> allSkills
    ) {
        if (bonuses == null || bonuses.isEmpty()) return List.of();

        Map<String, Skill> byId = new HashMap<>();
        for (Skill s : allSkills) byId.put(s.getSkillId(), s);

        ArrayList<CharSkillEffectLineDTO> out = new ArrayList<>();
        for (CharTraitSkillBonus b : bonuses) {
            int clamped = b.clamp(stars);
            int delta = clamped * b.perStar();
            if (b.operator == OperatorType.SUBTRACTION) {
                delta = -delta;
            } else if (b.operator != OperatorType.ADDITION) {
                continue; // nur +/-
            }
            Skill sk = byId.get(b.skillId);
            String name = (sk != null ? sk.getSkillName() : b.skillId);
            out.add(new CharSkillEffectLineDTO(b.skillId, name, delta));
        }
        return out;
    }

    public static List<SkillDTO> mapSkills(List<Skill> skills) {
        if (skills == null) return List.of();
        ArrayList<SkillDTO> out = new ArrayList<>();
        for (Skill s : skills) {
            if (s == null) continue;
            out.add(new SkillDTO(
                    s.getSkillId(),
                    s.getSkillName(),
                    s.getType(),
                    s.getSkillCurrentValue(),
                    s.getSkillMaxValue()
            ));
        }
        return out;
    }

    public static Map<SkillTypeDTO, List<CharSkillEffectLineDTO>> mapSkillPreviews(
            Map<SkillType, List<GameService.SkillPreview>> grouped
    ) {
        Map<SkillTypeDTO, List<CharSkillEffectLineDTO>> out = new EnumMap<>(SkillTypeDTO.class);
        for (Map.Entry<SkillType, List<GameService.SkillPreview>> e : grouped.entrySet()) {
            SkillTypeDTO key = mapSkillType(e.getKey());
            List<CharSkillEffectLineDTO> lines = new ArrayList<>();
            for (GameService.SkillPreview sp : e.getValue()) {
                lines.add(new CharSkillEffectLineDTO(sp.skill.getSkillId(), sp.skill.getSkillName(), sp.delta));
            }
            out.put(key, lines);
        }
        return out;
    }


    // ---------- Curriculum & Modules ----------
    public static List<CurriculumAreaDTO> mapCurriculum(
            String fieldId,
            Map<String,Integer> earnedByArea,
            GameService gameService,
            String playerId
    ) {
        try {
            List<CurriculumArea> areas = gameService.getCurriculumAreas(fieldId);
            ArrayList<CurriculumAreaDTO> out = new ArrayList<>();

            for (CurriculumArea area : areas) {
                String areaId = area.getId();
                String areaName = area.getName();
                String ctId = area.getCurriculumTypeId();

                Integer min = area.getMinRequired();
                Integer max = area.getMaxRequired();
                int reqCredits = area.getRequiredCredits();

                String display;
                if (reqCredits > 0) {
                    display = reqCredits + " KP";
                } else if (min != null && max != null) {
                    display = min + "–" + max + " KP";
                } else if (min != null) {
                    display = "min " + min + " KP";
                } else if (max != null) {
                    display = "max " + max + " KP";
                } else {
                    display = "0 KP";
                }

                int requiredForTotal;
                if (reqCredits > 0) {
                    requiredForTotal = reqCredits;
                } else if (min != null) {
                    requiredForTotal = min;
                } else if (max != null) {
                    requiredForTotal = max;
                } else {
                    requiredForTotal = 0;
                }

                int earned = earnedByArea.getOrDefault(areaId, 0);

                List<ModuleItemDTO> modules = new ArrayList<>();
                for (CurriculumModuleEntry me : area.getModules()) {
                    String mid = me.getModuleId();
                    String mname = (me.getModuleName() != null) ? me.getModuleName() : mid;
                    Integer credits = me.getCredits();

                    ModuleState st = gameService.getModuleState(playerId, mid);
                    int attempts = gameService.getModuleAttemptsOrZero(playerId, mid);

                    modules.add(new ModuleItemDTO(
                            mid, mname, (credits != null ? credits : 0), attempts,
                            mapModuleState(st), areaId, areaName
                    ));
                }

                CurriculumAreaDTO dto = new CurriculumAreaDTO(areaId, areaName, ctId, earned, requiredForTotal, modules);
                dto.setRequiredDisplay(display);
                dto.setRequiredForTotal(requiredForTotal);
                dto.setMinRequired(min);
                dto.setMaxRequired(max);
                dto.setRequiredCredits((reqCredits > 0) ? reqCredits : null);

                out.add(dto);
            }
            return out;
        } catch (Exception e) {
            return List.of();
        }
    }

    public static List<String> mapModuleSkillRewards(Map<String,Integer> rewards, List<Skill> allSkills) {
        if (rewards == null || rewards.isEmpty()) return List.of();

        Map<String,String> nameById = new HashMap<>();
        for (Skill s : allSkills) nameById.put(s.getSkillId(), s.getSkillName());

        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> e : rewards.entrySet()) {
            String skillName = nameById.getOrDefault(e.getKey(), e.getKey());
            int delta = e.getValue();
            String sign = delta >= 0 ? "+" : "";
            lines.add(sign + delta + " in " + skillName);
        }
        lines.sort(String::compareTo);
        return lines;
    }

    public static ModuleStateDTO mapModuleState(ModuleState st) {
        if (st == null) return ModuleStateDTO.LOCKED;
        return switch (st) {
            case LOCKED -> ModuleStateDTO.LOCKED;
            case ENROLLED -> ModuleStateDTO.ENROLLED;
            case IN_PROGRESS -> ModuleStateDTO.IN_PROGRESS;
            case PASSED -> ModuleStateDTO.PASSED;
            case FAILED -> ModuleStateDTO.FAILED;
        };
    }


    // ---------- Cards & Effects ----------
    public static ResourceTypeDTO mapResourceType(ResourceType rt) {
        if (rt == null) return ResourceTypeDTO.UNKNOWN;
        return switch (rt) {
            case LEARN_PROGRESS -> ResourceTypeDTO.LEARN_PROGRESS;
            case STRESS -> ResourceTypeDTO.STRESS;
            case ENERGY -> ResourceTypeDTO.ENERGY;
            default -> ResourceTypeDTO.UNKNOWN;
        };
    }

    public static OperatorTypeDTO mapOperatorType(OperatorType op) {
        if (op == null) return OperatorTypeDTO.UNKNOWN;
        return switch (op) {
            case ADDITION -> OperatorTypeDTO.ADDITION;
            case SUBTRACTION -> OperatorTypeDTO.SUBTRACTION;
            case MULTIPLICATION -> OperatorTypeDTO.MULTIPLICATION;
            case DIVISION -> OperatorTypeDTO.DIVISION;
            default -> OperatorTypeDTO.UNKNOWN;
        };
    }

    public static CardDTO mapPlayerCard(PlayerCard c) {
        if (c == null) return null;
        String id = c.getCardId();
        String name = safeName(c.getCardName(), id);
        String desc = safeText(c.getCardDescription());
        int energy = Math.max(0, c.getEnergyConsumption());
        String img = "/images/cards/player_placeholder.png";

        // Sofort Effekte
        List<CardEffectLineDTO> flat = new ArrayList<>();
        flat.addAll(effectLinesFromEffects(c.getCardEffect()));

        // Choice-Gruppen
        List<ChoiceGroupDTO> groups = buildChoiceGroups(c.getChoiceGroups());

        return new CardDTO(id, name, desc, energy, img, flat, groups);
    }

    public static List<CardDTO> mapPlayerCards(List<PlayerCard> cards) {
        if (cards == null) return List.of();
        return cards.stream().map(DtoMapper::mapPlayerCard).toList();
    }

    public static CardDTO mapBossCard(BossCard c) {
        if (c == null) return null;
        String id = c.getCardId();
        String name = safeName(c.getCardName(), id);
        String desc = safeText(c.getCardDescription());
        int energy = 0;
        String img = "/images/cards/boss_placeholder.png";

        // Sofort Effekte
        List<CardEffectLineDTO> flat = new ArrayList<>();
        flat.addAll(effectLinesFromEffects(c.getCardEffect()));

        // Choice-Gruppen
        List<ChoiceGroupDTO> groups = buildChoiceGroups(c.getChoiceGroups());

        return new CardDTO(id, name, desc, energy, img, flat, groups);
    }

    public static List<CardDTO> mapBossCards(List<BossCard> cards) {
        if (cards == null) return List.of();
        return cards.stream().map(DtoMapper::mapBossCard).toList();
    }

    private static List<CardEffectLineDTO> effectLinesFromEffects(Effect[] effects) {
        if (effects == null || effects.length == 0) return List.of();
        ArrayList<CardEffectLineDTO> lines = new ArrayList<>();
        for (Effect e : effects) {
            if (e == null) continue;

            OperatorTypeDTO op = mapOperatorType(e.getOperatorType());
            ResourceTypeDTO rt = mapResourceType(e.getAffectedResourceType());
            String label = rt.getLabel();

            lines.add(new CardEffectLineDTO(rt, op, e.getEffectValue()));
        }
        return lines;
    }


    // ---------- Game ----------
    public static RoundPhaseTypeDTO mapRoundPhase(RoundPhaseType phase) {
        if (phase == null) {
            return RoundPhaseTypeDTO.UNKNOWN;
        }
        return switch (phase) {
            case LECTURE_PERIOD -> RoundPhaseTypeDTO.LECTURE_PERIOD;
            case EXAMINATION_PERIOD -> RoundPhaseTypeDTO.EXAMINATION_PERIOD;
            case LECTURE_FREE_PERIOD -> RoundPhaseTypeDTO.LECTURE_FREE_PERIOD;
            case REPEAT_EXAMINATION -> RoundPhaseTypeDTO.REPEAT_EXAMINATION;
        };
    }

    public static String toDisplayName(RoundPhaseTypeDTO phase) {
        if (phase == null) return "-";
        return switch (phase) {
            case LECTURE_PERIOD -> "Vorlesungszeit"; // TODO in i18n auslagern
            case EXAMINATION_PERIOD -> "Prüfungsphase"; // TODO in i18n auslagern
            case LECTURE_FREE_PERIOD -> "Vorlesungsfreie Zeit"; // TODO in i18n auslagern
            case REPEAT_EXAMINATION -> "Wiederholungsprüfungen"; // TODO in i18n auslagern
            case UNKNOWN -> "-";
        };
    }

    public static PhaseTransitionTypeDTO mapPhaseTransitionType(PhaseTransitionType t) {
        if (t == null) return PhaseTransitionTypeDTO.NONE;
        return switch (t) {
            case NONE -> PhaseTransitionTypeDTO.NONE;
            case LECTURE_BLOCK_CONTINUES -> PhaseTransitionTypeDTO.LECTURE_BLOCK_CONTINUES;
            case EXAM_SELECTION_REQUIRED -> PhaseTransitionTypeDTO.EXAM_SELECTION_REQUIRED;
            case RETAKE_FLOW_STARTED -> PhaseTransitionTypeDTO.RETAKE_FLOW_STARTED;
            case RETAKE_SELECTION_REQUIRED -> PhaseTransitionTypeDTO.RETAKE_SELECTION_REQUIRED;
            case REPEAT_EXAMINATION_STARTED -> PhaseTransitionTypeDTO.REPEAT_EXAMINATION_STARTED;
            case NEXT_SEMESTER_STARTED -> PhaseTransitionTypeDTO.NEXT_SEMESTER_STARTED;
        };
    }


    // ---------- Private Methods ----------
    private static String safeName(String name, String fallback) {
        return (name != null && !name.isBlank()) ? name : (fallback != null ? fallback : "Card");
    }
    private static String safeText(String s) {
        return (s != null) ? s : "";
    }
    private static SkillTypeDTO mapSkillType(SkillType st) {
        return SkillTypeDTO.valueOf(st.name());
    }

    private static List<ChoiceGroupDTO> buildChoiceGroups(
            List<EffectChoiceGroup> groups) {

        if (groups == null || groups.isEmpty()) return List.of();

        List<ChoiceGroupDTO> out = new ArrayList<>();
        for (EffectChoiceGroup g : groups) {
            List<EffectChoiceOption> opts = g.getOptions();
            if (opts == null || opts.isEmpty()) continue;

            double total = 0.0;
            for (EffectChoiceOption o : opts) total += Math.max(0.0, o.getProbability());
            if (total <= 0.0) continue;

            List<ChoiceOptionDTO> optionDtos = new ArrayList<>();
            for (EffectChoiceOption o : opts) {
                int pct = (int) Math.round((o.getProbability() <= 0.0) ? 0.0 : (o.getProbability() * 100.0 / total));
                Effect eff = o.getEffect();

                if (eff == null) {
                    optionDtos.add(ChoiceOptionDTO.noEffect(pct));
                } else {
                    ResourceTypeDTO rt = mapResourceType(eff.getAffectedResourceType());
                    OperatorTypeDTO op = mapOperatorType(eff.getOperatorType());
                    int val = eff.getEffectValue();
                    optionDtos.add(new ChoiceOptionDTO(new CardEffectLineDTO(rt, op, val), pct));
                }
            }
            out.add(new ChoiceGroupDTO("Zufall", optionDtos)); // TODO in i18n auslagern
        }
        return out;
    }


}
