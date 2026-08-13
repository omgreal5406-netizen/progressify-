package com.progressify.rendering;

import com.progressify.ProgressifyPlugin;
import com.progressify.model.ActionType;
import com.progressify.model.ElementType;
import com.progressify.model.LayoutType;
import com.progressify.model.Screen;
import com.progressify.model.ScreenElement;
import com.progressify.placeholder.PlaceholderManager;
import com.progressify.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class ScreenRenderer {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final String COLUMN_DIVIDER = "<dark_gray> │ </dark_gray>";
    private static final int ALIGN_TARGET = 40;
    private final ProgressifyPlugin plugin;
    private final PlaceholderManager placeholderManager;

    public ScreenRenderer(ProgressifyPlugin plugin, PlaceholderManager placeholderManager) {
        this.plugin = plugin;
        this.placeholderManager = placeholderManager;
    }

    public List<Component> render(Screen screen, Player player, boolean allowBack) {
        return render(screen, player, allowBack, 0, 1, Integer.MAX_VALUE);
    }

    public List<Component> render(Screen screen, Player player, boolean allowBack, int page, int totalPages, int maxPerPage) {
        List<Component> rows = new ArrayList<>();
        List<ScreenElement> allElements = screen.getElements();
        LayoutType layout = screen.getLayout();

        rows.add(MM.deserialize("<dark_gray>═══════════════════════════════════"));
        rows.add(MM.deserialize("<center><bold>" + screen.getTitle() + "</bold></center>"));
        rows.add(MM.deserialize("<dark_gray>═══════════════════════════════════"));
        rows.add(Component.empty());

        int fromIndex = maxPerPage > 0 && maxPerPage < Integer.MAX_VALUE ? page * maxPerPage : 0;
        int toIndex = maxPerPage > 0 && maxPerPage < Integer.MAX_VALUE ? Math.min(fromIndex + maxPerPage, allElements.size()) : allElements.size();
        List<ScreenElement> elements = (fromIndex >= allElements.size()) ? List.of() : allElements.subList(fromIndex, toIndex);

        switch (layout) {
            case SINGLE_COLUMN -> {
                for (ScreenElement element : elements) {
                    renderWithChildren(element, screen.getId(), player, rows, 0);
                }
            }
            case TWO_COLUMN -> renderAlignedColumns(elements, screen.getId(), player, rows, 2, true);
            case GRID -> renderAlignedColumns(elements, screen.getId(), player, rows, Math.max(1, screen.getColumns()), false);
            case CENTERED -> {
                for (ScreenElement element : elements) {
                    Component cell = renderElement(element, screen.getId(), player);
                    int width = plainWidth(cell);
                    rows.add(Component.join(
                        JoinConfiguration.builder().separator(Component.empty()).build(),
                        Component.text(" ".repeat(Math.max(0, (ALIGN_TARGET - width) / 2))), cell
                    ));
                    rows.add(Component.empty());
                    renderExpandedChildren(element, screen.getId(), player, rows, 1);
                }
            }
        }

        rows.add(MM.deserialize("<dark_gray>───────────────────────────────────────"));
        rows.add(Component.empty());

        if (totalPages > 1) {
            Component pageNav = buildPageNavigation(screen.getId(), page, totalPages);
            rows.add(pageNav);
            rows.add(Component.empty());
        }

        if (plugin.getConfig().getBoolean("settings.show-back-button", true)
            && plugin.getSessionManager().get(player) != null
            && plugin.getSessionManager().get(player).hasHistory()) {
            rows.add(MM.deserialize("<dark_gray>[</dark_gray><white>◀ Back</white><dark_gray>]</dark_gray>")
                .clickEvent(ClickEvent.runCommand("/progressify:back"))
                .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>Go back to the previous screen"))));
            rows.add(Component.empty());
        }

        return rows;
    }

    private Component joinColumns(List<Component> columns) {
        if (columns.size() <= 1) {
            return columns.isEmpty() ? Component.empty() : columns.get(0);
        }
        return Component.join(
            JoinConfiguration.builder().separator(MM.deserialize(COLUMN_DIVIDER)).build(),
            columns
        );
    }

    private void renderAlignedColumns(List<ScreenElement> elements, String screenId, Player player,
                                      List<Component> rows, int perRow, boolean renderExpanded) {
        for (int i = 0; i < elements.size(); i += perRow) {
            List<ScreenElement> rowElements = elements.subList(i, Math.min(i + perRow, elements.size()));
            List<Component> cells = new ArrayList<>();
            int maxWidth = 0;
            for (ScreenElement element : rowElements) {
                Component cell = renderElement(element, screenId, player);
                cells.add(cell);
                maxWidth = Math.max(maxWidth, plainWidth(cell));
            }
            List<Component> paddedCells = new ArrayList<>();
            for (int k = 0; k < cells.size(); k++) {
                Component cell = cells.get(k);
                if (k < cells.size() - 1) {
                    int pad = maxWidth - plainWidth(cell);
                    if (pad > 0) {
                        cell = Component.textOfChildren(cell, Component.text(" ".repeat(pad)));
                    }
                }
                paddedCells.add(cell);
            }
            rows.add(joinColumns(paddedCells));
            rows.add(Component.empty());
            if (renderExpanded) {
                for (ScreenElement element : rowElements) {
                    renderExpandedChildren(element, screenId, player, rows, 1);
                }
            }
        }
    }

    private int plainWidth(Component component) {
        return PLAIN.serialize(component).length();
    }

    private Component buildPageNavigation(String screenId, int currentPage, int totalPages) {
        List<Component> parts = new ArrayList<>();

        if (currentPage > 0) {
            parts.add(MM.deserialize("<gray>[<white>Previous<gray>]")
                .clickEvent(ClickEvent.runCommand("/progressify:page " + screenId + " " + (currentPage - 1))));
        } else {
            parts.add(MM.deserialize("<dark_gray>[Previous]"));
        }

        parts.add(MM.deserialize("<gray> Page <white>" + (currentPage + 1) + "<gray>/<white>" + totalPages + " "));

        if (currentPage < totalPages - 1) {
            parts.add(MM.deserialize("<gray>[<white>Next<gray>]")
                .clickEvent(ClickEvent.runCommand("/progressify:page " + screenId + " " + (currentPage + 1))));
        } else {
            parts.add(MM.deserialize("<dark_gray>[Next]"));
        }

        return Component.join(
            JoinConfiguration.builder().separator(Component.empty()).build(),
            parts.toArray(new Component[0])
        );
    }

    private void renderWithChildren(ScreenElement element, String screenId, Player player, List<Component> rows, int depth) {
        rows.add(renderElement(element, screenId, player));
        rows.add(Component.empty());
        renderExpandedChildren(element, screenId, player, rows, depth + 1);
    }

    private void renderExpandedChildren(ScreenElement parent, String screenId, Player player, List<Component> rows, int depth) {
        if (!parent.isExpanded() || parent.getChildren().isEmpty()) return;
        String indent = "    ".repeat(depth);
        for (ScreenElement child : parent.getChildren()) {
            Component rendered = renderElement(child, screenId, player);
            rows.add(Component.join(
                JoinConfiguration.builder().separator(Component.empty()).build(),
                MM.deserialize(indent), rendered
            ));
            rows.add(Component.empty());
            renderExpandedChildren(child, screenId, player, rows, depth + 1);
        }
    }

    private Component renderElement(ScreenElement element, String screenId, Player player) {
        return switch (element.getType()) {
            case BUTTON -> renderButton(element, screenId, player);
            case TEXT -> renderText(element);
            case PLACEHOLDER_TEXT -> renderPlaceholderText(element, player);
            case PROGRESS_BAR -> renderProgressBar(element, player);
            case SEPARATOR -> MM.deserialize("<dark_gray>───────────────────────────────────────");
            case EXPANDABLE_SECTION -> renderExpandableSection(element, screenId);
        };
    }

    private Component renderButton(ScreenElement element, String screenId, Player player) {
        Component content;
        String textContent = element.getText() != null ? element.getText() : "Button";
        if (element.getIcon() != null && !element.getIcon().isEmpty()) {
            String iconLabel = Icons.hasGlyph(element.getIcon())
                ? Icons.glyph(element.getIcon())
                : prettifyIcon(element.getIcon());
            Component icon = MM.deserialize("<gold><bold>" + iconLabel + "</bold></gold>")
                .hoverEvent(HoverEvent.showText(MM.deserialize("<gray>" + element.getIcon() + "</gray>")));
            Component dot = MM.deserialize("<gray> • </gray>");
            Component text = MM.deserialize(textContent);
            content = Component.textOfChildren(icon, dot, text);
        } else {
            content = MM.deserialize(textContent);
        }
        if (element.isTask()) {
            content = Component.textOfChildren(content, renderTaskProgress(element, player));
        }
        if (element.getAction() != null) {
            if (element.getAction().getType() == ActionType.OPEN_SCREEN) {
                Component categoryProgress = renderCategoryProgress(player, element.getAction().getValue());
                if (categoryProgress != null) {
                    content = Component.textOfChildren(content, categoryProgress);
                }
            }
            content = content.clickEvent(ClickEvent.runCommand(
                "/progressify:action " + screenId + " " + element.getId()
            ));
        }
        return content;
    }

    private Component renderCategoryProgress(Player player, String targetScreenId) {
        Screen target = plugin.getScreenStorage().getScreen(targetScreenId);
        if (target == null) return null;
        boolean hasTasks = false;
        for (ScreenElement element : target.getElements()) {
            if (element.isTask()) {
                hasTasks = true;
                break;
            }
        }
        if (!hasTasks) return null;
        TaskManager taskManager = plugin.getTaskManager();
        int completed = taskManager.getCategoryCompletedCount(player, targetScreenId);
        int total = taskManager.getCategoryTaskCount(targetScreenId);
        double percent = taskManager.getCategoryPercent(player, targetScreenId);
        String tag = percent >= 100.0
            ? "<green> [✔ <white>" + completed + "<dark_gray>/</dark_gray><white>" + total + "<green>]</green>"
            : "<dark_gray> [</dark_gray><yellow>" + String.format("%.0f", percent) + "%</yellow><dark_gray>]</dark_gray>";
        Component progress = MM.deserialize(tag);
        return progress.hoverEvent(HoverEvent.showText(MM.deserialize(
            "<gray>" + completed + "<dark_gray>/</dark_gray><white>" + total + "<gray> tasks complete"
        )));
    }

    private Component renderTaskProgress(ScreenElement element, Player player) {
        TaskManager taskManager = plugin.getTaskManager();
        String taskId = element.getId();
        long current = taskManager.getProgress(player, taskId);
        int target = element.getTaskTarget();
        if (current >= target) {
            return MM.deserialize("<green> ✔ <white>" + current + "</white><dark_gray>/</dark_gray><white>" + target + "</white></green>");
        }
        double percent = target > 0 ? current * 100.0 / target : 0.0;
        int barLength = 6;
        int filled = (int) Math.round(barLength * percent / 100.0);
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < barLength; i++) {
            bar.append(i < filled ? "█" : "░");
        }
        return MM.deserialize("<dark_gray> [</dark_gray><gray>" + bar + "</gray> <white>" + current
            + "</white><dark_gray>/</dark_gray><white>" + target + "</white><dark_gray>]</dark_gray>");
    }

    private Component renderText(ScreenElement element) {
        if (element.getText() == null || element.getText().isEmpty()) {
            return Component.empty();
        }
        return MM.deserialize(element.getText());
    }

    private Component renderPlaceholderText(ScreenElement element, Player player) {
        String raw = element.getText() != null ? element.getText() : "";
        String resolved = placeholderManager.resolve(player, raw);
        return MM.deserialize(resolved);
    }

    private Component renderProgressBar(ScreenElement element, Player player) {
        int length = Math.max(5, Math.min(40, element.getBarLength()));
        double percent = 0.0;
        if (element.getPlaceholder() != null && !element.getPlaceholder().isEmpty()) {
            percent = placeholderManager.resolveDouble(player, element.getPlaceholder());
        }
        percent = Math.max(0.0, Math.min(1.0, percent / 100.0));
        int filled = (int) Math.round(length * percent);
        String filledChar = element.getFilledChar() != null ? element.getFilledChar() : "█";
        String emptyChar = element.getEmptyChar() != null ? element.getEmptyChar() : "░";
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < length; i++) {
            bar.append(i < filled ? filledChar : emptyChar);
        }
        String result = "<gray>" + bar;
        if (element.isShowPercentage()) {
            result += " <yellow>" + String.format("%.0f", percent * 100) + "%</yellow>";
        }
        return MM.deserialize(result);
    }

    private Component renderExpandableSection(ScreenElement element, String screenId) {
        String prefix = element.isExpanded() ? "<gold>▼ </gold>" : "<gray>➜ </gray>";
        String textContent = element.getText() != null ? element.getText() : "Section";
        Component text = MM.deserialize(prefix + textContent);
        text = text.clickEvent(ClickEvent.runCommand(
            "/progressify:toggle " + screenId + " " + element.getId()
        ));
        return text;
    }

    static String prettifyIcon(String material) {
        String[] words = material.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (i > 0) sb.append(" ");
            String word = words[i];
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }
}
