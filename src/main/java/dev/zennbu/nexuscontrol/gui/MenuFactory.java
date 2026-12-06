package dev.zennbu.nexuscontrol.gui;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.Arrays;
import java.util.List;

public final class MenuFactory {
    private MenuFactory() {}
    public static Inventory menu(String title) { return Bukkit.createInventory(null, 54, ChatColor.DARK_PURPLE + title); }
    public static void item(Inventory inv, int slot, Material type, String name, String... lore) {
        ItemStack stack = new ItemStack(type);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + name);
            meta.setLore(Arrays.stream(lore).map(s -> ChatColor.GRAY + s).toList());
            stack.setItemMeta(meta);
        }
        inv.setItem(slot, stack);
    }
    public static boolean titled(Inventory inv, String title) {
        return inv != null && inv.getViewers().size() > 0 && ChatColor.stripColor(inv.getViewers().get(0).getOpenInventory().getTitle()).equals(title);
    }
}