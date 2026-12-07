package dev.zennbu.nexuscontrol.listener;

import dev.zennbu.nexuscontrol.NexusControl;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatInputListener implements Listener {
    private final NexusControl plugin;
    private final Map<UUID, PendingEdit> pending = new ConcurrentHashMap<>();

    public ChatInputListener(NexusControl plugin) { this.plugin = plugin; }

    public void requestEdit(Player player, String pluginFolder, String key) {
        pending.put(player.getUniqueId(), new PendingEdit(pluginFolder, key));
        player.closeInventory();
        player.sendMessage(ChatColor.GOLD + "YAML editor: " + ChatColor.AQUA + pluginFolder + " -> " + key);
        player.sendMessage(ChatColor.YELLOW + "Chat mein new value bhejo. Cancel karne ke liye 'cancel' likho.");
        player.sendMessage(ChatColor.GRAY + "Boolean/number/null values supported; text as-is save hoga.");
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        PendingEdit edit = pending.remove(event.getPlayer().getUniqueId());
        if (edit == null) return;
        event.setCancelled(true);
        String value = event.getMessage();
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (value.equalsIgnoreCase("cancel")) {
                player.sendMessage(ChatColor.YELLOW + "YAML edit cancelled.");
                return;
            }
            if (!player.hasPermission("nexuscontrol.files")) {
                player.sendMessage(ChatColor.RED + "Permission missing; edit cancelled.");
                return;
            }
            try {
                plugin.getSafeConfigManager().setValue(edit.pluginFolder(), edit.key(), value);
                plugin.getAuditStore().record(player.getUniqueId(), player.getName(), "YAML_CONFIG_EDIT",
                        edit.pluginFolder() + " :: " + edit.key());
                player.sendMessage(ChatColor.GREEN + "Saved " + edit.pluginFolder() + " config.");
                player.sendMessage(ChatColor.YELLOW + "A .nexuscontrol.bak copy was created. Restart target plugin if required.");
            } catch (Exception ex) {
                player.sendMessage(ChatColor.RED + "Could not save config: " + ex.getMessage());
                plugin.getLogger().warning("GUI YAML edit failed: " + ex.getMessage());
            }
        });
    }

    private record PendingEdit(String pluginFolder, String key) { }
}
