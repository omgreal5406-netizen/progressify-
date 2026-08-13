package com.progressify.placeholder;

import com.progressify.ProgressifyPlugin;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;

public class PlaceholderManager {
    private final ProgressifyPlugin plugin;
    private boolean papiEnabled = false;

    public PlaceholderManager(ProgressifyPlugin plugin) {
        this.plugin = plugin;
        this.papiEnabled = plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI");
        if (papiEnabled) {
            plugin.getLogger().info("PlaceholderAPI hooked.");
        }
    }

    public String resolve(Player player, String text) {
        if (text == null) return "";
        if (papiEnabled) {
            return PlaceholderAPI.setPlaceholders(player, text);
        }
        return text;
    }

    public boolean isPapiEnabled() {
        return papiEnabled;
    }

    public void registerInternalPlaceholders() {
        if (!papiEnabled) return;
        new InternalPlaceholders(plugin).register();
    }

    public double resolveDouble(Player player, String placeholder) {
        String resolved = resolve(player, placeholder);
        try {
            return Double.parseDouble(resolved.replaceAll("[^0-9.]", ""));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
