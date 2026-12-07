package dev.zennbu.nexuscontrol;

import dev.zennbu.nexuscontrol.data.ActivityLog;
import dev.zennbu.nexuscontrol.data.AuditStore;
import dev.zennbu.nexuscontrol.data.SessionStore;
import dev.zennbu.nexuscontrol.data.SafeConfigManager;
import java.io.IOException;
import dev.zennbu.nexuscontrol.gui.DashboardHolder;
import dev.zennbu.nexuscontrol.listener.MenuListener;
import dev.zennbu.nexuscontrol.listener.PlayerActivityListener;
import dev.zennbu.nexuscontrol.listener.PlayerSessionListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.sql.SQLException;

public final class NexusControl extends JavaPlugin {
    private SessionStore sessionStore;
    private AuditStore auditStore;
    private SafeConfigManager safeConfigManager;
    private final ActivityLog activityLog = new ActivityLog();
    private long enabledAt;

    @Override public void onEnable() {
        enabledAt = System.currentTimeMillis();
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().severe("Could not create plugin data folder."); getServer().getPluginManager().disablePlugin(this); return;
        }
        try {
            sessionStore = new SessionStore(new File(getDataFolder(), "sessions.db")); sessionStore.initialize();
            auditStore = new AuditStore(new File(getDataFolder(), "audit.db")); auditStore.initialize();
            safeConfigManager = new SafeConfigManager(getServer().getWorldContainer());
        } catch (SQLException | IOException ex) {
            getLogger().severe("Database initialization failed: " + ex.getMessage()); getServer().getPluginManager().disablePlugin(this); return;
        }
        Bukkit.getPluginManager().registerEvents(new PlayerSessionListener(this, sessionStore), this);
        Bukkit.getPluginManager().registerEvents(new PlayerActivityListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);
        getLogger().info("NexusControl enabled. Session history is persistent; player activity is memory-only.");
    }

    @Override public void onDisable() {
        if (sessionStore != null) sessionStore.close();
        if (auditStore != null) auditStore.close();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("ncfile")) return handleFileCommand(sender, args);
        if (command.getName().equalsIgnoreCase("ncconsole")) {
            if (!(sender instanceof Player consoleUser) || !consoleUser.hasPermission("nexuscontrol.console")) {
                sender.sendMessage(ChatColor.RED + "No permission.");
                return true;
            }
            if (args.length == 0) {
                consoleUser.sendMessage(ChatColor.YELLOW + "Usage: /ncconsole <server-command>");
                return true;
            }
            String raw = String.join(" ", args);
            if (raw.startsWith("/") || raw.toLowerCase().contains("nexuscontrol")) {
                consoleUser.sendMessage(ChatColor.RED + "That command is blocked from this console shortcut.");
                return true;
            }
            activityLog.add(consoleUser.getName(), "CONSOLE_COMMAND", raw.split(" ", 2)[0]);
            try {
                auditStore.record(consoleUser.getUniqueId(), consoleUser.getName(), "CONSOLE_COMMAND", raw.split(" ", 2)[0]);
            } catch (SQLException ex) {
                getLogger().warning("Could not write console audit event: " + ex.getMessage());
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), raw);
            consoleUser.sendMessage(ChatColor.GREEN + "Command dispatched to server console.");
            return true;
        }
        if (!(sender instanceof Player player)) { sender.sendMessage("Use this command in-game."); return true; }
        if (!player.hasPermission("nexuscontrol.admin")) { player.sendMessage(ChatColor.RED + "No permission."); return true; }
        player.openInventory(createDashboard());
        return true;
    }


    private boolean handleFileCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("nexuscontrol.files")) {
            sender.sendMessage(ChatColor.RED + "No permission.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.YELLOW + "/ncfile list");
            sender.sendMessage(ChatColor.YELLOW + "/ncfile view <plugin-folder>");
            sender.sendMessage(ChatColor.YELLOW + "/ncfile set <plugin-folder> <yaml.path> <value>");
            return true;
        }
        try {
            if (args[0].equalsIgnoreCase("list")) {
                var names = safeConfigManager.listConfigs();
                sender.sendMessage(ChatColor.GOLD + "Approved plugin configs (" + names.size() + "): " + String.join(", ", names));
                return true;
            }
            if (args[0].equalsIgnoreCase("view") && args.length == 2) {
                var lines = safeConfigManager.viewKeys(args[1]);
                sender.sendMessage(ChatColor.GOLD + "Config keys for " + args[1] + " (secrets redacted):");
                for (String line : lines) sender.sendMessage(ChatColor.GRAY + line);
                return true;
            }
            if (args[0].equalsIgnoreCase("set") && args.length >= 4) {
                String value = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
                safeConfigManager.setValue(args[1], args[2], value);
                auditStore.record(sender instanceof Player p ? p.getUniqueId() : null,
                        sender.getName(), "YAML_CONFIG_EDIT", args[1] + " :: " + args[2]);
                sender.sendMessage(ChatColor.GREEN + "Saved " + args[1] + " config. Backup: config.yml.nexuscontrol.bak");
                sender.sendMessage(ChatColor.YELLOW + "The target plugin may need a restart to load the new setting.");
                return true;
            }
        } catch (IllegalArgumentException | IOException ex) {
            sender.sendMessage(ChatColor.RED + "File operation blocked: " + ex.getMessage());
            return true;
        } catch (SQLException ex) {
            sender.sendMessage(ChatColor.RED + "Saved, but audit logging failed: " + ex.getMessage());
            return true;
        }
        sender.sendMessage(ChatColor.RED + "Invalid syntax. Use /ncfile help.");
        return true;
    }

    public SafeConfigManager getSafeConfigManager() { return safeConfigManager; }

    public Inventory createDashboard() {
        Inventory inv = Bukkit.createInventory(new DashboardHolder(), 54, ChatColor.DARK_PURPLE + "NexusControl");
        DashboardHolder.populate(inv);
        return inv;
    }
    public SessionStore getSessionStore() { return sessionStore; }
    public AuditStore getAuditStore() { return auditStore; }
    public ActivityLog getActivityLog() { return activityLog; }
    public String uptime() {
        long seconds = Math.max(0, (System.currentTimeMillis() - enabledAt) / 1000);
        return (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m " + (seconds % 60) + "s";
    }
}
