package dev.zennbu.nexuscontrol.listener;

import dev.zennbu.nexuscontrol.NexusControl;
import dev.zennbu.nexuscontrol.data.ActivityLog;
import dev.zennbu.nexuscontrol.data.SessionStore;
import dev.zennbu.nexuscontrol.gui.MenuFactory;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class MenuListener implements Listener {
    private final NexusControl plugin;
    public MenuListener(NexusControl plugin) { this.plugin = plugin; }

    @EventHandler public void onDrag(InventoryDragEvent e) {
        String title = ChatColor.stripColor(e.getView().getTitle());
        if (title.startsWith("NexusControl") || title.endsWith(" Manager") || title.equals("Player Sessions") || title.equals("World Overview")) e.setCancelled(true);
    }

    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = ChatColor.stripColor(e.getView().getTitle());
        if (!isOurMenu(title)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        int slot = e.getRawSlot();
        if (title.equals("NexusControl")) {
            switch (slot) {
                case 10 -> openWorlds(p);
                case 12 -> openServer(p);
                case 14 -> openPlayers(p);
                case 16 -> openEconomy(p);
                case 28 -> openUtilities(p);
                case 30 -> openConsole(p);
                case 32 -> openFiles(p);
                case 34 -> openAudit(p);
                case 40 -> openPerformance(p);
                default -> {}
            }
            return;
        }
        if (slot == 49) { p.openInventory(plugin.createDashboard()); return; }
        if (title.equals("Server Manager") && slot == 13) {
            if (p.hasPermission("nexuscontrol.admin")) {
                Bukkit.broadcastMessage(ChatColor.LIGHT_PURPLE + "[NexusControl] " + ChatColor.YELLOW + "Server maintenance notice: staff are reviewing server status.");
                plugin.getActivityLog().add(p.getName(), "MAINTENANCE_NOTICE", "Broadcast maintenance notice");
                p.sendMessage(ChatColor.GREEN + "Maintenance notice broadcast.");
            }
        } else if (title.equals("Player Manager") && slot == 10) {
            openSessions(p);
        } else if (title.equals("World Manager") && slot >= 10 && slot <= 16) {
            int index = slot - 10;
            if (index < Bukkit.getWorlds().size()) {
                World w = Bukkit.getWorlds().get(index);
                w.setTime((w.getTime() + 6000) % 24000);
                plugin.getActivityLog().add(p.getName(), "WORLD_TIME", "Changed time in " + w.getName());
                p.sendMessage(ChatColor.GREEN + "Advanced time in " + w.getName());
            }
        } else if (title.equals("Utility Manager") && slot == 13) {
            p.sendMessage(ChatColor.YELLOW + "Use /time set day or /weather clear in-game. Utility shortcuts are being expanded.");
        } else if (title.equals("Console Viewer") && slot == 13) {
            p.sendMessage(ChatColor.YELLOW + "Console output viewing is not exposed by the Bukkit API. Use your hosting panel for full server logs.");
        } else if (title.equals("File Manager") && slot == 13) {
            p.sendMessage(ChatColor.YELLOW + "Safe file editing is not enabled in this initial build. Use the hosting panel until path-safe editor is completed.");
        } else if (title.equals("Performance Monitor") && slot == 13) {
            p.sendMessage(ChatColor.AQUA + "Online: " + Bukkit.getOnlinePlayers().size() + " | Worlds: " + Bukkit.getWorlds().size()
                    + " | Heap: " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576 + " MB / "
                    + Runtime.getRuntime().maxMemory() / 1048576 + " MB");
        }
    }

    private boolean isOurMenu(String t) {
        return t.equals("NexusControl") || t.equals("World Manager") || t.equals("Server Manager") || t.equals("Player Manager")
                || t.equals("Economy Manager") || t.equals("Utility Manager") || t.equals("Console Viewer")
                || t.equals("File Manager") || t.equals("Security & Audit") || t.equals("Performance Monitor")
                || t.equals("Player Sessions");
    }
    private void openWorlds(Player p) {
        Inventory inv = MenuFactory.menu("World Manager");
        int slot = 10;
        for (World w : Bukkit.getWorlds()) {
            if (slot > 16) break;
            MenuFactory.item(inv, slot++, Material.GRASS_BLOCK, w.getName(), "Environment: " + w.getEnvironment(), "Click to advance time by 6 hours");
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back");
        p.openInventory(inv);
    }
    private void openServer(Player p) {
        Inventory inv = MenuFactory.menu("Server Manager");
        MenuFactory.item(inv, 13, Material.BELL, "Broadcast maintenance notice", "Sends a public notice; does not restart server");
        MenuFactory.item(inv, 22, Material.CLOCK, "Server uptime", "Since this plugin was enabled: " + plugin.uptime());
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openPlayers(Player p) {
        Inventory inv = MenuFactory.menu("Player Manager");
        MenuFactory.item(inv, 10, Material.BOOK, "Join / Leave History", "Permanent history stored in SQLite");
        int slot = 19;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (slot >= 44) break;
            MenuFactory.item(inv, slot++, Material.PLAYER_HEAD, online.getName(), "World: " + online.getWorld().getName(), "Ping: " + online.getPing() + " ms");
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openSessions(Player p) {
        Inventory inv = MenuFactory.menu("Player Sessions");
        int slot = 0;
        try {
            for (SessionStore.SessionEvent event : plugin.getSessionStore().queryRecent(45)) {
                String formatted = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss")
                        .withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(event.timestamp()));
                MenuFactory.item(inv, slot++, event.event().equals("JOIN") ? Material.LIME_DYE : Material.GRAY_DYE,
                        event.playerName() + " - " + event.event(), formatted);
            }
        } catch (SQLException ex) {
            p.sendMessage(ChatColor.RED + "Could not read session history: " + ex.getMessage());
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back");
        p.openInventory(inv);
    }
    private void openEconomy(Player p) {
        Inventory inv = MenuFactory.menu("Economy Manager");
        MenuFactory.item(inv, 22, Material.GOLD_INGOT, "Vault integration", Bukkit.getPluginManager().getPlugin("Vault") == null ? "Vault not installed" : "Vault detected; economy actions require provider integration");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openUtilities(Player p) {
        Inventory inv = MenuFactory.menu("Utility Manager");
        MenuFactory.item(inv, 13, Material.COMPASS, "Utility shortcuts", "Use native server commands for now");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openConsole(Player p) {
        Inventory inv = MenuFactory.menu("Console Viewer");
        MenuFactory.item(inv, 13, Material.COMMAND_BLOCK, "Console access", "Bukkit does not provide a safe API to read the host console log", "Use the hosting panel for complete console logs");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openFiles(Player p) {
        Inventory inv = MenuFactory.menu("File Manager");
        MenuFactory.item(inv, 13, Material.BARRIER, "File editor disabled", "Will be enabled only with strict path and secret protection");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openAudit(Player p) {
        Inventory inv = MenuFactory.menu("Security & Audit");
        int slot = 0;
        try {
            for (var entry : plugin.getAuditStore().recent(45)) {
                String time = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss")
                        .withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(entry.timestamp()));
                MenuFactory.item(inv, slot++, Material.WRITABLE_BOOK,
                        entry.action() + " - " + entry.actor(), time, entry.detail());
            }
        } catch (SQLException ex) {
            p.sendMessage(ChatColor.RED + "Could not read audit history: " + ex.getMessage());
        }
        MenuFactory.item(inv, 46, Material.PAPER, "Current-session activity",
                "Entries: " + plugin.getActivityLog().snapshot().length,
                "Player activity clears on restart");
        MenuFactory.item(inv, 49, Material.ARROW, "Back");
        p.openInventory(inv);
    }
    private void openPerformance(Player p) {
        Inventory inv = MenuFactory.menu("Performance Monitor");
        long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        MenuFactory.item(inv, 11, Material.REDSTONE, "Heap used", used / 1048576 + " MB");
        MenuFactory.item(inv, 13, Material.CLOCK, "Heap maximum", Runtime.getRuntime().maxMemory() / 1048576 + " MB");
        MenuFactory.item(inv, 15, Material.PLAYER_HEAD, "Online players", String.valueOf(Bukkit.getOnlinePlayers().size()));
        MenuFactory.item(inv, 22, Material.GRASS_BLOCK, "Loaded worlds", String.valueOf(Bukkit.getWorlds().size()));
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
}