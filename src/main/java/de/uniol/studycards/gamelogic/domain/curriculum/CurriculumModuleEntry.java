package de.uniol.studycards.gamelogic.domain.curriculum;

/**
 * Represents a module entry within a curriculum area, including module ID,
 * display name, optional credits, and a sort index for stable ordering.
 */
public class CurriculumModuleEntry {
    private final String moduleId;
    private final String moduleName;
    private final Integer credits;
    private final int sortIndex;

    public CurriculumModuleEntry(String moduleId, String moduleName, Integer credits, int sortIndex) {
        this.moduleId = moduleId;
        this.moduleName = moduleName;
        this.credits = credits;
        this.sortIndex = sortIndex;
    }


    // ---------- Getter & Setter ----------
    public String getModuleId() { return moduleId; }
    public String getModuleName() { return moduleName; }
    public Integer getCredits() { return credits; }
    public int getSortIndex() { return sortIndex; }
}
