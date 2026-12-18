package com.server.teamantidupe;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TeamAntiDupe extends JavaPlugin implements Listener {

    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_MS = 3000L; // 3 seconds

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("TeamAntiDupe enabled!");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String msg = event.getMessage().toLowerCase().trim();

        // Check if the player is running any /team command (including namespaced like /teams:team)
        if (!msg.startsWith("/team") && !msg.startsWith("/teams:")) {
            return;
        }

        // 1. Block command if player has any non-player inventory GUI open (UI Utils exploit)
        InventoryType openType = player.getOpenInventory().getType();
        if (openType != InventoryType.CRAFTING && openType != InventoryType.CREATIVE) {
            event.setCancelled(true);
            player.closeInventory();
            player.sendMessage(Component.text("You cannot use team commands while a GUI is open.", NamedTextColor.RED));
            return;
        }

        // 2. Enforce a 3-second cooldown to prevent rapid re-opening desyncs
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(uuid)) {
            long elapsed = now - cooldowns.get(uuid);
            if (elapsed < COOLDOWN_MS) {
                event.setCancelled(true);
                player.sendMessage(Component.text("Please wait before using this command again.", NamedTextColor.RED));
                return;
            }
        }
        cooldowns.put(uuid, now);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        event.getPlayer().closeInventory();
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onKick(PlayerKickEvent event) {
        event.getPlayer().closeInventory();
        cooldowns.remove(event.getPlayer().getUniqueId());
    }
}
