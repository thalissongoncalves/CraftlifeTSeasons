package com.craftlife.tseasons.season;

import com.craftlife.tseasons.config.ConfigManager;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Optional;

public class SeasonResolver {

    private final ConfigManager config;

    public SeasonResolver(ConfigManager config) {
        this.config = config;
    }

    public Optional<Season> resolve() {
        return Season.fromString(resolveRaw());
    }

    public String resolveRaw() {
        String placeholder = placeholder();
        String value = tryParse(placeholder, null);
        if (isUnresolved(value, placeholder)) {
            Player anyOnline = Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
            if (anyOnline != null) {
                value = tryParse(placeholder, anyOnline);
            }
        }
        return value;
    }

    public String placeholder() {
        String world = config.world();
        if (world == null || world.isBlank()) {
            return "%customcrops_season%";
        }
        return "%customcrops_season_" + world + "%";
    }

    private String tryParse(String placeholder, Player player) {
        try {
            return PlaceholderAPI.setPlaceholders(player, placeholder);
        } catch (Throwable t) {
            return null;
        }
    }

    private boolean isUnresolved(String value, String placeholder) {
        return value == null || value.isBlank() || value.equals(placeholder);
    }
}
