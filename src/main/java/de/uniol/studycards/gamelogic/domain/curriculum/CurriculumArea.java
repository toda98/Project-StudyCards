package de.uniol.studycards.gamelogic.domain.curriculum;

import java.util.*;

/**
 * Represents a curriculum area (e.g., basic) with ID, type,
 * field of study, name, credit requirements, and associated modules.
 */
public class CurriculumArea {
    private final String id;
    private final String curriculumTypeId;
    private final String fieldOfStudyId;
    private final String name;
    private final int requiredCredits;
    private final Integer minRequired;
    private final Integer maxRequired;
    private final int sortIndex;
    private final List<CurriculumModuleEntry> modules = new ArrayList<>();

    public CurriculumArea(String id,
                          String curriculumTypeId,
                          String fieldOfStudyId,
                          String name,
                          int requiredCredits,
                          Integer minRequired,
                          Integer maxRequired,
                          int sortIndex) {
        this.id = id;
        this.curriculumTypeId = curriculumTypeId;
        this.fieldOfStudyId = fieldOfStudyId;
        this.name = name;
        this.requiredCredits = requiredCredits;
        this.minRequired = minRequired;
        this.maxRequired = maxRequired;
        this.sortIndex = sortIndex;
    }

    public void addModule(CurriculumModuleEntry entry) {
        if (entry != null) modules.add(entry);
    }


    // ---------- Getter & Setter ----------
    public String getId() { return id; }
    public String getCurriculumTypeId() { return curriculumTypeId; }
    public String getFieldOfStudyId() { return fieldOfStudyId; }
    public String getName() { return name; }
    public int getRequiredCredits() { return requiredCredits; }
    public Integer getMinRequired() { return minRequired; }
    public Integer getMaxRequired() { return maxRequired; }
    public int getSortIndex() { return sortIndex; }
    public List<CurriculumModuleEntry> getModules() { return Collections.unmodifiableList(modules); }
}
