package de.uniol.studycards.gamelogic.domain.curriculum;

public class CurriculumModuleEntry {
    private final String moduleId;
    private final String moduleName;
    private final Integer credits;  // nullable
    private final int sortIndex;    // zur stabilen Ausgabeordnung

    public CurriculumModuleEntry(String moduleId, String moduleName, Integer credits, int sortIndex) {
        this.moduleId = moduleId;
        this.moduleName = moduleName;
        this.credits = credits;
        this.sortIndex = sortIndex;
    }

    public String getModuleId() { return moduleId; }
    public String getModuleName() { return moduleName; }
    public Integer getCredits() { return credits; }
    public int getSortIndex() { return sortIndex; }
}
