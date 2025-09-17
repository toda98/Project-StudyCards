package de.uniol.studycards.gui.dto;

import de.uniol.studycards.gamelogic.domain.module.ModuleState;

public class ModuleItemDTO {
    private String moduleId;
    private String name;
    private int credits;
    private int attempts;
    private ModuleState state;
    private String areaId;
    private String areaName;

    public ModuleItemDTO(String moduleId, String name, int credits, int attempts,
                         ModuleState state, String areaId, String areaName) {
        this.moduleId = moduleId;
        this.name = name;
        this.credits = credits;
        this.attempts = attempts;
        this.state = state;
        this.areaId = areaId;
        this.areaName = areaName;
    }

    // Getter & Setter
    public String getModuleId() { return moduleId; }
    public void setModuleId(String moduleId) { this.moduleId = moduleId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getCredits() { return credits; }
    public void setCredits(int credits) { this.credits = credits; }

    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }

    public ModuleState getState() { return state; }
    public void setState(ModuleState state) { this.state = state; }

    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
}
