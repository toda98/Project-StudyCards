package de.uniol.studycards.gui.dto;

import java.util.List;

public class CurriculumAreaDTO {
    private String areaId;
    private String areaName;
    private String curriculumTypeId;
    private int earned;
    private int required;

    private String requiredDisplay;
    private int requiredForTotal;

    private Integer minRequired;
    private Integer maxRequired;
    private Integer requiredCredits;

    private List<ModuleItemDTO> modules;

    public CurriculumAreaDTO(String areaId, String areaName, String curriculumTypeId,
                             int earned, int required, List<ModuleItemDTO> modules) {
        this.areaId = areaId;
        this.areaName = areaName;
        this.curriculumTypeId = curriculumTypeId;
        this.earned = earned;
        this.required = required;
        this.modules = modules;
        this.requiredDisplay = Integer.toString(required);
        this.requiredForTotal = required;
    }


    // ---------- Getter & Setter ----------
    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }

    public String getCurriculumTypeId() { return curriculumTypeId; }
    public void setCurriculumTypeId(String curriculumTypeId) { this.curriculumTypeId = curriculumTypeId; }

    public int getEarned() { return earned; }
    public void setEarned(int earned) { this.earned = earned; }

    public int getRequired() { return required; }
    public void setRequired(int required) { this.required = required; }

    public List<ModuleItemDTO> getModules() { return modules; }
    public void setModules(List<ModuleItemDTO> modules) { this.modules = modules; }

    public String getRequiredDisplay() { return requiredDisplay; }
    public void setRequiredDisplay(String requiredDisplay) { this.requiredDisplay = requiredDisplay; }

    public int getRequiredForTotal() { return requiredForTotal; }
    public void setRequiredForTotal(int requiredForTotal) { this.requiredForTotal = requiredForTotal; }

    public Integer getMinRequired() { return minRequired; }
    public void setMinRequired(Integer minRequired) { this.minRequired = minRequired; }

    public Integer getMaxRequired() { return maxRequired; }
    public void setMaxRequired(Integer maxRequired) { this.maxRequired = maxRequired; }

    public Integer getRequiredCredits() { return requiredCredits; }
    public void setRequiredCredits(Integer requiredCredits) { this.requiredCredits = requiredCredits; }
}
