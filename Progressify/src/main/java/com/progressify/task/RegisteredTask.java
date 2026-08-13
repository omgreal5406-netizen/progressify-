package com.progressify.task;

import com.progressify.model.TaskType;

import java.util.Locale;

public class RegisteredTask {
    private final String id;
    private final String category;
    private final TaskType type;
    private final String filter;
    private final int target;

    public RegisteredTask(String id, String category, TaskType type, String filter, int target) {
        this.id = id;
        this.category = category;
        this.type = type;
        this.filter = filter == null ? "*" : filter;
        this.target = target;
    }

    public String getId() { return id; }
    public String getCategory() { return category; }
    public TaskType getType() { return type; }
    public String getFilter() { return filter; }
    public int getTarget() { return target; }

    public boolean matches(String value) {
        if (value == null) return false;
        String v = value.toUpperCase(Locale.ROOT);
        for (String part : filter.split(",")) {
            String p = part.trim().toUpperCase(Locale.ROOT);
            if (p.isEmpty()) continue;
            if (p.equals("*") || p.equals(v)) return true;
            if (p.endsWith("*") && v.startsWith(p.substring(0, p.length() - 1))) return true;
        }
        return false;
    }
}
