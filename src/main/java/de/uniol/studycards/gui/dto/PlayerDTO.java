package de.uniol.studycards.gui.dto;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

public class PlayerDTO {
    private String id;
    private String name;
    private String fieldOfStudyId;

    // For Live Updates in CardGameView
    private final IntegerProperty energyCur = new SimpleIntegerProperty();
    private final IntegerProperty energyMax = new SimpleIntegerProperty();
    private final IntegerProperty stressCur = new SimpleIntegerProperty();
    private final IntegerProperty stressMax = new SimpleIntegerProperty();


    // ---------- Getter & Setter ----------
    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }
    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public int getEnergyCur() {
        return energyCur.get();
    }
    public void setEnergyCur(int v) {
        energyCur.set(v);
    }
    public IntegerProperty energyCurProperty() {
        return energyCur;
    }

    public int getEnergyMax() {
        return energyMax.get();
    }
    public void setEnergyMax(int v) {
        energyMax.set(v);
    }
    public IntegerProperty energyMaxProperty() {
        return energyMax;
    }

    public int getStressCur() {
        return stressCur.get();
    }
    public void setStressCur(int v) {
        stressCur.set(v);
    }
    public IntegerProperty stressCurProperty() {
        return stressCur;
    }

    public int getStressMax() {
        return stressMax.get();
    }
    public void setStressMax(int v) {
        stressMax.set(v);
    }
    public IntegerProperty stressMaxProperty() {
        return stressMax;
    }

    public String getFieldOfStudyId() {
        return fieldOfStudyId;
    }
    public void setFieldOfStudyId(String fieldOfStudyId) {
        this.fieldOfStudyId = fieldOfStudyId;
    }
}
