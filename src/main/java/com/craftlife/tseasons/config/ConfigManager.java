package com.craftlife.tseasons.config;

import com.craftlife.tseasons.season.Season;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ConfigManager {

    private static final int MIN_INTERVAL_SECONDS = 10;
    private static final int DEFAULT_INTERVAL_SECONDS = 300;

    private final JavaPlugin plugin;

    private int intervalSeconds;
    private boolean executeOnFirstRun;
    private boolean debug;
    private String world;
    private Map<Season, List<String>> commandsBySeason;

    public ConfigManager(JavaPlugin plugin) throws InvalidConfigurationException, IOException {
        this.plugin = plugin;
        apply(readFromDisk());
    }

    /**
     * Recarrega a config do disco. Se o YAML estiver invalido, mantem
     * os valores atuais em memoria e propaga a excecao pra quem chamou
     * tratar.
     */
    public void reload() throws InvalidConfigurationException, IOException {
        Configuration parsed = readFromDisk();
        apply(parsed);
    }

    private Configuration readFromDisk() throws InvalidConfigurationException, IOException {
        File file = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.load(file);

        InputStream defaults = plugin.getResource("config.yml");
        if (defaults != null) {
            cfg.setDefaults(YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defaults, StandardCharsets.UTF_8)));
        }
        return cfg;
    }

    private void apply(Configuration cfg) {
        int raw = cfg.getInt("check-interval-seconds", DEFAULT_INTERVAL_SECONDS);
        if (raw < MIN_INTERVAL_SECONDS) {
            plugin.getLogger().warning("check-interval-seconds=" + raw
                    + " esta abaixo do minimo. Usando " + MIN_INTERVAL_SECONDS + "s.");
            raw = MIN_INTERVAL_SECONDS;
        }
        this.intervalSeconds = raw;

        this.executeOnFirstRun = cfg.getBoolean("execute-on-first-run", false);
        this.debug = cfg.getBoolean("debug", false);
        this.world = cfg.getString("world", "world");

        EnumMap<Season, List<String>> map = new EnumMap<>(Season.class);
        ConfigurationSection seasons = cfg.getConfigurationSection("seasons");
        for (Season s : Season.values()) {
            List<String> cmds = Collections.emptyList();
            if (seasons != null) {
                cmds = seasons.getStringList(s.name().toLowerCase(Locale.ROOT));
            }
            map.put(s, List.copyOf(cmds));
        }
        this.commandsBySeason = Collections.unmodifiableMap(map);
    }

    public int intervalSeconds() {
        return intervalSeconds;
    }

    public long intervalTicks() {
        return intervalSeconds * 20L;
    }

    public boolean executeOnFirstRun() {
        return executeOnFirstRun;
    }

    public boolean debug() {
        return debug;
    }

    public String world() {
        return world;
    }

    public List<String> commandsFor(Season season) {
        return commandsBySeason.getOrDefault(season, Collections.emptyList());
    }
}
