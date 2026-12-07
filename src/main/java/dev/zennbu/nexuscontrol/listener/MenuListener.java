package dev.zennbu.nexuscontrol.listener;

import dev.zennbu.nexuscontrol.NexusControl;
import dev.zennbu.nexuscontrol.data.SessionStore;
import dev.zennbu.nexuscontrol.gui.MenuFactory;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import net.milkbowl.vault.economy.Economy;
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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MenuListener implements Listener {
    private final NexusControl plugin;
    private final Map<UUID, UUID> selectedPlayers = new HashMap<>();
    private final Map<UUID, String> selectedConfigFolders = new HashMap<>();

    public MenuListener(NexusControl plugin) { this.plugin = plugin; }

    @EventHandler public void onDrag(InventoryDragEvent e) {
        if (isOurMenu(ChatColor.stripColor(e.getView().getTitle()))) e.setCancelled(true);
    }

    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player actor)) return;
        String title = ChatColor.stripColor(e.getView().getTitle());
        if (!isOurMenu(title)) return;
        if (!actor.hasPermission("nexuscontrol.admin")) {
            e.setCancelled(true);
            actor.closeInventory();
            actor.sendMessage(ChatColor.RED + "Your NexusControl permission is no longer active.");
            return;
        }
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        int slot = e.getRawSlot();

        if (title.equals("NexusControl")) {
            switch (slot) {
                case 10 -> openWorlds(actor);
                case 12 -> openServer(actor);
                case 14 -> openPlayers(actor);
                case 16 -> openEconomy(actor);
                case 28 -> openUtilities(actor);
                case 30 -> openConsole(actor);
                case 32 -> openFiles(actor);
                case 34 -> openAudit(actor);
                case 40 -> openPerformance(actor);
                case 22 -> openBackups(actor);
                case 24 -> openAutomation(actor);
                case 26 -> openMaintenance(actor);
                case 36 -> openTimeline(actor);
                case 38 -> openNotifications(actor);
                case 42 -> openStaffAnalytics(actor);
                case 44 -> openSearch(actor);
                default -> {}
            }
            return;
        }
        if (slot == 49) {
            if (title.equals("Config Keys")) openFiles(actor);
            else actor.openInventory(plugin.createDashboard());
            return;
        }
        if (title.equals("File Manager") && slot >= 0 && slot < 45) {
            try {
                var configs = plugin.getSafeConfigManager().listConfigs();
                if (slot < configs.size()) openConfigKeys(actor, configs.get(slot));
            } catch (java.io.IOException ex) { actor.sendMessage(ChatColor.RED + "Could not list config files."); }
            return;
        }
        if (title.equals("Config Keys") && slot >= 0 && slot < 45) {
            String folder = selectedConfigFolders.get(actor.getUniqueId());
            if (folder == null) { actor.sendMessage(ChatColor.RED + "Config selection expired."); openFiles(actor); return; }
            try {
                var keys = plugin.getSafeConfigManager().editableKeys(folder);
                if (slot < keys.size()) plugin.getChatInputListener().requestEdit(actor, folder, keys.get(slot));
            } catch (java.io.IOException | IllegalArgumentException ex) {
                actor.sendMessage(ChatColor.RED + "Could not open config key: " + ex.getMessage());
            }
            return;
        }

        if (title.equals("Backup Center") && slot == 13) {
            plugin.getBackupManager().create(actor);
            actor.sendMessage(ChatColor.YELLOW + "Backup started asynchronously.");
            record(actor, "BACKUP_STARTED", "plugins directory snapshot");
            return;
        }
        if (title.equals("Automation Center")) {
            var auto = plugin.getAutomationManager();
            if (slot == 11) auto.setEnabled(!auto.isEnabled());
            else if (slot == 13) auto.setAction("clear-weather");
            else if (slot == 15) auto.setAction("day");
            else if (slot == 17) auto.setAction("night");
            else if (slot == 19) auto.setAction("notice");
            else return;
            record(actor, "AUTOMATION_CONFIG", "enabled=" + auto.isEnabled() + ", action=" + auto.action());
            openAutomation(actor);
            return;
        }
        if (title.equals("Maintenance Lock") && slot == 13) {
            boolean enabled = !plugin.isMaintenanceEnabled();
            plugin.setMaintenanceEnabled(enabled);
            record(actor, "MAINTENANCE_LOCK", enabled ? "Enabled" : "Disabled");
            actor.sendMessage(ChatColor.GREEN + "Maintenance lock " + (enabled ? "enabled." : "disabled.") + " Existing players stay online.");
            openMaintenance(actor);
            return;
        }
        if (title.equals("Server Manager")) {
            if (slot == 11) {
                boolean next = !Bukkit.hasWhitelist();
                Bukkit.setWhitelist(next);
                record(actor, "WHITELIST", next ? "Enabled" : "Disabled");
                actor.sendMessage(ChatColor.GREEN + "Whitelist " + (next ? "enabled." : "disabled."));
                openServer(actor);
            } else if (slot == 13) {
                Bukkit.broadcastMessage(ChatColor.LIGHT_PURPLE + "[Server] " + ChatColor.YELLOW + "A server maintenance notice has been issued by staff.");
                record(actor, "MAINTENANCE_NOTICE", "Broadcast to online players");
                actor.sendMessage(ChatColor.GREEN + "Notice broadcast.");
            }
            return;
        }
        if (title.equals("World Manager")) {
            World world = worldAtSlot(slot);
            if (world != null) {
                if ((slot - 10) % 3 == 1) {
                    world.setTime((world.getTime() + 6000) % 24000);
                    record(actor, "WORLD_TIME", world.getName() + " advanced by 6 hours");
                } else if ((slot - 10) % 3 == 2) {
                    world.setStorm(!world.hasStorm());
                    record(actor, "WORLD_WEATHER", world.getName() + " storm=" + world.hasStorm());
                } else {
                    world.setThundering(!world.isThundering());
                    record(actor, "WORLD_THUNDER", world.getName() + " thunder=" + world.isThundering());
                }
                openWorlds(actor);
            }
            return;
        }
        if (title.equals("Economy Manager")) {
            if (slot >= 10 && slot < 45) {
                int index = slot - 10;
                Player target = Bukkit.getOnlinePlayers().stream().skip(index).findFirst().orElse(null);
                if (target != null && getEconomy() != null) openEconomyPlayer(actor, target);
            }
            return;
        }
        if (title.equals("Player Manager")) {
            if (slot == 46) { openSessions(actor); return; }
            if (slot >= 10 && slot < 45) {
                int index = slot - 10;
                if (index < Bukkit.getOnlinePlayers().size()) {
                    Player target = Bukkit.getOnlinePlayers().stream().skip(index).findFirst().orElse(null);
                    if (target != null) openPlayerActions(actor, target);
                }
            }
            return;
        }
        if (title.startsWith("Economy: ")) {
            UUID targetId = selectedPlayers.get(actor.getUniqueId());
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            Economy economy = getEconomy();
            if (target == null || economy == null) {
                actor.sendMessage(ChatColor.RED + "Player or Vault economy provider is unavailable.");
                openEconomy(actor);
                return;
            }
            if (slot == 11 || slot == 15) {
                double amount = 100.0;
                var response = slot == 11 ? economy.withdrawPlayer(target, amount) : economy.depositPlayer(target, amount);
                if (response.transactionSuccess()) {
                    String action = slot == 11 ? "ECONOMY_WITHDRAW" : "ECONOMY_DEPOSIT";
                    record(actor, action, target.getName() + " amount=" + economy.format(amount));
                    actor.sendMessage(ChatColor.GREEN + (slot == 11 ? "Withdrew " : "Deposited ") + economy.format(amount) + (slot == 11 ? " from " : " to ") + target.getName() + ".");
                } else {
                    actor.sendMessage(ChatColor.RED + "Transaction failed: " + response.errorMessage);
                }
                openEconomyPlayer(actor, target);
            }
            return;
        }
        if (title.startsWith("Player: ")) {
            UUID targetId = selectedPlayers.get(actor.getUniqueId());
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            if (target == null) { actor.sendMessage(ChatColor.RED + "That player is no longer online."); openPlayers(actor); return; }
            switch (slot) {
                case 11 -> { target.setHealth(target.getMaxHealth()); target.setFoodLevel(20); target.setSaturation(20f); record(actor, "PLAYER_RESTORE", target.getName()); actor.sendMessage(ChatColor.GREEN + "Restored " + target.getName() + "."); }
                case 13 -> { target.teleport(actor.getLocation()); record(actor, "PLAYER_TELEPORT", target.getName()); actor.sendMessage(ChatColor.GREEN + "Teleported " + target.getName() + " to you."); }
                case 15 -> { target.kickPlayer(ChatColor.RED + "Removed by server staff."); record(actor, "PLAYER_KICK", target.getName()); actor.sendMessage(ChatColor.GREEN + "Kicked " + target.getName() + "."); openPlayers(actor); }
                case 29 -> { target.setGameMode(target.getGameMode() == GameMode.SURVIVAL ? GameMode.CREATIVE : GameMode.SURVIVAL); record(actor, "PLAYER_GAMEMODE", target.getName() + " -> " + target.getGameMode()); openPlayerActions(actor, target); }
                default -> {}
            }
            return;
        }
        if (title.equals("Utility Manager")) {
            switch (slot) {
                case 11 -> Bukkit.getWorlds().forEach(w -> { w.setStorm(false); w.setThundering(false); });
                case 13 -> Bukkit.getWorlds().forEach(w -> w.setTime(1000));
                case 15 -> Bukkit.getWorlds().forEach(w -> w.setTime(13000));
                default -> { return; }
            }
            record(actor, "UTILITY_ACTION", switch (slot) { case 11 -> "Clear weather"; case 13 -> "Set day"; default -> "Set night"; });
            actor.sendMessage(ChatColor.GREEN + "Utility action applied to all worlds.");
            return;
        }
        if (title.equals("File Manager") && slot == 13) {
            try {
                var names = plugin.getSafeConfigManager().listConfigs();
                actor.sendMessage(ChatColor.GOLD + "Approved config files: " + String.join(", ", names));
                actor.sendMessage(ChatColor.YELLOW + "Use /ncfile view <plugin> or /ncfile set <plugin> <path> <value>.");
            } catch (java.io.IOException ex) { actor.sendMessage(ChatColor.RED + "Could not list config files."); }
        }
        if (title.equals("Performance Monitor") && slot == 13) openPerformance(actor);
        if (title.equals("Security & Audit") && slot == 46) openActivity(actor);
    }

    private boolean isOurMenu(String t) {
        return t.equals("NexusControl") || t.equals("World Manager") || t.equals("Server Manager") || t.equals("Player Manager")
                || t.equals("Economy Manager") || t.equals("Utility Manager") || t.equals("Console Viewer")
                || t.equals("File Manager") || t.equals("Security & Audit") || t.equals("Performance Monitor")
                || t.equals("Player Sessions") || t.equals("Current Activity") || t.equals("Backup Center") || t.equals("Automation Center") || t.equals("Maintenance Lock")
                || t.equals("Server Timeline") || t.equals("Notifications Center") || t.equals("Staff Analytics") || t.equals("Smart Search")
                || t.equals("Config Keys") || t.startsWith("Player: ") || t.startsWith("Economy: ");
    }

    private World worldAtSlot(int slot) {
        if (slot < 10 || slot > 33) return null;
        int index = (slot - 10) / 3;
        return index < Bukkit.getWorlds().size() ? Bukkit.getWorlds().get(index) : null;
    }

    private void openWorlds(Player p) {
        Inventory inv = MenuFactory.menu("World Manager");
        int index = 0;
        for (World w : Bukkit.getWorlds()) {
            int base = 10 + index++ * 3;
            if (base + 2 > 33) break;
            MenuFactory.item(inv, base, Material.LIGHTNING_ROD, w.getName(), "Click: toggle thunder", "Current: " + w.isThundering());
            MenuFactory.item(inv, base + 1, Material.CLOCK, "Advance time", "Click: +6 hours", "Time: " + w.getTime());
            MenuFactory.item(inv, base + 2, Material.WATER_BUCKET, "Toggle storm", "Click: toggle rain", "Raining: " + w.hasStorm());
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openTimeline(Player p) {
        Inventory inv = MenuFactory.menu("Server Timeline");
        java.util.List<dev.zennbu.nexuscontrol.data.TimelineEntry> timeline = new java.util.ArrayList<>();
        try {
            for (var a : plugin.getAuditStore().recent(35))
                timeline.add(new dev.zennbu.nexuscontrol.data.TimelineEntry(a.actor(), a.action(), a.detail(), a.timestamp(), "AUDIT"));
            for (var s : plugin.getSessionStore().queryRecent(35))
                timeline.add(new dev.zennbu.nexuscontrol.data.TimelineEntry(s.playerName(), s.event(), "Player session event", s.timestamp(), "SESSION"));
        } catch (SQLException ex) { p.sendMessage(ChatColor.RED + "Timeline data could not be loaded."); }
        timeline.sort(java.util.Comparator.comparingLong(dev.zennbu.nexuscontrol.data.TimelineEntry::timestamp).reversed());
        int slot = 0;
        for (var entry : timeline.stream().limit(45).toList()) {
            String time = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(entry.timestamp()));
            MenuFactory.item(inv, slot++, entry.source().equals("AUDIT") ? Material.WRITABLE_BOOK : Material.PLAYER_HEAD,
                    entry.event() + " - " + entry.actor(), time, entry.detail(), entry.source());
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openNotifications(Player p) {
        Inventory inv = MenuFactory.menu("Notifications Center");
        int slot = 0;
        try {
            for (var entry : plugin.getAuditStore().recent(35)) {
                String time = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(entry.timestamp()));
                Material icon = entry.action().contains("FAILED") ? Material.REDSTONE_BLOCK : Material.BELL;
                MenuFactory.item(inv, slot++, icon, entry.action() + " - " + entry.actor(), time, entry.detail());
            }
        } catch (SQLException ex) { p.sendMessage(ChatColor.RED + "Notifications could not be loaded."); }
        if (slot == 0) MenuFactory.item(inv, 22, Material.BELL, "No management events yet");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openStaffAnalytics(Player p) {
        Inventory inv = MenuFactory.menu("Staff Analytics");
        long since = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
        int slot = 0;
        try {
            for (var staff : plugin.getAuditStore().staffSummarySince(since)) {
                String last = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(staff.lastAction()));
                MenuFactory.item(inv, slot++, Material.IRON_HELMET, staff.actor(), "Management actions (24h): " + staff.actions(), "Last action: " + last);
            }
        } catch (SQLException ex) { p.sendMessage(ChatColor.RED + "Staff analytics could not be loaded."); }
        if (slot == 0) MenuFactory.item(inv, 22, Material.BOOK, "No staff actions in last 24h");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openSearch(Player p) {
        Inventory inv = MenuFactory.menu("Smart Search");
        MenuFactory.item(inv, 13, Material.COMPASS, "Search across NexusControl", "Use /ncsearch <keyword>", "Find online players, worlds, audit events", "And plugin config folder names");
        MenuFactory.item(inv, 31, Material.PAPER, "Examples", "/ncsearch Steve", "/ncsearch world", "/ncsearch economy");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openConfigKeys(Player p, String folder) {
        selectedConfigFolders.put(p.getUniqueId(), folder);
        Inventory inv = MenuFactory.menu("Config Keys");
        try {
            var keys = plugin.getSafeConfigManager().editableKeys(folder);
            int slot = 0;
            for (String key : keys) {
                if (slot >= 45) break;
                String preview = plugin.getSafeConfigManager().previewValue(folder, key);
                MenuFactory.item(inv, slot++, Material.PAPER, key, "Current: " + preview, "Click to edit this value in chat");
            }
            if (keys.isEmpty()) MenuFactory.item(inv, 22, Material.BARRIER, "No scalar config keys found");
        } catch (java.io.IOException | IllegalArgumentException ex) {
            p.sendMessage(ChatColor.RED + "Could not read config: " + ex.getMessage());
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openBackups(Player p) {
        Inventory inv = MenuFactory.menu("Backup Center");
        MenuFactory.item(inv, 13, Material.ENDER_CHEST, "Create ZIP backup", "Copies plugins/ to NexusControl/backups/", "Runs asynchronously", "Safety cap: 1.5 GB / 20,000 files");
        MenuFactory.item(inv, 22, Material.BOOK, "Backup location", "plugins/NexusControl/backups/");
        try {
            int slot = 27;
            for (String archive : plugin.getBackupManager().listArchives()) {
                if (slot >= 45) break;
                MenuFactory.item(inv, slot++, Material.PAPER, archive, "Restore staging command:", "/ncbackup stage " + archive);
            }
            if (slot == 27) MenuFactory.item(inv, 31, Material.BARRIER, "No backups created yet");
        } catch (java.io.IOException ex) { p.sendMessage(ChatColor.RED + "Could not list backups."); }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openAutomation(Player p) {
        Inventory inv = MenuFactory.menu("Automation Center");
        var a = plugin.getAutomationManager();
        MenuFactory.item(inv, 11, a.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE, a.isEnabled() ? "Disable automation" : "Enable automation", "Current: " + a.isEnabled(), "Interval: " + a.interval() + " minutes");
        MenuFactory.item(inv, 13, Material.WATER_BUCKET, "Clear weather", "Set scheduled action");
        MenuFactory.item(inv, 15, Material.SUNFLOWER, "Day", "Set scheduled action");
        MenuFactory.item(inv, 17, Material.CLOCK, "Night", "Set scheduled action");
        MenuFactory.item(inv, 19, Material.BELL, "Notice", "Set scheduled action");
        MenuFactory.item(inv, 31, Material.PAPER, "Current action", a.action());
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openMaintenance(Player p) {
        Inventory inv = MenuFactory.menu("Maintenance Lock");
        boolean on = plugin.isMaintenanceEnabled();
        MenuFactory.item(inv, 13, on ? Material.REDSTONE_BLOCK : Material.LIME_CONCRETE, on ? "Disable maintenance lock" : "Enable maintenance lock",
                "Current: " + (on ? "ENABLED" : "DISABLED"), "Blocks new logins without bypass permission", "Existing players are not kicked");
        MenuFactory.item(inv, 22, Material.SHIELD, "Bypass permission", "nexuscontrol.maintenance.bypass (OP by default)");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openServer(Player p) {
        Inventory inv = MenuFactory.menu("Server Manager");
        MenuFactory.item(inv, 11, Bukkit.hasWhitelist() ? Material.LIME_DYE : Material.GRAY_DYE, "Toggle whitelist", "Current: " + (Bukkit.hasWhitelist() ? "Enabled" : "Disabled"));
        MenuFactory.item(inv, 13, Material.BELL, "Broadcast maintenance notice", "Sends a public notice only");
        MenuFactory.item(inv, 22, Material.CLOCK, "Server uptime", "Since plugin enabled: " + plugin.uptime());
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openPlayers(Player p) {
        Inventory inv = MenuFactory.menu("Player Manager");
        int slot = 10;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (slot >= 45) break;
            MenuFactory.item(inv, slot++, Material.PLAYER_HEAD, online.getName(), "World: " + online.getWorld().getName(), "Ping: " + online.getPing() + " ms", "Click to manage");
        }
        MenuFactory.item(inv, 46, Material.BOOK, "Join / Leave History", "Permanent history with session durations");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openPlayerActions(Player actor, Player target) {
        selectedPlayers.put(actor.getUniqueId(), target.getUniqueId());
        Inventory inv = MenuFactory.menu("Player: " + target.getName());
        MenuFactory.item(inv, 11, Material.GOLDEN_APPLE, "Restore health and hunger", "Restore health, food and saturation");
        MenuFactory.item(inv, 13, Material.ENDER_PEARL, "Teleport to you", "Moves target to your location");
        MenuFactory.item(inv, 15, Material.BARRIER, "Kick player", "Removes player from server");
        MenuFactory.item(inv, 29, Material.GRASS_BLOCK, "Toggle game mode", "Current: " + target.getGameMode());
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); actor.openInventory(inv);
    }
    private void openSessions(Player p) {
        Inventory inv = MenuFactory.menu("Player Sessions");
        int slot = 0;
        try {
            for (SessionStore.PlayerSession session : plugin.getSessionStore().querySessions(45)) {
                String joined = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss")
                        .withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(session.joinTimestamp()));
                long seconds = session.durationMillis(System.currentTimeMillis()) / 1000;
                String duration = (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m " + (seconds % 60) + "s";
                String state = session.online() ? "Currently online" : "Left";
                MenuFactory.item(inv, slot++, session.online() ? Material.LIME_DYE : Material.GRAY_DYE,
                        session.playerName(), "Joined: " + joined, "Session: " + duration, state);
            }
        } catch (SQLException ex) { p.sendMessage(ChatColor.RED + "Could not read session history."); }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private Economy getEconomy() {
        var registration = Bukkit.getServicesManager().getRegistration(Economy.class);
        return registration == null ? null : registration.getProvider();
    }
    private void openEconomy(Player p) {
        Inventory inv = MenuFactory.menu("Economy Manager");
        Economy economy = getEconomy();
        if (economy == null) {
            MenuFactory.item(inv, 22, Material.BARRIER, "Vault economy unavailable", "Install Vault and an economy provider");
        } else {
            int slot = 10;
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (slot >= 45) break;
                MenuFactory.item(inv, slot++, Material.PLAYER_HEAD, online.getName(),
                        "Balance: " + economy.format(economy.getBalance(online)), "Click to manage balance");
            }
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openEconomyPlayer(Player actor, Player target) {
        Economy economy = getEconomy();
        if (economy == null) { openEconomy(actor); return; }
        selectedPlayers.put(actor.getUniqueId(), target.getUniqueId());
        Inventory inv = MenuFactory.menu("Economy: " + target.getName());
        MenuFactory.item(inv, 13, Material.GOLD_INGOT, "Current balance", economy.format(economy.getBalance(target)));
        MenuFactory.item(inv, 11, Material.REDSTONE, "Withdraw 100", "Remove 100 from player balance");
        MenuFactory.item(inv, 15, Material.EMERALD, "Deposit 100", "Add 100 to player balance");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); actor.openInventory(inv);
    }
    private void openUtilities(Player p) {
        Inventory inv = MenuFactory.menu("Utility Manager");
        MenuFactory.item(inv, 11, Material.WATER_BUCKET, "Clear weather", "Clears rain and thunder in all worlds");
        MenuFactory.item(inv, 13, Material.SUNFLOWER, "Set day", "Sets all worlds to morning");
        MenuFactory.item(inv, 15, Material.CLOCK, "Set night", "Sets all worlds to night");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openConsole(Player p) {
        Inventory inv = MenuFactory.menu("Console Viewer");
        MenuFactory.item(inv, 13, Material.COMMAND_BLOCK, "Host console logs unavailable", "Paper API does not expose host console output", "Use the hosting panel for complete logs");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openFiles(Player p) {
        Inventory inv = MenuFactory.menu("File Manager");
        try {
            int slot = 0;
            for (String folder : plugin.getSafeConfigManager().listConfigs()) {
                if (slot >= 45) break;
                MenuFactory.item(inv, slot++, Material.WRITABLE_BOOK, folder, "plugins/" + folder + "/config.yml", "Click to browse YAML keys");
            }
            if (slot == 0) MenuFactory.item(inv, 22, Material.BARRIER, "No approved config.yml files found");
        } catch (java.io.IOException ex) { p.sendMessage(ChatColor.RED + "Could not list config files."); }
        MenuFactory.item(inv, 46, Material.BOOK, "Command fallback", "/ncfile list | view | set");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openAudit(Player p) {
        Inventory inv = MenuFactory.menu("Security & Audit");
        int slot = 0;
        try {
            for (var entry : plugin.getAuditStore().recent(45)) {
                String time = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(entry.timestamp()));
                MenuFactory.item(inv, slot++, Material.WRITABLE_BOOK, entry.action() + " - " + entry.actor(), time, entry.detail());
            }
        } catch (SQLException ex) { p.sendMessage(ChatColor.RED + "Could not read audit history."); }
        MenuFactory.item(inv, 46, Material.PAPER, "Current-session activity", "Entries: " + plugin.getActivityLog().snapshot().length, "Clears on restart");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openActivity(Player p) {
        Inventory inv = MenuFactory.menu("Current Activity");
        var entries = plugin.getActivityLog().snapshot();
        int slot = 0;
        for (int i = 0; i < entries.length && slot < 45; i++) {
            var entry = entries[i];
            MenuFactory.item(inv, slot++, Material.PAPER, entry.action() + " - " + entry.actor(), entry.detail(), entry.timestamp().toString());
        }
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void openPerformance(Player p) {
        Inventory inv = MenuFactory.menu("Performance Monitor");
        long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        MenuFactory.item(inv, 11, Material.REDSTONE, "Heap used", used / 1048576 + " MB");
        MenuFactory.item(inv, 13, Material.CLOCK, "Heap maximum", Runtime.getRuntime().maxMemory() / 1048576 + " MB");
        MenuFactory.item(inv, 15, Material.PLAYER_HEAD, "Online players", String.valueOf(Bukkit.getOnlinePlayers().size()));
        MenuFactory.item(inv, 22, Material.GRASS_BLOCK, "Loaded worlds", String.valueOf(Bukkit.getWorlds().size()));
        int chunks = Bukkit.getWorlds().stream().mapToInt(w -> w.getLoadedChunks().length).sum();
        int entities = Bukkit.getWorlds().stream().mapToInt(w -> w.getEntities().size()).sum();
        int processors = Runtime.getRuntime().availableProcessors();
        MenuFactory.item(inv, 29, Material.MAP, "Loaded chunks", String.valueOf(chunks));
        MenuFactory.item(inv, 31, Material.ZOMBIE_HEAD, "Loaded entities", String.valueOf(entities));
        MenuFactory.item(inv, 33, Material.REDSTONE, "Available CPU cores", String.valueOf(processors));
        MenuFactory.item(inv, 40, Material.BOOK, "Diagnostics scope", "JVM + Paper world metrics only", "Not host-wide CPU/RAM");
        MenuFactory.item(inv, 49, Material.ARROW, "Back"); p.openInventory(inv);
    }
    private void record(Player actor, String action, String detail) {
        plugin.getActivityLog().add(actor.getName(), action, detail);
        try { plugin.getAuditStore().record(actor.getUniqueId(), actor.getName(), action, detail); }
        catch (SQLException ex) { plugin.getLogger().warning("Audit write failed: " + ex.getMessage()); }
    }
}