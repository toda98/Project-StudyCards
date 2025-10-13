package de.uniol.studycards.gui.dto;

import java.util.*;

public class FieldOfStudyDTO {
    private List<Item> items = new ArrayList<>();
    private String selectedId;

    public static class Item {
        public final String id;
        public final String label;

        public Item(String id, String label){
            this.id=id;
            this.label=label;
        }
    }


    // ---------- Getter & Setter ----------
    public List<Item> getItems() {
        return items;
    }
    public void setItems(List<Item> items) {
        this.items = items;
    }
    public String getSelectedId() {
        return selectedId;
    }
    public void setSelectedId(String selectedId) {
        this.selectedId = selectedId;
    }
}
