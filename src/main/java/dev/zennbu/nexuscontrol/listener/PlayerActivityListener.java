package dev.zennbu.nexuscontrol.listener;

import dev.zennbu.nexuscontrol.NexusControl;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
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
        plugin.getActivityLog().add(e.getPlayer().getName(), "KICK", e.getReason());
    }
}