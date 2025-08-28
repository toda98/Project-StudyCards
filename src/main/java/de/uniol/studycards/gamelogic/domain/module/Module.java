package de.uniol.studycards.gamelogic.domain.module;

import java.util.List;

/**
 * Represents a study module within the curriculum.
 * A module has an identifier, a name, assigned credit points,
 * and optional prerequisites that must be fulfilled before it can be taken.
 * Prerequisites can either be other modules or a minimum number of credits.
 *
 * <p>This class is immutable. All fields are set via the constructor and
 * collections are defensively copied.</p>
 */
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
