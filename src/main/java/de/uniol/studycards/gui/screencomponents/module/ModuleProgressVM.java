package de.uniol.studycards.gui.screencomponents.module;

import javafx.beans.property.*;

public class ModuleProgressVM {
    private final StringProperty moduleId = new SimpleStringProperty("");
    private final IntegerProperty progress = new SimpleIntegerProperty(0);
    private final IntegerProperty required = new SimpleIntegerProperty(0);

    public ModuleProgressVM() {}

    public ModuleProgressVM(String moduleId, int progress, int required) {
        this.moduleId.set(moduleId);
        this.progress.set(progress);
        this.required.set(required);
    }

    public StringProperty moduleIdProperty() { return moduleId; }
    public IntegerProperty progressProperty() { return progress; }
    public IntegerProperty requiredProperty() { return required; }

    public String getModuleId() { return moduleId.get(); }
    public int getProgress() { return progress.get(); }
    public int getRequired() { return required.get(); }
}
