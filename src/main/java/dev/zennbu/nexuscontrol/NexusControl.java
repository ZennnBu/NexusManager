package dev.zennbu.nexuscontrol;

import dev.zennbu.nexuscontrol.data.SessionStore;
import dev.zennbu.nexuscontrol.gui.DashboardHolder;
import dev.zennbu.nexuscontrol.listener.PlayerSessionListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.SQLException;

public final class NexusControl extends JavaPlugin {
    private SessionStore sessionStore;

    @Override
    public void onEnable() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().severe("Could not create plugin data folder.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        try {
            sessionStore = new SessionStore(new File(getDataFolder(), "sessions.db"));
            sessionStore.initialize();
        } catch (SQLException exception) {
            getLogger().severe("Could not initialize session database: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(new PlayerSessionListener(this, sessionStore), this);
        getLogger().info("NexusControl enabled. Persistent join/leave tracking is active.");
    }

    @Override
    public void onDisable() {
        if (sessionStore != null) {
            sessionStore.close();
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command must be used in-game.");
            return true;
        }
        if (!player.hasPermission("nexuscontrol.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use NexusControl.");
            return true;
        }
        player.openInventory(Bukkit.createInventory(new DashboardHolder(), 54, ChatColor.DARK_PURPLE + "NexusControl"));
        DashboardHolder.populate(player.getOpenInventory().getTopInventory());
        return true;
    }

    public SessionStore getSessionStore() {
        return sessionStore;
    }
}
