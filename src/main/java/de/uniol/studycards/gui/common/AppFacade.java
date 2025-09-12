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
        runtimePlayer = gameService.createDefaultPlayerFromParams();
        runtimePlayer.setPlayerId(UUID.randomUUID().toString());
        runtimePlayer.setPlayerName(dto.getName());

        dto.setId(runtimePlayer.getPlayerId());

        // DTO mit echten Werten befüllen
        syncDtoFromPlayer(dto, runtimePlayer);
        state.setPlayer(dto);

        // Console Check
        gameService.logPlayerHandshake(runtimePlayer.getPlayerId(), runtimePlayer.getPlayerName());
        gameService.logPlayerSnapshot(runtimePlayer);
    }

    /** Loads Field of Study into FieldofStudyDTO list. */
    public void loadFieldsOfStudy(FieldOfStudyDTO fosDto) {
        List<FieldOfStudy> list = gameService.getAllFieldOfStudy();
        ArrayList<FieldOfStudyDTO.Item> items = new ArrayList<>();
        for (FieldOfStudy f : list) items.add(new FieldOfStudyDTO.Item(f.getFieldOfStudyId(), f.getFieldOfStudyName()));
        fosDto.setItems(items);
    }

    /** Accepts selection, sets FieldOfStudy in the domain player context, and updates PlayerDTO. */
    public void chooseFieldOfStudy(PlayerDTO playerDto, FieldOfStudyDTO fosDto) {
        if (runtimePlayer == null) throw new IllegalStateException("Player fehlt");
        if (gameService.chooseFieldOfStudyById(runtimePlayer, fosDto.getSelectedId())) {
            playerDto.setFieldOfStudyId(fosDto.getSelectedId());

            // falls Skills neu geladen wurden --> DTO updaten --> für die Skills-View
            // syncDtoFromPlayer(playerDto, runtimePlayer);
        }
    }

    /* ----- Private Helper-Methods ----- */
    private static void syncDtoFromPlayer(PlayerDTO dto, Player p) {
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        ResourcePlayer s = p.get(ResourceType.STRESS);
        dto.setEnergyCur(e.getCurrent()); dto.setEnergyMax(e.getMax());
        dto.setStressCur(s.getCurrent()); dto.setStressMax(s.getMax());
    }
}
