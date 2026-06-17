package com.craftlife.tseasons.persistence;

import com.craftlife.tseasons.season.Season;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;

public class StateStorage {

    private static final String FILE_NAME = "state.yml";
    private static final String KEY_SEASON = "season";

    private final JavaPlugin plugin;
    private final File file;

    public StateStorage(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), FILE_NAME);
    }

    public Optional<Season> load() {
        if (!file.exists()) {
            return Optional.empty();
        }
        try {
            YamlConfiguration cfg = new YamlConfiguration();
            cfg.load(file);
            String value = cfg.getString(KEY_SEASON);
            if (value == null) {
                plugin.getLogger().warning(FILE_NAME + " existe mas nao contem a chave 'season'. "
                        + "Sera tratado como primeira execucao.");
                return Optional.empty();
            }
            Optional<Season> parsed = Season.fromString(value);
            if (parsed.isEmpty()) {
                plugin.getLogger().warning(FILE_NAME + " contem estacao desconhecida: \"" + value + "\".");
            }
            return parsed;
        } catch (Exception e) {
            plugin.getLogger().severe(FILE_NAME + " corrompido (" + e.getMessage()
                    + "). O plugin se comportara como primeira execucao.");
            return Optional.empty();
        }
    }

    public void save(Season season) {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set(KEY_SEASON, season.name().toLowerCase(Locale.ROOT));
        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Falha ao salvar " + FILE_NAME + ": " + e.getMessage());
        }
    }

    public boolean exists() {
        return file.exists();
    }
}
