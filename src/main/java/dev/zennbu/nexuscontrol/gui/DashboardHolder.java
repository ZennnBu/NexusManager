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
        set(inventory, 10, Material.GRASS_BLOCK, "World Management", "World controls and information");
        set(inventory, 12, Material.COMMAND_BLOCK, "Server Management", "Server status and controls");
        set(inventory, 14, Material.PLAYER_HEAD, "Player Management", "Player profiles and sessions");
        set(inventory, 16, Material.GOLD_INGOT, "Economy Management", "Vault economy tools");
        set(inventory, 28, Material.COMPASS, "Utility Center", "Server utilities and quick actions");
        set(inventory, 30, Material.LECTERN, "Console Viewer", "View recent console output");
        set(inventory, 32, Material.CHEST, "File Manager", "Browse approved server files");
        set(inventory, 34, Material.SHIELD, "Security & Audit", "Staff actions and audit history");
        set(inventory, 40, Material.HEART_OF_THE_SEA, "Performance Monitor", "TPS, memory and diagnostics");
    }

    private static void set(Inventory inventory, int slot, Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + name);
            meta.setLore(List.of(ChatColor.GRAY + lore, ChatColor.DARK_GRAY + "Module foundation"));
            item.setItemMeta(meta);
        }
        inventory.setItem(slot, item);
    }
}
