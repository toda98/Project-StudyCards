package de.uniol.studycards.gui.screencomponents.moduleexam;

import javafx.beans.property.*;

/**
 * View model for a selectable module exam entry.
 * Exposes observable properties for {@code moduleId}, {@code name}, and
 * {@code selected} to drive UI binding (e.g., in {@code ModuleExamTileController}).
 */
public class ModuleExamVM {
    private final StringProperty moduleId = new SimpleStringProperty("");
    private final StringProperty name = new SimpleStringProperty("");
    private final BooleanProperty selected = new SimpleBooleanProperty(false);

    public ModuleExamVM(String moduleId, String name) {
        this.moduleId.set(moduleId);
        this.name.set(name);
    }


    // ---------- For Live Updates ----------
    public StringProperty moduleIdProperty() { return moduleId; }
    public StringProperty nameProperty() { return name; }
    public BooleanProperty selectedProperty(){ return selected; }


    // ---------- Getter & Setter ----------
    public String getModuleId() { return moduleId.get(); }
    public String getName() { return name.get(); }

    public boolean isSelected() { return selected.get(); }
    public void setSelected(boolean v) { selected.set(v); }
}
