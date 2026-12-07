package dev.zennbu.nexuscontrol;

import dev.zennbu.nexuscontrol.data.ActivityLog;
import dev.zennbu.nexuscontrol.data.AuditStore;
import dev.zennbu.nexuscontrol.data.SessionStore;
import dev.zennbu.nexuscontrol.data.SafeConfigManager;
import dev.zennbu.nexuscontrol.data.BackupManager;
import dev.zennbu.nexuscontrol.data.AutomationManager;
import dev.zennbu.nexuscontrol.listener.MaintenanceListener;
import dev.zennbu.nexuscontrol.listener.ChatInputListener;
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
    private BackupManager backupManager;
    private AutomationManager automationManager;
    private ChatInputListener chatInputListener;
    private final ActivityLog activityLog = new ActivityLog();
    private long enabledAt;

    @Override public void onEnable() {
        enabledAt = System.currentTimeMillis();
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().severe("Could not create plugin data folder."); getServer().getPluginManager().disablePlugin(this); return;
        }
        saveDefaultConfig();
        getConfig().addDefault("maintenance.enabled", false);
        getConfig().addDefault("automation.enabled", false);
        getConfig().addDefault("automation.interval-minutes", 60);
        getConfig().addDefault("automation.action", "clear-weather");
        getConfig().options().copyDefaults(true);
        saveConfig();
        try {
            sessionStore = new SessionStore(new File(getDataFolder(), "sessions.db")); sessionStore.initialize();
            auditStore = new AuditStore(new File(getDataFolder(), "audit.db")); auditStore.initialize();
            safeConfigManager = new SafeConfigManager(getServer().getWorldContainer());
            backupManager = new BackupManager(this);
            automationManager = new AutomationManager(this);
        } catch (SQLException | IOException ex) {
            getLogger().severe("Database initialization failed: " + ex.getMessage()); getServer().getPluginManager().disablePlugin(this); return;
        }
        Bukkit.getPluginManager().registerEvents(new PlayerSessionListener(this, sessionStore), this);
        Bukkit.getPluginManager().registerEvents(new MaintenanceListener(this), this);
        automationManager.start();
        Bukkit.getPluginManager().registerEvents(new PlayerActivityListener(this), this);
        chatInputListener = new ChatInputListener(this);
        Bukkit.getPluginManager().registerEvents(chatInputListener, this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);
        getLogger().info("NexusControl enabled. Session history is persistent; player activity is memory-only.");
    }

    @Override public void onDisable() {
        if (automationManager != null) automationManager.stop();
        if (sessionStore != null) sessionStore.close();
        if (auditStore != null) auditStore.close();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("ncfile")) return handleFileCommand(sender, args);
        if (command.getName().equalsIgnoreCase("ncbackup")) {
            if (!sender.hasPermission("nexuscontrol.backup")) { sender.sendMessage(ChatColor.RED + "No permission."); return true; }
            if (args.length == 2 && args[0].equalsIgnoreCase("stage")) {
                backupManager.stageRestore(args[1], sender);
                return true;
            }
            if (args.length != 1 || !args[0].equalsIgnoreCase("create")) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /ncbackup create OR /ncbackup stage <backup-file.zip>"); return true;
            }
            backupManager.create(sender);
            sender.sendMessage(ChatColor.YELLOW + "Backup started asynchronously.");
            try { auditStore.record(sender instanceof Player p ? p.getUniqueId() : null, sender.getName(), "BACKUP_STARTED", "plugins directory snapshot"); }
            catch (SQLException ex) { getLogger().warning("Backup audit failed: " + ex.getMessage()); }
            return true;
        }
        if (command.getName().equalsIgnoreCase("ncsearch")) {
            if (!sender.hasPermission("nexuscontrol.search")) { sender.sendMessage(ChatColor.RED + "No permission."); return true; }
            if (args.length == 0) { sender.sendMessage(ChatColor.YELLOW + "Usage: /ncsearch <keyword>"); return true; }
            String query = String.join(" ", args).toLowerCase(java.util.Locale.ROOT);
            int found = 0;
            sender.sendMessage(ChatColor.GOLD + "NexusControl search: " + query);
            for (Player online : Bukkit.getOnlinePlayers()) if (online.getName().toLowerCase(java.util.Locale.ROOT).contains(query)) {
                sender.sendMessage(ChatColor.AQUA + "Player: " + online.getName() + ChatColor.GRAY + " — " + online.getWorld().getName()); found++;
            }
            for (var world : Bukkit.getWorlds()) if (world.getName().toLowerCase(java.util.Locale.ROOT).contains(query)) {
                sender.sendMessage(ChatColor.GREEN + "World: " + world.getName()); found++;
            }
            try {
                for (var entry : auditStore.recent(100)) if ((entry.actor() + " " + entry.action() + " " + entry.detail()).toLowerCase(java.util.Locale.ROOT).contains(query)) {
                    sender.sendMessage(ChatColor.YELLOW + "Audit: " + entry.action() + " by " + entry.actor() + " — " + entry.detail());
                    if (++found >= 20) break;
                }
                for (String folder : safeConfigManager.listConfigs()) if (folder.toLowerCase(java.util.Locale.ROOT).contains(query)) {
                    sender.sendMessage(ChatColor.LIGHT_PURPLE + "Plugin config: " + folder); found++;
                }
            } catch (Exception ex) { getLogger().warning("Search failed: " + ex.getMessage()); }
            if (found == 0) sender.sendMessage(ChatColor.GRAY + "No matches found.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("ncauto")) {
            if (!sender.hasPermission("nexuscontrol.automation")) { sender.sendMessage(ChatColor.RED + "No permission."); return true; }
            if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
                sender.sendMessage(ChatColor.GOLD + "Automation: " + (automationManager.isEnabled() ? "ENABLED" : "DISABLED") + " | every " + automationManager.interval() + "m | action: " + automationManager.action());
                sender.sendMessage(ChatColor.YELLOW + "/ncauto enable|disable|interval <5-1440>|action <clear-weather|day|night|notice>");
                return true;
            }
            try {
                switch (args[0].toLowerCase()) {
                    case "enable" -> automationManager.setEnabled(true);
                    case "disable" -> automationManager.setEnabled(false);
                    case "interval" -> { if (args.length != 2) throw new IllegalArgumentException("Use /ncauto interval <5-1440>."); automationManager.setInterval(Long.parseLong(args[1])); }
                    case "action" -> { if (args.length != 2) throw new IllegalArgumentException("Use /ncauto action <clear-weather|day|night|notice>."); automationManager.setAction(args[1].toLowerCase()); }
                    default -> throw new IllegalArgumentException("Unknown option. Use /ncauto status.");
                }
                try { auditStore.record(sender instanceof Player p ? p.getUniqueId() : null, sender.getName(), "AUTOMATION_CONFIG", String.join(" ", args)); }
                catch (SQLException ex) { getLogger().warning("Automation audit failed: " + ex.getMessage()); }
                sender.sendMessage(ChatColor.GREEN + "Automation settings saved.");
            } catch (IllegalArgumentException ex) { sender.sendMessage(ChatColor.RED + ex.getMessage()); }
            return true;
        }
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
    public BackupManager getBackupManager() { return backupManager; }
    public AutomationManager getAutomationManager() { return automationManager; }
    public ChatInputListener getChatInputListener() { return chatInputListener; }
    public boolean isMaintenanceEnabled() { return getConfig().getBoolean("maintenance.enabled", false); }
    public void setMaintenanceEnabled(boolean enabled) { getConfig().set("maintenance.enabled", enabled); saveConfig(); }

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
