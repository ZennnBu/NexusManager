package dev.zennbu.nexuscontrol.data;

import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SafeConfigManager {
    private static final long MAX_BYTES = 1_048_576L;
    private final Path pluginsRoot;

    public SafeConfigManager(File serverRoot) throws IOException {
        this.pluginsRoot = new File(serverRoot, "plugins").getCanonicalFile().toPath();
    }

    public List<String> listConfigs() throws IOException {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(pluginsRoot)) return names;
        try (var dirs = Files.list(pluginsRoot)) {
            dirs.filter(Files::isDirectory).filter(dir -> !Files.isSymbolicLink(dir)).forEach(dir -> {
                Path config = dir.resolve("config.yml");
                if (Files.isRegularFile(config) && !Files.isSymbolicLink(config)) names.add(dir.getFileName().toString());
            });
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return List.copyOf(names);
    }

    public List<String> viewKeys(String pluginName) throws IOException {
        File file = resolve(pluginName);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<String> lines = new ArrayList<>();
        for (String key : yaml.getKeys(true)) {
            if (yaml.isConfigurationSection(key)) continue;
            String lower = key.toLowerCase(Locale.ROOT);
            String value = lower.matches(".*(password|passwd|token|secret|api[-_.]?key|private[-_.]?key).*")
                    ? "[REDACTED]" : String.valueOf(yaml.get(key));
            if (value.length() > 120) value = value.substring(0, 117) + "...";
            lines.add(key + " = " + value);
            if (lines.size() >= 80) break;
        }
        return List.copyOf(lines);
    }

    public void setValue(String pluginName, String key, String value) throws IOException {
        if (key == null || key.isBlank() || key.length() > 160 || key.contains("..") || key.startsWith(".") || key.endsWith(".")) {
            throw new IllegalArgumentException("Invalid YAML path.");
        }
        String lower = key.toLowerCase(Locale.ROOT);
        if (lower.matches(".*(password|passwd|token|secret|api[-_.]?key|private[-_.]?key).*")) {
            throw new IllegalArgumentException("Secret-related YAML keys cannot be edited through this manager.");
        }
        File file = resolve(pluginName);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set(key, parseScalar(value));
        Path backup = file.toPath().resolveSibling("config.yml.nexuscontrol.bak");
        Files.copy(file.toPath(), backup, StandardCopyOption.REPLACE_EXISTING);
        yaml.save(file);
    }


    public List<String> editableKeys(String pluginName) throws IOException {
        File file = resolve(pluginName);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<String> keys = new ArrayList<>();
        for (String key : yaml.getKeys(true)) {
            if (!yaml.isConfigurationSection(key)) keys.add(key);
        }
        keys.sort(String.CASE_INSENSITIVE_ORDER);
        return List.copyOf(keys);
    }

    public String previewValue(String pluginName, String key) throws IOException {
        File file = resolve(pluginName);
        String lower = key.toLowerCase(Locale.ROOT);
        if (lower.matches(".*(password|passwd|token|secret|api[-_.]?key|private[-_.]?key).*")) return "[REDACTED]";
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String value = String.valueOf(yaml.get(key));
        return value.length() > 90 ? value.substring(0, 87) + "..." : value;
    }

    private Object parseScalar(String value) {
        if (value.equalsIgnoreCase("true")) return Boolean.TRUE;
        if (value.equalsIgnoreCase("false")) return Boolean.FALSE;
        if (value.equalsIgnoreCase("null") || value.equals("~")) return null;
        if (value.matches("-?[0-9]+(\\.[0-9]+)?")) {
            try { return Double.parseDouble(value); } catch (NumberFormatException ignored) { }
        }
        return value;
    }

    private File resolve(String pluginName) throws IOException {
        if (pluginName == null || !pluginName.matches("[A-Za-z0-9_-]{1,48}")) {
            throw new IllegalArgumentException("Invalid plugin folder name.");
        }
        Path folder = pluginsRoot.resolve(pluginName);
        Path file = folder.resolve("config.yml");
        if (!Files.isDirectory(folder) || Files.isSymbolicLink(folder) || !Files.isRegularFile(file) || Files.isSymbolicLink(file)) {
            throw new IllegalArgumentException("Only a regular plugins/<name>/config.yml file is allowed.");
        }
        Path realFolder = folder.toRealPath();
        Path realFile = file.toRealPath();
        if (!realFolder.getParent().equals(pluginsRoot) || !realFile.getParent().equals(realFolder)) {
            throw new IllegalArgumentException("Path is outside the approved plugins folder.");
        }
        if (Files.size(realFile) > MAX_BYTES) throw new IllegalArgumentException("Config file exceeds the 1 MB safety limit.");
        return realFile.toFile();
    }
}
