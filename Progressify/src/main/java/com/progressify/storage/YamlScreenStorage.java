package com.progressify.storage;

import com.progressify.ProgressifyPlugin;
import com.progressify.model.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class YamlScreenStorage {
    private final ProgressifyPlugin plugin;
    private final File screensDir;
    private final Map<String, Screen> cache = new ConcurrentHashMap<>();

    public YamlScreenStorage(ProgressifyPlugin plugin) {
        this.plugin = plugin;
        this.screensDir = new File(plugin.getDataFolder(), "screens");
        if (!screensDir.exists()) {
            screensDir.mkdirs();
        }
        loadAll();
    }

    public Screen getScreen(String id) {
        return cache.get(id.toLowerCase());
    }

    public List<Screen> getAllScreens() {
        return new ArrayList<>(cache.values());
    }

    public void saveScreen(Screen screen) {
        cache.put(screen.getId().toLowerCase(), screen);
        saveToFile(screen);
    }

    public boolean deleteScreen(String id) {
        Screen removed = cache.remove(id.toLowerCase());
        if (removed != null) {
            File file = new File(screensDir, id.toLowerCase() + ".yml");
            if (file.exists()) file.delete();
            return true;
        }
        return false;
    }

    public void reload() {
        cache.clear();
        loadAll();
    }

    private void loadAll() {
        File[] files = screensDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;
        for (File file : files) {
            try {
                Screen screen = loadFromFile(file);
                if (screen != null) {
                    cache.put(screen.getId().toLowerCase(), screen);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load screen from " + file.getName() + ": " + e.getMessage());
            }
        }
    }

    private Screen loadFromFile(File file) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        String id = config.getString("id");
        if (id == null) return null;

        Screen screen = new Screen();
        screen.setId(id);
        screen.setTitle(config.getString("title", id));

        String layoutStr = config.getString("layout", "TWO_COLUMN");
        try {
            screen.setLayout(LayoutType.valueOf(layoutStr.toUpperCase()));
        } catch (IllegalArgumentException e) {
            screen.setLayout(LayoutType.TWO_COLUMN);
        }
        screen.setColumns(config.getInt("columns", 2));

        List<?> elementsList = config.getList("elements");
        if (elementsList != null) {
            for (Object obj : elementsList) {
                if (obj instanceof Map<?, ?> map) {
                    ScreenElement element = loadElement(map);
                    if (element != null) {
                        screen.getElements().add(element);
                    }
                }
            }
        }

        return screen;
    }

    @SuppressWarnings("unchecked")
    private ScreenElement loadElement(Map<?, ?> map) {
        ScreenElement element = new ScreenElement();
        String typeStr = (String) map.get("type");
        if (typeStr == null) return null;
        try {
            element.setType(ElementType.valueOf(typeStr.toUpperCase()));
        } catch (IllegalArgumentException e) {
            return null;
        }

        if (map.containsKey("id")) element.setId((String) map.get("id"));
        if (map.containsKey("text")) element.setText((String) map.get("text"));
        if (map.containsKey("icon")) element.setIcon((String) map.get("icon"));
        if (map.containsKey("placeholder")) element.setPlaceholder((String) map.get("placeholder"));
        if (map.containsKey("filledChar")) element.setFilledChar((String) map.get("filledChar"));
        if (map.containsKey("emptyChar")) element.setEmptyChar((String) map.get("emptyChar"));
        if (map.containsKey("barLength")) element.setBarLength((Integer) map.get("barLength"));
        if (map.containsKey("showPercentage")) element.setShowPercentage((Boolean) map.get("showPercentage"));
        if (map.containsKey("taskType")) element.setTaskType((String) map.get("taskType"));
        if (map.containsKey("taskFilter")) element.setTaskFilter((String) map.get("taskFilter"));
        if (map.containsKey("taskTarget")) element.setTaskTarget((Integer) map.get("taskTarget"));

        if (map.containsKey("children")) {
            List<?> childrenList = (List<?>) map.get("children");
            if (childrenList != null) {
                for (Object childObj : childrenList) {
                    if (childObj instanceof Map<?, ?> childMap) {
                        ScreenElement child = loadElement(childMap);
                        if (child != null) {
                            element.getChildren().add(child);
                        }
                    }
                }
            }
        }

        if (map.containsKey("action")) {
            Object actionObj = map.get("action");
            if (actionObj instanceof Map<?, ?> actionMap) {
                ClickAction action = new ClickAction();
                String atStr = (String) actionMap.get("type");
                if (atStr != null) {
                    try {
                        action.setType(ActionType.valueOf(atStr.toUpperCase()));
                    } catch (IllegalArgumentException e) {
                        action.setType(ActionType.CLOSE);
                    }
                }
                if (actionMap.containsKey("value")) action.setValue((String) actionMap.get("value"));
                element.setAction(action);
            }
        }

        return element;
    }

    private void saveToFile(Screen screen) {
        File file = new File(screensDir, screen.getId().toLowerCase() + ".yml");
        YamlConfiguration config = new YamlConfiguration();

        config.set("id", screen.getId());
        config.set("title", screen.getTitle());
        config.set("layout", screen.getLayout().name());
        config.set("columns", screen.getColumns());

        List<Map<String, Object>> elementsList = new ArrayList<>();
        for (ScreenElement element : screen.getElements()) {
            elementsList.add(saveElement(element));
        }
        config.set("elements", elementsList);

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save screen " + screen.getId() + ": " + e.getMessage());
        }
    }

    private Map<String, Object> saveElement(ScreenElement element) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", element.getId());
        map.put("type", element.getType().name());
        if (element.getText() != null && !element.getText().isEmpty()) map.put("text", element.getText());
        if (element.getIcon() != null && !element.getIcon().isEmpty()) map.put("icon", element.getIcon());
        if (element.getPlaceholder() != null && !element.getPlaceholder().isEmpty()) map.put("placeholder", element.getPlaceholder());
        map.put("filledChar", element.getFilledChar());
        map.put("emptyChar", element.getEmptyChar());
        map.put("barLength", element.getBarLength());
        map.put("showPercentage", element.isShowPercentage());
        if (element.getTaskType() != null && !element.getTaskType().isEmpty()) map.put("taskType", element.getTaskType());
        if (element.getTaskFilter() != null && !element.getTaskFilter().isEmpty()) map.put("taskFilter", element.getTaskFilter());
        if (element.getTaskTarget() > 0) map.put("taskTarget", element.getTaskTarget());

        if (element.getAction() != null) {
            Map<String, Object> actionMap = new LinkedHashMap<>();
            actionMap.put("type", element.getAction().getType().name());
            if (element.getAction().getValue() != null && !element.getAction().getValue().isEmpty()) {
                actionMap.put("value", element.getAction().getValue());
            }
            map.put("action", actionMap);
        }

        if (!element.getChildren().isEmpty()) {
            List<Map<String, Object>> childrenList = new ArrayList<>();
            for (ScreenElement child : element.getChildren()) {
                childrenList.add(saveElement(child));
            }
            map.put("children", childrenList);
        }

        return map;
    }
}
