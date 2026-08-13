package com.progressify.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ScreenElement {
    private String id;
    private ElementType type;
    private String text;
    private String icon;
    private ClickAction action;
    private String placeholder;
    private String filledChar;
    private String emptyChar;
    private int barLength;
    private boolean showPercentage;
    private List<ScreenElement> children;
    private boolean expanded;
    private String taskType;
    private String taskFilter;
    private int taskTarget;

    public ScreenElement() {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.children = new ArrayList<>();
        this.barLength = 20;
        this.showPercentage = true;
        this.filledChar = "█";
        this.emptyChar = "░";
    }

    public ScreenElement(ElementType type, String text) {
        this();
        this.type = type;
        this.text = text;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public ElementType getType() { return type; }
    public void setType(ElementType type) { this.type = type; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public ClickAction getAction() { return action; }
    public void setAction(ClickAction action) { this.action = action; }
    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String placeholder) { this.placeholder = placeholder; }
    public String getFilledChar() { return filledChar; }
    public void setFilledChar(String filledChar) { this.filledChar = filledChar; }
    public String getEmptyChar() { return emptyChar; }
    public void setEmptyChar(String emptyChar) { this.emptyChar = emptyChar; }
    public int getBarLength() { return barLength; }
    public void setBarLength(int barLength) { this.barLength = barLength; }
    public boolean isShowPercentage() { return showPercentage; }
    public void setShowPercentage(boolean showPercentage) { this.showPercentage = showPercentage; }
    public List<ScreenElement> getChildren() { return children; }
    public void setChildren(List<ScreenElement> children) { this.children = children; }
    public boolean isExpanded() { return expanded; }
    public void setExpanded(boolean expanded) { this.expanded = expanded; }
    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
    public String getTaskFilter() { return taskFilter; }
    public void setTaskFilter(String taskFilter) { this.taskFilter = taskFilter; }
    public int getTaskTarget() { return taskTarget; }
    public void setTaskTarget(int taskTarget) { this.taskTarget = taskTarget; }
    public boolean isTask() { return taskType != null && !taskType.isEmpty(); }
}
