package com.progressify.editor;

import com.progressify.ProgressifyPlugin;
import com.progressify.model.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class EditorSession {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final ProgressifyPlugin plugin;
    private final Player player;
    private final Screen screen;
    private EditorState state;
    private ScreenElement pendingElement;
    private String pendingMoveId;

    public enum EditorState {
        MAIN_MENU,
        ADDING_BUTTON,
        ADDING_BUTTON_ACTION,
        ADDING_BUTTON_ACTION_VALUE,
        ADDING_BUTTON_ICON,
        ADDING_TEXT,
        ADDING_PLACEHOLDER_TEXT,
        ADDING_PROGRESS_BAR_PLACEHOLDER,
        ADDING_PROGRESS_BAR_LENGTH,
        ADDING_TASK,
        ADDING_TASK_ICON,
        ADDING_TASK_TYPE,
        ADDING_TASK_FILTER,
        ADDING_TASK_TARGET,
        ADDING_CATEGORY,
        ADDING_CATEGORY_ICON,
        ADDING_CATEGORY_TARGET,
        REMOVING_ELEMENT,
        MOVING_ELEMENT,
        MOVING_TO,
        CHANGING_TITLE,
        CHANGING_LAYOUT
    }

    public EditorSession(ProgressifyPlugin plugin, Player player, Screen screen) {
        this.plugin = plugin;
        this.player = player;
        this.screen = screen;
        this.state = EditorState.MAIN_MENU;
    }

    public EditorState getState() { return state; }
    public void setState(EditorState state) { this.state = state; }
    public Screen getScreen() { return screen; }
    public ScreenElement getPendingElement() { return pendingElement; }
    public void setPendingElement(ScreenElement element) { this.pendingElement = element; }

    public void showEditor() {
        player.sendMessage(MM.deserialize("<dark_gray>═══════════════════════════════════"));
        player.sendMessage(MM.deserialize("<gold><bold>EDITOR: <white>" + screen.getId()));
        player.sendMessage(MM.deserialize("<dark_gray>═══════════════════════════════════"));
        player.sendMessage(Component.empty());

        if (screen.getElements().isEmpty()) {
            player.sendMessage(MM.deserialize("<gray>No elements yet."));
        } else {
            player.sendMessage(MM.deserialize("<gray>Current elements:"));
            for (int i = 0; i < screen.getElements().size(); i++) {
                ScreenElement e = screen.getElements().get(i);
                String typeStr = switch (e.getType()) {
                    case BUTTON -> "<blue>BUTTON";
                    case TEXT -> "<green>TEXT";
                    case PLACEHOLDER_TEXT -> "<yellow>PLACEHOLDER";
                    case PROGRESS_BAR -> "<light_purple>PROGRESS_BAR";
                    case SEPARATOR -> "<dark_gray>SEPARATOR";
                    case EXPANDABLE_SECTION -> "<gold>SECTION";
                };
                String preview = e.getText() != null ? e.getText().substring(0, Math.min(30, e.getText().length())) : "(empty)";
                player.sendMessage(MM.deserialize("<gray> " + i + ". " + typeStr + " <dark_gray>" + preview));
            }
        }

        player.sendMessage(Component.empty());
        player.sendMessage(MM.deserialize("<dark_gray>───────────────────────────────────────"));
        player.sendMessage(Component.empty());

        Component addBtn = MM.deserialize("<green>[+ Add Button]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor addbutton"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Add a clickable button")));
        Component addText = MM.deserialize("<green>[+ Add Text]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor addtext"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Add a static text element")));
        Component addPhText = MM.deserialize("<green>[+ Add Placeholder Text]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor addplaceholder"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Add text with PlaceholderAPI support")));
        Component addPb = MM.deserialize("<light_purple>[+ Add Progress Bar]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor addprogress"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Add a progress bar")));
        Component addSep = MM.deserialize("<dark_gray>[+ Add Separator]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor addseparator"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Add a separator line")));

        player.sendMessage(Component.join(JoinConfiguration.builder().separator(Component.text("   ")).build(), addBtn, addText));
        player.sendMessage(Component.join(JoinConfiguration.builder().separator(Component.text("   ")).build(), addPhText, addPb));

        Component addTask = MM.deserialize("<aqua>[+ Add Task]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor addtask"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Add a tracked task (type, filter, target)")));
        Component addCategory = MM.deserialize("<gold>[+ Add Category]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor addcategory"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Add a category button that opens a screen")));
        player.sendMessage(Component.join(JoinConfiguration.builder().separator(Component.text("   ")).build(), addTask, addCategory));

        player.sendMessage(addSep);
        player.sendMessage(Component.empty());

        Component remove = MM.deserialize("<red>[✕ Remove Element]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor remove"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Remove an element")));
        Component move = MM.deserialize("<yellow>[↕ Move Element]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor move"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Reorder elements")));
        Component title = MM.deserialize("<aqua>[✎ Change Title]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor title"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Change screen title")));
        Component layout = MM.deserialize("<aqua>[≡ Change Layout]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor layout"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Change layout type")));

        player.sendMessage(Component.join(JoinConfiguration.builder().separator(Component.text("   ")).build(), remove, move));
        player.sendMessage(Component.join(JoinConfiguration.builder().separator(Component.text("   ")).build(), title, layout));
        player.sendMessage(Component.empty());

        Component done = MM.deserialize("<green>[<bold>✓ Done<green>]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor done"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Save and exit editor")));
        Component preview = MM.deserialize("<gray>[Preview]")
            .clickEvent(ClickEvent.runCommand("/progressify:editor preview"))
            .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Preview the screen")));
        player.sendMessage(Component.join(JoinConfiguration.builder().separator(Component.text("   ")).build(), done, preview));
    }

    public void handleAction(String action) {
        switch (action) {
            case "addbutton" -> {
                state = EditorState.ADDING_BUTTON;
                pendingElement = new ScreenElement(ElementType.BUTTON, "");
                player.sendMessage(MM.deserialize("<green>Enter button text (MiniMessage format):"));
                player.sendMessage(MM.deserialize("<gray>Example: <gradient:#6DD5FA:#2980B9>➜ Exploration</gradient>"));
            }
            case "addtext" -> {
                state = EditorState.ADDING_TEXT;
                pendingElement = new ScreenElement(ElementType.TEXT, "");
                player.sendMessage(MM.deserialize("<green>Enter text content (MiniMessage format):"));
            }
            case "addplaceholder" -> {
                state = EditorState.ADDING_PLACEHOLDER_TEXT;
                pendingElement = new ScreenElement(ElementType.PLACEHOLDER_TEXT, "");
                player.sendMessage(MM.deserialize("<green>Enter text with placeholder:"));
                player.sendMessage(MM.deserialize("<gray>Example: Rank: %luckperms_primary_group%"));
            }
            case "addprogress" -> {
                state = EditorState.ADDING_PROGRESS_BAR_PLACEHOLDER;
                pendingElement = new ScreenElement(ElementType.PROGRESS_BAR, "");
                player.sendMessage(MM.deserialize("<green>Enter progress placeholder:"));
                player.sendMessage(MM.deserialize("<gray>Example: %progressify_percent% or %level_progress%"));
            }
            case "addseparator" -> {
                screen.addElement(new ScreenElement(ElementType.SEPARATOR, ""));
                player.sendMessage(MM.deserialize("<green>Separator added."));
                plugin.getScreenStorage().saveScreen(screen);
                showEditor();
            }
            case "addtask" -> {
                state = EditorState.ADDING_TASK;
                pendingElement = new ScreenElement(ElementType.BUTTON, "");
                player.sendMessage(MM.deserialize("<green>Enter task description (MiniMessage format):"));
                player.sendMessage(MM.deserialize("<gray>Example: Mine 1,000 Stone"));
            }
            case "addcategory" -> {
                state = EditorState.ADDING_CATEGORY;
                pendingElement = new ScreenElement(ElementType.BUTTON, "");
                player.sendMessage(MM.deserialize("<green>Enter category name (MiniMessage format):"));
                player.sendMessage(MM.deserialize("<gray>Example: <gradient:#6DD5FA:#2980B9>Exploration</gradient>"));
            }
            case "remove" -> {
                if (screen.getElements().isEmpty()) {
                    player.sendMessage(MM.deserialize("<red>No elements to remove."));
                    showEditor();
                    return;
                }
                state = EditorState.REMOVING_ELEMENT;
                player.sendMessage(MM.deserialize("<red>Click the number of the element to remove:"));
                for (int i = 0; i < screen.getElements().size(); i++) {
                    ScreenElement e = screen.getElements().get(i);
                    Component entry = MM.deserialize("<red>" + i + ". <gray>" + e.getType() + ": " + (e.getText() != null ? e.getText().substring(0, Math.min(20, e.getText().length())) : ""));
                    entry = entry.clickEvent(ClickEvent.runCommand("/progressify:editor removeindex " + i));
                    player.sendMessage(entry);
                }
            }
            case "move" -> {
                if (screen.getElements().size() < 2) {
                    player.sendMessage(MM.deserialize("<red>Need at least 2 elements to move."));
                    showEditor();
                    return;
                }
                state = EditorState.MOVING_ELEMENT;
                player.sendMessage(MM.deserialize("<yellow>Click the element to move:"));
                for (int i = 0; i < screen.getElements().size(); i++) {
                    ScreenElement e = screen.getElements().get(i);
                    Component entry = MM.deserialize("<yellow>" + i + ". <gray>" + e.getType());
                    entry = entry.clickEvent(ClickEvent.runCommand("/progressify:editor moveindex " + i));
                    player.sendMessage(entry);
                }
            }
            case "title" -> {
                state = EditorState.CHANGING_TITLE;
                player.sendMessage(MM.deserialize("<green>Enter new title (MiniMessage format):"));
                player.sendMessage(MM.deserialize("<gray>Current: " + screen.getTitle()));
            }
            case "layout" -> {
                state = EditorState.CHANGING_LAYOUT;
                player.sendMessage(MM.deserialize("<aqua>Choose layout:"));
                player.sendMessage(MM.deserialize("<aqua>➜ 1 Column").clickEvent(ClickEvent.runCommand("/progressify:editor setlayout COLUMNS_1")));
                player.sendMessage(MM.deserialize("<aqua>➜ 2 Columns").clickEvent(ClickEvent.runCommand("/progressify:editor setlayout COLUMNS_2")));
                player.sendMessage(MM.deserialize("<aqua>➜ 3 Columns").clickEvent(ClickEvent.runCommand("/progressify:editor setlayout COLUMNS_3")));
                player.sendMessage(MM.deserialize("<aqua>➜ Centered").clickEvent(ClickEvent.runCommand("/progressify:editor setlayout CENTERED")));
            }
            case "preview" -> {
                plugin.getAPI().openScreen(player, screen.getId());
            }
            case "done" -> {
                plugin.getEditorSessions().remove(player.getUniqueId());
                player.sendMessage(MM.deserialize("<green>Editor closed. Screen '<gold>" + screen.getId() + "<green>' saved."));
            }
        }
    }

    public void handleChatInput(String message) {
        switch (state) {
            case ADDING_BUTTON -> {
                pendingElement.setText(message);
                state = EditorState.ADDING_BUTTON_ICON;
                player.sendMessage(MM.deserialize("<green>Enter icon material (or 'none' to skip):"));
                player.sendMessage(MM.deserialize("<gray>Example: COMPASS, NETHERITE_SWORD, DIAMOND"));
            }
            case ADDING_BUTTON_ICON -> {
                if (!message.equalsIgnoreCase("none")) {
                    pendingElement.setIcon(message.toUpperCase());
                }
                state = EditorState.ADDING_BUTTON_ACTION;
                player.sendMessage(MM.deserialize("<green>Enter action type:"));
                player.sendMessage(MM.deserialize("<gray>Options: <white>OPEN_SCREEN, GO_BACK, CLOSE, PLAYER_COMMAND, CONSOLE_COMMAND, SEND_MESSAGE, PLAY_SOUND, RANK_UP"));
            }
            case ADDING_BUTTON_ACTION -> {
                try {
                    ActionType at = ActionType.valueOf(message.toUpperCase());
                    ClickAction action = new ClickAction(at, "");
                    pendingElement.setAction(action);
                    if (at == ActionType.OPEN_SCREEN || at == ActionType.PLAYER_COMMAND || at == ActionType.CONSOLE_COMMAND || at == ActionType.SEND_MESSAGE || at == ActionType.PLAY_SOUND) {
                        state = EditorState.ADDING_BUTTON_ACTION_VALUE;
                        player.sendMessage(MM.deserialize("<green>Enter action value:"));
                        if (at == ActionType.OPEN_SCREEN) {
                            player.sendMessage(MM.deserialize("<gray>Enter screen name to open:"));
                        } else if (at == ActionType.PLAYER_COMMAND) {
                            player.sendMessage(MM.deserialize("<gray>Enter command (without /):"));
                        } else if (at == ActionType.CONSOLE_COMMAND) {
                            player.sendMessage(MM.deserialize("<gray>Enter console command:"));
                        } else if (at == ActionType.SEND_MESSAGE) {
                            player.sendMessage(MM.deserialize("<gray>Enter message text:"));
                        } else if (at == ActionType.PLAY_SOUND) {
                            player.sendMessage(MM.deserialize("<gray>Enter sound name (e.g., BLOCK_NOTE_BLOCK_PLING):"));
                        }
                    } else {
                        screen.addElement(pendingElement);
                        plugin.getScreenStorage().saveScreen(screen);
                        player.sendMessage(MM.deserialize("<green>Button added!"));
                        pendingElement = null;
                        state = EditorState.MAIN_MENU;
                        showEditor();
                    }
                } catch (IllegalArgumentException e) {
                    player.sendMessage(MM.deserialize("<red>Invalid action type. Try again."));
                }
            }
            case ADDING_BUTTON_ACTION_VALUE -> {
                pendingElement.getAction().setValue(message);
                screen.addElement(pendingElement);
                plugin.getScreenStorage().saveScreen(screen);
                player.sendMessage(MM.deserialize("<green>Button added!"));
                pendingElement = null;
                state = EditorState.MAIN_MENU;
                showEditor();
            }
            case ADDING_TEXT -> {
                pendingElement.setText(message);
                screen.addElement(pendingElement);
                plugin.getScreenStorage().saveScreen(screen);
                player.sendMessage(MM.deserialize("<green>Text element added!"));
                pendingElement = null;
                state = EditorState.MAIN_MENU;
                showEditor();
            }
            case ADDING_PLACEHOLDER_TEXT -> {
                pendingElement.setPlaceholder(message);
                pendingElement.setText(message);
                screen.addElement(pendingElement);
                plugin.getScreenStorage().saveScreen(screen);
                player.sendMessage(MM.deserialize("<green>Placeholder text added!"));
                pendingElement = null;
                state = EditorState.MAIN_MENU;
                showEditor();
            }
            case ADDING_PROGRESS_BAR_PLACEHOLDER -> {
                pendingElement.setPlaceholder(message);
                state = EditorState.ADDING_PROGRESS_BAR_LENGTH;
                player.sendMessage(MM.deserialize("<green>Enter bar length (default 20):"));
            }
            case ADDING_PROGRESS_BAR_LENGTH -> {
                try {
                    int length = Integer.parseInt(message);
                    pendingElement.setBarLength(Math.max(5, Math.min(40, length)));
                } catch (NumberFormatException e) {
                    pendingElement.setBarLength(20);
                }
                screen.addElement(pendingElement);
                plugin.getScreenStorage().saveScreen(screen);
                player.sendMessage(MM.deserialize("<green>Progress bar added!"));
                pendingElement = null;
                state = EditorState.MAIN_MENU;
                showEditor();
            }
            case ADDING_TASK -> {
                pendingElement.setText(message);
                state = EditorState.ADDING_TASK_ICON;
                player.sendMessage(MM.deserialize("<green>Enter icon material (or 'none'):"));
                player.sendMessage(MM.deserialize("<gray>Example: STONE, DIAMOND_ORE, ZOMBIE_HEAD"));
            }
            case ADDING_TASK_ICON -> {
                if (!message.equalsIgnoreCase("none")) {
                    pendingElement.setIcon(message.toUpperCase());
                }
                state = EditorState.ADDING_TASK_TYPE;
                player.sendMessage(MM.deserialize("<green>Enter task type:"));
                player.sendMessage(MM.deserialize("<gray>BLOCK_BREAK, BLOCK_PLACE, DISTANCE_WALKED, DISTANCE_BOAT, DISTANCE_NETHER, MOB_KILL, PLAYER_KILL, ITEM_CRAFT, ITEM_SMELT, ITEM_CONSUME, ITEM_OBTAIN, ANIMAL_BREED, FISH_CAUGHT, MONEY_EARNED, VILLAGER_TRADE, STRUCTURE_DISCOVER, BIOME_DISCOVER, POTION_EFFECT_GAIN, ADVANCEMENT, PLAYTIME, CUSTOM"));
            }
            case ADDING_TASK_TYPE -> {
                try {
                    TaskType type = TaskType.valueOf(message.toUpperCase());
                    pendingElement.setTaskType(type.name());
                    state = EditorState.ADDING_TASK_FILTER;
                    player.sendMessage(MM.deserialize("<green>Enter filter (or '*' for all):"));
                    player.sendMessage(MM.deserialize("<gray>Examples: STONE, ZOMBIE, IRON_INGOT, HOSTILE, minecraft:story/root, *"));
                } catch (IllegalArgumentException e) {
                    player.sendMessage(MM.deserialize("<red>Invalid task type. Try again."));
                }
            }
            case ADDING_TASK_FILTER -> {
                pendingElement.setTaskFilter(message.trim().isEmpty() ? "*" : message.toUpperCase());
                state = EditorState.ADDING_TASK_TARGET;
                player.sendMessage(MM.deserialize("<green>Enter target amount:"));
                player.sendMessage(MM.deserialize("<gray>Example: 1000"));
            }
            case ADDING_TASK_TARGET -> {
                try {
                    int target = Integer.parseInt(message);
                    pendingElement.setTaskTarget(Math.max(1, target));
                    screen.addElement(pendingElement);
                    plugin.getScreenStorage().saveScreen(screen);
                    plugin.getTaskManager().reload();
                    player.sendMessage(MM.deserialize("<green>Task added!"));
                    pendingElement = null;
                    state = EditorState.MAIN_MENU;
                    showEditor();
                } catch (NumberFormatException e) {
                    player.sendMessage(MM.deserialize("<red>Enter a valid number."));
                }
            }
            case ADDING_CATEGORY -> {
                pendingElement.setText(message);
                state = EditorState.ADDING_CATEGORY_ICON;
                player.sendMessage(MM.deserialize("<green>Enter icon material (or 'none'):"));
                player.sendMessage(MM.deserialize("<gray>Example: COMPASS, NETHERITE_SWORD"));
            }
            case ADDING_CATEGORY_ICON -> {
                if (!message.equalsIgnoreCase("none")) {
                    pendingElement.setIcon(message.toUpperCase());
                }
                state = EditorState.ADDING_CATEGORY_TARGET;
                player.sendMessage(MM.deserialize("<green>Enter target screen id (created automatically if missing):"));
                player.sendMessage(MM.deserialize("<gray>Example: exploration"));
            }
            case ADDING_CATEGORY_TARGET -> {
                String target = message.trim().toLowerCase();
                if (plugin.getScreenStorage().getScreen(target) == null) {
                    plugin.getScreenStorage().saveScreen(new Screen(target, "<white>" + target));
                }
                pendingElement.setAction(new ClickAction(ActionType.OPEN_SCREEN, target));
                screen.addElement(pendingElement);
                plugin.getScreenStorage().saveScreen(screen);
                player.sendMessage(MM.deserialize("<green>Category added!"));
                pendingElement = null;
                state = EditorState.MAIN_MENU;
                showEditor();
            }
            case CHANGING_TITLE -> {
                screen.setTitle(message);
                plugin.getScreenStorage().saveScreen(screen);
                player.sendMessage(MM.deserialize("<green>Title updated!"));
                state = EditorState.MAIN_MENU;
                showEditor();
            }
        }
    }

    public void handleRemoveIndex(int index) {
        if (index >= 0 && index < screen.getElements().size()) {
            screen.removeElement(screen.getElements().get(index).getId());
            plugin.getScreenStorage().saveScreen(screen);
            player.sendMessage(MM.deserialize("<green>Element removed."));
        }
        state = EditorState.MAIN_MENU;
        showEditor();
    }

    public void handleMoveIndex(int index) {
        if (index >= 0 && index < screen.getElements().size()) {
            pendingMoveId = screen.getElements().get(index).getId();
            state = EditorState.MOVING_TO;
            player.sendMessage(MM.deserialize("<yellow>Click the position to move to:"));
            for (int i = 0; i < screen.getElements().size(); i++) {
                if (i != index) {
                    Component entry = MM.deserialize("<yellow>" + i + ". <gray>" + screen.getElements().get(i).getType());
                    entry = entry.clickEvent(ClickEvent.runCommand("/progressify:editor moveto " + i));
                    player.sendMessage(entry);
                }
            }
        }
    }

    public void handleMoveTo(int newIndex) {
        if (pendingMoveId != null) {
            screen.moveElement(pendingMoveId, newIndex);
            plugin.getScreenStorage().saveScreen(screen);
            player.sendMessage(MM.deserialize("<green>Element moved."));
            pendingMoveId = null;
        }
        state = EditorState.MAIN_MENU;
        showEditor();
    }

    public void handleSetLayout(String layoutName) {
        switch (layoutName) {
            case "COLUMNS_1" -> {
                screen.setLayout(LayoutType.GRID);
                screen.setColumns(1);
                player.sendMessage(MM.deserialize("<green>Layout changed to 1 column."));
            }
            case "COLUMNS_2" -> {
                screen.setLayout(LayoutType.TWO_COLUMN);
                screen.setColumns(2);
                player.sendMessage(MM.deserialize("<green>Layout changed to 2 columns."));
            }
            case "COLUMNS_3" -> {
                screen.setLayout(LayoutType.GRID);
                screen.setColumns(3);
                player.sendMessage(MM.deserialize("<green>Layout changed to 3 columns."));
            }
            case "CENTERED" -> {
                screen.setLayout(LayoutType.CENTERED);
                screen.setColumns(1);
                player.sendMessage(MM.deserialize("<green>Layout changed to centered."));
            }
            default -> {
                try {
                    LayoutType lt = LayoutType.valueOf(layoutName);
                    screen.setLayout(lt);
                    player.sendMessage(MM.deserialize("<green>Layout changed to " + layoutName));
                } catch (IllegalArgumentException e) {
                    player.sendMessage(MM.deserialize("<red>Invalid layout."));
                }
            }
        }
        plugin.getScreenStorage().saveScreen(screen);
        state = EditorState.MAIN_MENU;
        showEditor();
    }
}
