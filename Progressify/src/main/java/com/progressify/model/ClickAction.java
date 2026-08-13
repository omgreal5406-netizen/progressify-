package com.progressify.model;

public class ClickAction {
    private ActionType type;
    private String value;

    public ClickAction() {}

    public ClickAction(ActionType type, String value) {
        this.type = type;
        this.value = value;
    }

    public ActionType getType() { return type; }
    public void setType(ActionType type) { this.type = type; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
