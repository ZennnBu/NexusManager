package dev.zennbu.nexuscontrol.listener;

import dev.zennbu.nexuscontrol.NexusControl;
import dev.zennbu.nexuscontrol.data.SessionStore;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.sql.SQLException;

public final class PlayerSessionListener implements Listener {
    private final NexusControl plugin;
    private final SessionStore store;

    public PlayerSessionListener(NexusControl plugin, SessionStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        record(event.getPlayer().getUniqueId(), event.getPlayer().getName(), "JOIN");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        record(event.getPlayer().getUniqueId(), event.getPlayer().getName(), "LEAVE");
    }

    private void record(java.util.UUID uuid, String name, String type) {
        try {
            store.record(uuid, name, type, System.currentTimeMillis());
        } catch (SQLException exception) {
            plugin.getLogger().warning("Could not save player session event: " + exception.getMessage());
        }
    }
}
