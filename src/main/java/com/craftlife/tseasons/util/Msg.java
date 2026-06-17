package com.craftlife.tseasons.util;

import com.craftlife.tseasons.season.Season;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

public final class Msg {

    public static final String PREFIX = color("&3[&b&lCraftlife&3] &r");
    public static final String SEPARATOR = color("&3&m                                                  ");

    private Msg() {
    }

    public static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public static void info(CommandSender to, String text) {
        to.sendMessage(PREFIX + color("&7" + text));
    }

    public static void success(CommandSender to, String text) {
        to.sendMessage(PREFIX + color("&a" + text));
    }

    public static void error(CommandSender to, String text) {
        to.sendMessage(PREFIX + color("&c" + text));
    }

    public static void plain(CommandSender to, String text) {
        to.sendMessage(color(text));
    }

    public static void field(CommandSender to, String label, String value) {
        to.sendMessage(color("&d• &b" + label + "&7: &f" + value));
    }

    public static String colorOf(Season season) {
        if (season == null) {
            return "&7";
        }
        return switch (season) {
            case VERAO -> "&e";
            case PRIMAVERA -> "&a";
            case OUTONO -> "&6";
            case INVERNO -> "&b";
        };
    }

    public static String paint(Season season) {
        if (season == null) {
            return color("&7(nenhuma)");
        }
        return color(colorOf(season) + season.displayName());
    }

    public static String muted(String text) {
        return color("&7" + text);
    }
}
