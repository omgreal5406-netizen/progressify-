package com.progressify.model;

import java.util.ArrayList;
import java.util.List;

public class Screen {
    private String id;
    private String title;
    private LayoutType layout;
    private int columns;
    private List<ScreenElement> elements;
    private transient boolean dirty;

    public Screen() {
        this.layout = LayoutType.TWO_COLUMN;
        this.columns = 2;
        this.elements = new ArrayList<>();
    }

    public Screen(String id, String title) {
        this();
        this.id = id;
        this.title = title;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LayoutType getLayout() { return layout; }
    public void setLayout(LayoutType layout) { this.layout = layout; }
    public int getColumns() { return columns; }
    public void setColumns(int columns) { this.columns = columns; }
    public List<ScreenElement> getElements() { return elements; }
    public void setElements(List<ScreenElement> elements) { this.elements = elements; }
    public boolean isDirty() { return dirty; }
    public void setDirty(boolean dirty) { this.dirty = dirty; }

    public void addElement(ScreenElement element) {
        elements.add(element);
        dirty = true;
    }

    public void removeElement(String elementId) {
        elements.removeIf(e -> e.getId().equals(elementId));
        dirty = true;
    }

    public void moveElement(String elementId, int newIndex) {
        int oldIndex = -1;
        ScreenElement element = null;
        for (int i = 0; i < elements.size(); i++) {
            if (elements.get(i).getId().equals(elementId)) {
                oldIndex = i;
                element = elements.get(i);
                break;
            }
        }
        if (element == null) return;
        elements.remove(oldIndex);
        if (newIndex > oldIndex) newIndex--;
        if (newIndex >= elements.size()) {
            elements.add(element);
        } else {
            elements.add(newIndex, element);
        }
        dirty = true;
    }
}
