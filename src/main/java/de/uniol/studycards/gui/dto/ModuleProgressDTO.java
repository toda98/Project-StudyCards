package de.uniol.studycards.gui.dto;

public class ModuleProgressDTO {
    private final String moduleId;
    private final String name;
    private final int currentProgress;
    private final int requiredProgress;

    public ModuleProgressDTO(String moduleId, String name,
                             int currentProgress, int requiredProgress) {
        this.moduleId = moduleId;
        this.name = name;
        this.currentProgress = currentProgress;
        this.requiredProgress = requiredProgress;
    }


    // ---------- Getter & Setter ----------
    public String getModuleId() { return moduleId; }
    public String getName() { return name; }
    public int getCurrentProgress() { return currentProgress; }
    public int getRequiredProgress() { return requiredProgress; }
}
