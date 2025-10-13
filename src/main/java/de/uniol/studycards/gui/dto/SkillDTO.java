package de.uniol.studycards.gui.dto;

import de.uniol.studycards.gamelogic.domain.skill.SkillType;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

public class SkillDTO {
    private final String id;
    private final String name;
    private final SkillType type;

    //*For Live Updates in SkillOverviewView
    private final IntegerProperty current = new SimpleIntegerProperty();
    private final IntegerProperty max = new SimpleIntegerProperty();

    public SkillDTO(String id, String name, SkillType type, int current, int max) {
        this.id = id; this.name = name; this.type = type;
        this.current.set(current); this.max.set(max);
    }


    // ---------- Getter & Setter ----------
    public String getId() { return id; }
    public String getName() { return name; }
    public SkillType getType() { return type; }
    public int getCurrent() { return current.get(); }
    public int getMax() { return max.get(); }
    public IntegerProperty currentProperty() { return current; }
    public IntegerProperty maxProperty() { return max; }
}
