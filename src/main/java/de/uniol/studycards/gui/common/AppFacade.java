package de.uniol.studycards.gui.common;

import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gui.dto.FieldOfStudyDTO;
import de.uniol.studycards.gui.dto.PlayerDTO;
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

    /* ----- Private Helper-Methods ----- */
    private static void syncDtoFromPlayer(PlayerDTO dto, Player p) {
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        ResourcePlayer s = p.get(ResourceType.STRESS);
        dto.setEnergyCur(e.getCurrent()); dto.setEnergyMax(e.getMax());
        dto.setStressCur(s.getCurrent()); dto.setStressMax(s.getMax());
    }

    /* ----- Getter & Setter ----- */
    public Player getRuntimePlayerOrNull() {
        return runtimePlayer;
    }
}
