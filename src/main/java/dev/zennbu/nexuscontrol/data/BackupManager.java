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
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class BackupManager {
    private static final long MAX_BYTES = 1_500_000_000L;
    private static final int MAX_FILES = 20_000;
    private final JavaPlugin plugin;

    public BackupManager(JavaPlugin plugin) { this.plugin = plugin; }


    public List<String> listArchives() throws IOException {
        Path dir = plugin.getDataFolder().toPath().resolve("backups");
        if (!Files.isDirectory(dir)) return List.of();
        try (var stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.matches("nexuscontrol-[0-9]{8}-[0-9]{6}\\.zip"))
                    .sorted(java.util.Comparator.reverseOrder()).limit(45).toList();
        }
    }

    /**
     * Extracts a backup into a separate staging directory only. Live plugin files are never overwritten.
     * Stop the server and manually review/copy staged files during maintenance.
     */
    public void stageRestore(String archiveName, CommandSender sender) {
        if (archiveName == null || !archiveName.matches("nexuscontrol-[0-9]{8}-[0-9]{6}\\.zip")) {
            sender.sendMessage(ChatColor.RED + "Invalid backup name.");
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Path backupDir = plugin.getDataFolder().toPath().resolve("backups").toAbsolutePath().normalize();
            Path archive = backupDir.resolve(archiveName).normalize();
            Path stagingRoot = plugin.getDataFolder().toPath().resolve("restore-staging").resolve(
                    archiveName.replace(".zip", "")).toAbsolutePath().normalize();
            try {
                if (!archive.startsWith(backupDir) || !Files.isRegularFile(archive)) throw new IOException("Backup file not found.");
                Files.createDirectories(stagingRoot);
                long total = 0;
                int count = 0;
                try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(Files.newInputStream(archive)))) {
                    ZipEntry entry;
                    byte[] buffer = new byte[8192];
                    while ((entry = zip.getNextEntry()) != null) {
                        if (++count > MAX_FILES) throw new IOException("Restore file-count limit reached.");
                        Path target = stagingRoot.resolve(entry.getName()).normalize();
                        if (!target.startsWith(stagingRoot) || entry.getName().startsWith("/") || entry.getName().contains("\\")) {
                            throw new IOException("Unsafe path in backup archive.");
                        }
                        if (entry.isDirectory()) {
                            Files.createDirectories(target);
                        } else {
                            Files.createDirectories(target.getParent());
                            try (var out = new BufferedOutputStream(Files.newOutputStream(target, StandardOpenOption.CREATE_NEW))) {
                                int read;
                                while ((read = zip.read(buffer)) != -1) {
                                    total += read;
                                    if (total > MAX_BYTES) throw new IOException("Restore size limit reached.");
                                    out.write(buffer, 0, read);
                                }
                            }
                        }
                        zip.closeEntry();
                    }
                }
                Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(ChatColor.GREEN +
                        "Backup extracted to plugins/NexusControl/restore-staging/" + archiveName.replace(".zip", "") +
                        ". Stop server and review files before manually restoring."));
            } catch (Exception ex) {
                plugin.getLogger().warning("Backup staging failed: " + ex.getMessage());
                Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(ChatColor.RED + "Restore staging failed: " + ex.getMessage()));
            }
        });
    }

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
