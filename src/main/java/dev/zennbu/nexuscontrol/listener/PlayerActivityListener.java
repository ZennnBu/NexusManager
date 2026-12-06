package dev.zennbu.nexuscontrol.listener;

import dev.zennbu.nexuscontrol.NexusControl;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerActivityListener implements Listener {
    private final NexusControl plugin;
    public PlayerActivityListener(NexusControl plugin) { this.plugin = plugin; }

    @EventHandler public void onCommand(PlayerCommandPreprocessEvent e) {
        String command = e.getMessage().split(" ", 2)[0].toLowerCase();
        plugin.getActivityLog().add(e.getPlayer().getName(), "COMMAND", command);
    }
    @EventHandler public void onJoin(PlayerJoinEvent e) {
        plugin.getActivityLog().add(e.getPlayer().getName(), "JOIN", "Joined server");
    }
    @EventHandler public void onQuit(PlayerQuitEvent e) {
        plugin.getActivityLog().add(e.getPlayer().getName(), "LEAVE", "Left server");
    }
    @EventHandler public void onKick(PlayerKickEvent e) {
        plugin.getActivityLog().add(e.getPlayer().getName(), "KICK", "Kicked: " + safeReason(e.getReason()));
    }
    @EventHandler public void onBlockBreak(BlockBreakEvent e) {
        plugin.getActivityLog().add(e.getPlayer().getName(), "BLOCK_BREAK",
                e.getBlock().getType() + " at " + location(e.getBlock().getLocation()));
    }
    @EventHandler public void onBlockPlace(BlockPlaceEvent e) {
        plugin.getActivityLog().add(e.getPlayer().getName(), "BLOCK_PLACE",
                e.getBlockPlaced().getType() + " at " + location(e.getBlockPlaced().getLocation()));
    }
    @EventHandler public void onDeath(PlayerDeathEvent e) {
        plugin.getActivityLog().add(e.getEntity().getName(), "DEATH",
                e.getDeathMessage() == null ? "Died" : safeReason(e.getDeathMessage()));
    }

    private String location(Location l) {
        return l.getWorld().getName() + " " + l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ();
    }
    private String safeReason(String value) {
        if (value == null) return "unknown";
        return value.length() > 120 ? value.substring(0, 120) : value;
    }
}