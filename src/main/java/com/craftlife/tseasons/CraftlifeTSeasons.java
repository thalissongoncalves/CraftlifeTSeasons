package com.craftlife.tseasons;

import com.craftlife.tseasons.config.ConfigManager;
import com.craftlife.tseasons.execution.CommandExecutor;
import com.craftlife.tseasons.persistence.StateStorage;
import com.craftlife.tseasons.scheduler.SeasonCheckTask;
import com.craftlife.tseasons.season.Season;
import com.craftlife.tseasons.season.SeasonManager;
import com.craftlife.tseasons.season.SeasonResolver;
import com.craftlife.tseasons.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public final class CraftlifeTSeasons extends JavaPlugin implements TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("check", "reload", "status", "force");
    private static final List<String> SEASON_NAMES = List.of("verao", "primavera", "outono", "inverno");

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private ConfigManager configManager;
    private SeasonResolver seasonResolver;
    private StateStorage stateStorage;
    private CommandExecutor commandExecutor;
    private SeasonManager seasonManager;
    private SeasonCheckTask checkTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            getLogger().severe("PlaceholderAPI nao encontrado. Desabilitando.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        if (Bukkit.getPluginManager().getPlugin("CustomCrops") == null) {
            getLogger().warning("CustomCrops nao encontrado - o plugin nao tera nenhum efeito ate instala-lo.");
        }

        try {
            this.configManager = new ConfigManager(this);
        } catch (Exception e) {
            getLogger().severe("config.yml invalido: " + e.getMessage() + ". Desabilitando.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        this.seasonResolver = new SeasonResolver(configManager);
        this.stateStorage = new StateStorage(this);
        this.commandExecutor = new CommandExecutor(this);
        this.seasonManager = new SeasonManager(this, configManager, seasonResolver, stateStorage, commandExecutor);
        this.checkTask = new SeasonCheckTask(this, seasonManager);

        PluginCommand cmd = getCommand("craftlifetseasons");
        if (cmd != null) {
            cmd.setTabCompleter(this);
        }

        Bukkit.getScheduler().runTaskLater(this, () -> {
            seasonManager.startup();
            checkTask.start(configManager.intervalTicks());
        }, 100L);
    }

    @Override
    public void onDisable() {
        if (checkTask != null) {
            checkTask.cancel();
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterByPrefix(SUBCOMMANDS.stream(), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("force")) {
            return filterByPrefix(SEASON_NAMES.stream(), args[1]);
        }
        return Collections.emptyList();
    }

    private List<String> filterByPrefix(Stream<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.filter(s -> s.startsWith(lower)).toList();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return handleHelp(sender, label);
        }

        switch (args[0].toLowerCase()) {
            case "check":
                return handleCheck(sender);
            case "reload":
                return handleReload(sender);
            case "status":
                return handleStatus(sender);
            case "force":
                return handleForce(sender, args);
            case "help":
                return handleHelp(sender, label);
            default:
                Msg.error(sender, "Subcomando desconhecido: " + args[0]);
                return true;
        }
    }

    private boolean handleHelp(CommandSender sender, String label) {
        Msg.plain(sender, Msg.SEPARATOR);
        Msg.plain(sender, "&b&lCraftlifeTSeasons &8v" + getDescription().getVersion());
        Msg.plain(sender, "&7Plugin de transicoes sazonais.");
        Msg.plain(sender, " ");
        Msg.plain(sender, "&b/" + label + " status &8- &7estado atual e proximas verificacoes");
        Msg.plain(sender, "&b/" + label + " check &8- &7le a estacao agora");
        Msg.plain(sender, "&b/" + label + " reload &8- &7recarrega o config");
        Msg.plain(sender, "&b/" + label + " force <estacao> &8- &7forca transicao manual");
        Msg.plain(sender, Msg.SEPARATOR);
        return true;
    }

    private boolean handleCheck(CommandSender sender) {
        String raw = seasonResolver.resolveRaw();
        Optional<Season> season = seasonResolver.resolve();

        if (season.isPresent()) {
            sender.sendMessage(Msg.PREFIX + Msg.color("&7Estacao atual: ") + Msg.paint(season.get()));
            return true;
        }

        String placeholder = seasonResolver.placeholder();
        if (raw == null || raw.isBlank() || raw.equals(placeholder)) {
            Msg.error(sender, "Nao foi possivel ler a estacao via " + placeholder + ".");
        } else {
            Msg.error(sender, "Placeholder retornou um valor nao reconhecido: \"" + raw + "\".");
        }
        return true;
    }

    private boolean handleReload(CommandSender sender) {
        int oldInterval = configManager.intervalSeconds();
        try {
            configManager.reload();
            if (configManager.intervalSeconds() != oldInterval) {
                checkTask.start(configManager.intervalTicks());
            }
            Msg.success(sender, "Config recarregada. Intervalo: " + configManager.intervalSeconds() + "s.");
        } catch (Exception e) {
            Msg.error(sender, "Falha ao recarregar a config: " + e.getMessage());
            Msg.info(sender, "Os valores anteriores foram mantidos.");
        }
        return true;
    }

    private boolean handleStatus(CommandSender sender) {
        Season current = seasonManager.currentSeason().orElse(null);
        Season saved = stateStorage.load().orElse(null);

        Msg.plain(sender, Msg.SEPARATOR);
        Msg.plain(sender, "&b&lCraftlifeTSeasons &8- &7status");
        Msg.plain(sender, " ");
        Msg.field(sender, "Estacao atual", Msg.paint(current));
        Msg.field(sender, "Estado salvo", Msg.paint(saved));
        Msg.field(sender, "Mundo", configManager.world());
        Msg.field(sender, "Intervalo", configManager.intervalSeconds() + "s");
        Msg.field(sender, "Debug", configManager.debug() ? "&aligado" : "&7desligado");
        Msg.plain(sender, " ");
        Msg.field(sender, "Ultima verificacao", formatLastCheck());
        Msg.field(sender, "Proxima verificacao", formatNextCheck());
        Msg.field(sender, "Ultima transicao", formatTimestamp(seasonManager.lastTransitionMillis()));
        Msg.plain(sender, Msg.SEPARATOR);
        return true;
    }

    private boolean handleForce(CommandSender sender, String[] args) {
        if (args.length < 2) {
            Msg.error(sender, "Uso: /cts force <verao|primavera|outono|inverno>");
            return true;
        }
        Optional<Season> parsed = Season.fromString(args[1]);
        if (parsed.isEmpty()) {
            Msg.error(sender, "Estacao invalida: " + args[1]
                    + ". Aceitos: verao, primavera, outono, inverno.");
            return true;
        }
        Season target = parsed.get();
        sender.sendMessage(Msg.PREFIX + Msg.color("&7Forcando transicao para ") + Msg.paint(target) + Msg.color("&7..."));
        Bukkit.getScheduler().runTask(this, () -> seasonManager.forceTransition(target));
        return true;
    }

    private String formatLastCheck() {
        long last = seasonManager.lastCheckMillis();
        if (last == 0) {
            return Msg.color("&7(nunca)");
        }
        long elapsed = System.currentTimeMillis() - last;
        return formatTimestamp(last) + Msg.color(" &7(ha " + formatDuration(elapsed) + ")");
    }

    private String formatNextCheck() {
        long last = seasonManager.lastCheckMillis();
        if (last == 0) {
            return Msg.color("&7(aguardando primeira)");
        }
        long next = last + configManager.intervalSeconds() * 1000L;
        long remaining = next - System.currentTimeMillis();
        if (remaining <= 0) {
            return Msg.color("&aa qualquer momento");
        }
        return Msg.color("&fem &a") + formatDuration(remaining);
    }

    private String formatTimestamp(long millis) {
        if (millis == 0) {
            return Msg.color("&7(nunca)");
        }
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
                .format(TIMESTAMP);
    }

    private String formatDuration(long millis) {
        Duration d = Duration.ofMillis(Math.abs(millis));
        long minutes = d.toMinutes();
        long seconds = d.minusMinutes(minutes).getSeconds();
        if (minutes > 0) {
            return minutes + "m" + seconds + "s";
        }
        return seconds + "s";
    }
}
