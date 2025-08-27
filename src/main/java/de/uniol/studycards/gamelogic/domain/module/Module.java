package de.uniol.studycards.gamelogic.domain.module;

import java.util.List;

public final class Module {
    private final String moduleId;
    private final String name;
    private final int creditPoints;
    private final List<String> prerequisitesModuleIds;
    private final Integer minCreditsRequired;

    public Module(String moduleId, String name, int creditPoints,
                  List<String> prerequisitesModuleIds, Integer minCreditsRequired) {
        this.moduleId = moduleId;
        this.name = name;
        this.creditPoints = creditPoints;
        this.prerequisitesModuleIds = List.copyOf(prerequisitesModuleIds);
        this.minCreditsRequired = minCreditsRequired;
    }

    // Getter & Setter
    public String getModuleId() { return moduleId; }
    public String getName() { return name; }
    public int getCreditPoints() { return creditPoints; }
    public List<String> getPrerequisitesModuleIds() { return prerequisitesModuleIds; }
    public Integer getMinCreditsRequired() { return minCreditsRequired; }
}
