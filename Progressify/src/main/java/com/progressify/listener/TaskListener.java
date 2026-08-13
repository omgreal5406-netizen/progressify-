package com.progressify.listener;

import com.progressify.ProgressifyPlugin;
import com.progressify.model.TaskType;
import com.progressify.rank.RankManager;
import com.progressify.task.TaskManager;
import org.bukkit.World;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TaskListener implements Listener {
    private final ProgressifyPlugin plugin;
    private final TaskManager taskManager;
    private final RankManager rankManager;
    private final Map<UUID, String> lastBiome = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastBiomeCheck = new ConcurrentHashMap<>();

    public TaskListener(ProgressifyPlugin plugin) {
        this.plugin = plugin;
        this.taskManager = plugin.getTaskManager();
        this.rankManager = plugin.getRankManager();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJoin(PlayerJoinEvent event) {
        taskManager.onJoin(event.getPlayer());
        rankManager.loadRankAsync(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onQuit(PlayerQuitEvent event) {
        taskManager.onQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        taskManager.incrementForType(event.getEntity(), TaskType.CUSTOM, "DEATH", 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        taskManager.incrementForType(event.getPlayer(), TaskType.BLOCK_BREAK,
            event.getBlock().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        taskManager.incrementForType(event.getPlayer(), TaskType.BLOCK_PLACE,
            event.getBlockPlaced().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        org.bukkit.Location from = event.getFrom();
        org.bukkit.Location to = event.getTo();
        if (to == null || !from.getWorld().equals(to.getWorld())) return;
        double delta = from.distance(to);
        if (delta < 0.25) return;

        Entity vehicle = player.getVehicle();
        long blocks = Math.round(delta);
        if (vehicle instanceof Boat) {
            taskManager.incrementForType(player, TaskType.DISTANCE_BOAT, "*", blocks);
        } else if (to.getWorld().getEnvironment() == World.Environment.NETHER) {
            taskManager.incrementForType(player, TaskType.DISTANCE_NETHER, "*", blocks);
        } else if (player.isOnGround() && !player.isFlying()) {
            taskManager.incrementForType(player, TaskType.DISTANCE_WALKED, "*", blocks);
        }

        if (delta < 1.0) return;
        long now = System.currentTimeMillis();
        Long lastCheck = lastBiomeCheck.get(player.getUniqueId());
        if (lastCheck != null && now - lastCheck < 500) return;
        lastBiomeCheck.put(player.getUniqueId(), now);
        String biome = to.getBlock().getBiome().name();
        String previous = lastBiome.get(player.getUniqueId());
        if (!biome.equals(previous)) {
            lastBiome.put(player.getUniqueId(), biome);
            taskManager.incrementForType(player, TaskType.BIOME_DISCOVER, biome, 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (!(entity.getLastDamageCause() != null && entity.getLastDamageCause().getEntity() instanceof Player killer)) {
            return;
        }
        if (entity instanceof Player) {
            taskManager.incrementForType(killer, TaskType.PLAYER_KILL, "*", 1);
            return;
        }
        String typeName = entity.getType().name();
        taskManager.incrementForType(killer, TaskType.MOB_KILL, typeName, 1);
        if (isHostile(entity)) {
            taskManager.incrementForType(killer, TaskType.MOB_KILL, "HOSTILE", 1);
        }
    }

    private boolean isHostile(Entity entity) {
        return entity instanceof Monster || entity instanceof Slime
            || entity instanceof Phantom || entity instanceof Ghast;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player player)) return;
        taskManager.incrementForType(player, TaskType.ANIMAL_BREED, event.getEntity().getType().name(), 1);
        taskManager.incrementForType(player, TaskType.ANIMAL_BREED, "ANIMAL", 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack result = event.getRecipe().getResult();
        if (result == null) return;
        taskManager.incrementForType(player, TaskType.ITEM_CRAFT, result.getType().name(), result.getAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmelt(FurnaceExtractEvent event) {
        taskManager.incrementForType(event.getPlayer(), TaskType.ITEM_SMELT,
            event.getItemType().name(), event.getItemAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        taskManager.incrementForType(event.getPlayer(), TaskType.ITEM_CONSUME,
            event.getItem().getType().name(), event.getItem().getAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack item = event.getItem().getItemStack();
        taskManager.incrementForType(player, TaskType.ITEM_OBTAIN, item.getType().name(), item.getAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            taskManager.incrementForType(event.getPlayer(), TaskType.FISH_CAUGHT, "*", 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrade(io.papermc.paper.event.player.PlayerTradeEvent event) {
        taskManager.incrementForType(event.getPlayer(), TaskType.VILLAGER_TRADE, "*", 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLocate(PlayerCommandPreprocessEvent event) {
        String msg = event.getMessage().toLowerCase();
        if (!msg.startsWith("/locate")) return;
        String[] parts = msg.split("\\s+");
        String structure = "*";
        if (parts.length >= 2 && (parts[1].equals("structure") || parts[1].equals("biome"))) {
            if (parts.length >= 3) structure = parts[2];
        } else if (parts.length >= 2) {
            structure = parts[1];
        }
        taskManager.incrementForType(event.getPlayer(), TaskType.STRUCTURE_DISCOVER, structure, 1);
        taskManager.incrementForType(event.getPlayer(), TaskType.STRUCTURE_DISCOVER, "*", 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        taskManager.incrementForType(event.getPlayer(), TaskType.ADVANCEMENT,
            event.getAdvancement().getKey().getKey(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPotion(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        EntityPotionEffectEvent.Action action = event.getAction();
        if (action != EntityPotionEffectEvent.Action.ADDED
            && action != EntityPotionEffectEvent.Action.CHANGED) return;
        PotionEffect effect = event.getNewEffect();
        if (effect == null) return;
        taskManager.incrementForType(player, TaskType.POTION_EFFECT_GAIN, effect.getType().getKey().getKey(), 1);
    }
}
