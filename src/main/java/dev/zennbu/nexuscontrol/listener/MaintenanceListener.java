package dev.zennbu.nexuscontrol.listener;

import dev.zennbu.nexuscontrol.NexusControl;
import org.bukkit.ChatColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;

public final class MaintenanceListener implements Listener {
    private final NexusControl plugin;
    public MaintenanceListener(NexusControl plugin) { this.plugin = plugin; }

    @EventHandler
    public void onLogin(PlayerLoginEvent event) {
        if (plugin.isMaintenanceEnabled() && !event.getPlayer().hasPermission("nexuscontrol.maintenance.bypass")) {
            event.disallow(PlayerLoginEvent.Result.KICK_OTHER,
                    ChatColor.RED + "Server is currently under maintenance. Please try again later.");
        }
    }
}
