package com.progressify.hook;

import com.progressify.ProgressifyPlugin;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class VaultHook {
    private final ProgressifyPlugin plugin;
    private Economy economy;

    public VaultHook(ProgressifyPlugin plugin) {
        this.plugin = plugin;
        if (plugin.getServer().getPluginManager().isPluginEnabled("Vault")) {
            RegisteredServiceProvider<Economy> provider = plugin.getServer().getServicesManager()
                .getRegistration(Economy.class);
            if (provider != null) {
                this.economy = provider.getProvider();
                plugin.getLogger().info("Vault economy hooked: " + economy.getName());
            }
        }
    }

    public boolean isEnabled() {
        return economy != null;
    }

    public double getBalance(Player player) {
        try {
            return economy.getBalance(player);
        } catch (Exception e) {
            return 0.0;
        }
    }

    public void deposit(Player player, double amount) {
        economy.depositPlayer(player, amount);
    }
}
