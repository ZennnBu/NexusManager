package dev.zennbu.nexuscontrol.data;

import dev.zennbu.nexuscontrol.NexusControl;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitTask;

public final class AutomationManager {
    private final NexusControl plugin;
    private BukkitTask task;

    public AutomationManager(NexusControl plugin) { this.plugin = plugin; }

    public void start() {
        stop();
        if (!plugin.getConfig().getBoolean("automation.enabled", false)) return;
        long minutes = Math.max(5, Math.min(1440, plugin.getConfig().getLong("automation.interval-minutes", 60)));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::runAction, minutes * 1200L, minutes * 1200L);
        plugin.getLogger().info("Automation scheduled every " + minutes + " minutes.");
    }

    public void stop() {
        if (task != null) { task.cancel(); task = null; }
    }

    public void setEnabled(boolean enabled) {
        plugin.getConfig().set("automation.enabled", enabled);
        plugin.saveConfig();
        start();
    }

    public void setInterval(long minutes) {
        plugin.getConfig().set("automation.interval-minutes", Math.max(5, Math.min(1440, minutes)));
        plugin.saveConfig();
        start();
    }

    public void setAction(String action) {
        if (!action.equals("clear-weather") && !action.equals("day") && !action.equals("night") && !action.equals("notice")) {
            throw new IllegalArgumentException("Allowed actions: clear-weather, day, night, notice.");
        }
        plugin.getConfig().set("automation.action", action);
        plugin.saveConfig();
    }

    public boolean isEnabled() { return plugin.getConfig().getBoolean("automation.enabled", false); }
    public long interval() { return plugin.getConfig().getLong("automation.interval-minutes", 60); }
    public String action() { return plugin.getConfig().getString("automation.action", "clear-weather"); }

    private void runAction() {
        String action = action();
        for (World world : Bukkit.getWorlds()) {
            switch (action) {
                case "clear-weather" -> { world.setStorm(false); world.setThundering(false); }
                case "day" -> world.setTime(1000);
                case "night" -> world.setTime(13000);
                default -> { }
            }
        }
        if (action.equals("notice")) Bukkit.broadcastMessage(ChatColor.LIGHT_PURPLE + "[NexusControl] " +
                ChatColor.YELLOW + "Scheduled server notice.");
        plugin.getLogger().info("Scheduled automation executed: " + action);
    }
}
