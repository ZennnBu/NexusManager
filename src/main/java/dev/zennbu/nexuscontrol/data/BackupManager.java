package dev.zennbu.nexuscontrol.data;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class BackupManager {
    private static final long MAX_BYTES = 1_500_000_000L;
    private static final int MAX_FILES = 20_000;
    private final JavaPlugin plugin;

    public BackupManager(JavaPlugin plugin) { this.plugin = plugin; }

    public void create(CommandSender sender) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Path root = plugin.getServer().getWorldContainer().toPath().resolve("plugins").toAbsolutePath().normalize();
            Path outputDir = plugin.getDataFolder().toPath().resolve("backups").toAbsolutePath().normalize();
            Path output = outputDir.resolve("nexuscontrol-" + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".zip");
            try {
                Files.createDirectories(outputDir);
                AtomicLong bytes = new AtomicLong();
                int[] count = {0};
                try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(
                        Files.newOutputStream(output, StandardOpenOption.CREATE_NEW)))) {
                    Files.walkFileTree(root, new SimpleFileVisitor<>() {
                        @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                            if (Files.isSymbolicLink(dir) || dir.toAbsolutePath().normalize().startsWith(outputDir))
                                return FileVisitResult.SKIP_SUBTREE;
                            return FileVisitResult.CONTINUE;
                        }
                        @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                            if (Files.isSymbolicLink(file) || !attrs.isRegularFile()) return FileVisitResult.CONTINUE;
                            if (++count[0] > MAX_FILES) throw new IOException("File-count safety limit reached.");
                            if (bytes.addAndGet(attrs.size()) > MAX_BYTES) throw new IOException("1.5 GB safety limit reached.");
                            String entry = root.relativize(file).toString().replace(FileSystems.getDefault().getSeparator(), "/");
                            zip.putNextEntry(new ZipEntry(entry));
                            try (var in = new BufferedInputStream(Files.newInputStream(file))) { in.transferTo(zip); }
                            zip.closeEntry();
                            return FileVisitResult.CONTINUE;
                        }
                    });
                }
                Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(ChatColor.GREEN +
                        "Backup created: plugins/NexusControl/backups/" + output.getFileName() +
                        " (" + count[0] + " files, " + (bytes.get() / 1048576) + " MB)."));
            } catch (Exception ex) {
                try { Files.deleteIfExists(output); } catch (IOException ignored) { }
                Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(ChatColor.RED + "Backup failed: " + ex.getMessage()));
                plugin.getLogger().warning("Backup failed: " + ex.getMessage());
            }
        });
    }
}
