package de.uniol.studycards.gui.common;

import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.dto.FieldOfStudyDTO;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.dto.SkillDTO;
import de.uniol.studycards.gui.shared.GuiState;

import java.util.*;

public class AppFacade {
    private final GameService gameService;
    private Player runtimePlayer;

    public AppFacade(GameService gameService) {
        this.gameService = gameService;
    }

    public void createPlayerFromDto(PlayerDTO dto, GuiState state) {
        runtimePlayer = gameService.createAndInitPlayer(dto.getName());
        dto.setId(runtimePlayer.getPlayerId());
        syncDtoFromPlayer(dto, runtimePlayer);
        state.setPlayer(dto);
    }

    /** Accepts selection, sets FieldOfStudy in the domain player context, and updates PlayerDTO. */
    public boolean chooseFieldOfStudyById(PlayerDTO playerDto, String fieldId) {
        if (runtimePlayer == null) throw new IllegalStateException("Player fehlt");
        boolean ok = gameService.chooseFieldOfStudyById(runtimePlayer, fieldId);
        if (ok) {
            playerDto.setFieldOfStudyId(fieldId);
            gameService.logPlayerSnapshot(runtimePlayer);
        }
        return ok;
    }

    public List<FieldOfStudyDTO.Item> listFieldOfStudyItems() {
        var out = new ArrayList<FieldOfStudyDTO.Item>();
        for (var f : gameService.getAllFieldOfStudy()) {
            out.add(new FieldOfStudyDTO.Item(f.getFieldOfStudyId(), f.getFieldOfStudyName()));
        }
        return out;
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

    /* ----- Private Helper-Methods ----- */
    private static void syncDtoFromPlayer(PlayerDTO dto, Player p) {
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        ResourcePlayer s = p.get(ResourceType.STRESS);
        dto.setEnergyCur(e.getCurrent()); dto.setEnergyMax(e.getMax());
        dto.setStressCur(s.getCurrent()); dto.setStressMax(s.getMax());
    }

    private List<SkillDTO> mapSkills(Player p, List<Skill> skills) {
        var out = new ArrayList<SkillDTO>();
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

    /* ----- Getter & Setter ----- */
    public Player getRuntimePlayerOrNull() {
        return runtimePlayer;
    }
}
