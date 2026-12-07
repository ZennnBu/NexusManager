package dev.zennbu.nexuscontrol.gui;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class DashboardHolder implements InventoryHolder {
    @Override
    public Inventory getInventory() {
        return Bukkit.createInventory(this, 54, ChatColor.DARK_PURPLE + "NexusControl");
    }

    public static void populate(Inventory inventory) {
        set(inventory, 10, Material.GRASS_BLOCK, "World Management", "World time, weather and thunder controls");
        set(inventory, 12, Material.COMMAND_BLOCK, "Server Management", "Whitelist and maintenance notices");
        set(inventory, 14, Material.PLAYER_HEAD, "Player Management", "Online player actions and session history");
        set(inventory, 16, Material.GOLD_INGOT, "Economy Management", "Vault economy tools");
        set(inventory, 28, Material.COMPASS, "Utility Center", "Server utilities and quick actions");
        set(inventory, 30, Material.LECTERN, "Console Viewer", "Host console output is panel-managed");
        set(inventory, 32, Material.CHEST, "File Manager", "Restricted file access status");
        set(inventory, 34, Material.SHIELD, "Security & Audit", "Staff actions and audit history");
        set(inventory, 40, Material.HEART_OF_THE_SEA, "Performance Monitor", "JVM heap and server diagnostics");
        set(inventory, 22, Material.ENDER_CHEST, "Backup Center", "Create local plugins-directory ZIP backup");
        set(inventory, 24, Material.REPEATER, "Automation Center", "Safe scheduled server tasks");
        set(inventory, 26, Material.REDSTONE_BLOCK, "Maintenance Lock", "Block new non-staff logins");
        set(inventory, 36, Material.CLOCK, "Server Timeline", "Recent staff actions and player joins/leaves");
        set(inventory, 38, Material.BELL, "Notifications Center", "Recent management events and alerts");
        set(inventory, 42, Material.IRON_HELMET, "Staff Analytics", "Staff actions in the last 24 hours");
        set(inventory, 44, Material.COMPASS, "Smart Search", "Search players, worlds, audit and plugin configs");
    }

    private static void set(Inventory inventory, int slot, Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + name);
            meta.setLore(List.of(ChatColor.GRAY + lore, ChatColor.DARK_GRAY + "Open management module"));
            item.setItemMeta(meta);
        }
        inventory.setItem(slot, item);
    }
}
