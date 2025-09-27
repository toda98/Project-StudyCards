package de.uniol.studycards.gui.screencomponents.moduleexam;

import javafx.beans.property.*;

public class ModuleExamVM {
    private final StringProperty moduleId = new SimpleStringProperty("");
    private final StringProperty name     = new SimpleStringProperty("");
    private final BooleanProperty selected = new SimpleBooleanProperty(false);

    public ModuleExamVM(String moduleId, String name) {
        this.moduleId.set(moduleId);
        this.name.set(name);
    }

    public StringProperty moduleIdProperty() { return moduleId; }
    public StringProperty nameProperty()     { return name; }
    public BooleanProperty selectedProperty(){ return selected; }

    public String getModuleId() { return moduleId.get(); }
    public String getName()     { return name.get(); }
    public boolean isSelected() { return selected.get(); }

    public void setSelected(boolean v) { selected.set(v); }
}
