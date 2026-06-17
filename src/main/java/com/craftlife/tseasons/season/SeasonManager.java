package com.craftlife.tseasons.season;

import com.craftlife.tseasons.config.ConfigManager;
import com.craftlife.tseasons.execution.CommandExecutor;
import com.craftlife.tseasons.persistence.StateStorage;
import com.craftlife.tseasons.util.RateLimitedLogger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class SeasonManager {

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final SeasonResolver resolver;
    private final StateStorage storage;
    private final CommandExecutor executor;

    private final ReentrantLock lock = new ReentrantLock();
    private final RateLimitedLogger rateLimited;

    private volatile Season current;
    private volatile long lastCheckMillis;
    private volatile long lastTransitionMillis;

    public SeasonManager(JavaPlugin plugin,
                         ConfigManager config,
                         SeasonResolver resolver,
                         StateStorage storage,
                         CommandExecutor executor) {
        this.plugin = plugin;
        this.config = config;
        this.resolver = resolver;
        this.storage = storage;
        this.executor = executor;
        this.rateLimited = new RateLimitedLogger(plugin.getLogger(), TimeUnit.MINUTES.toMillis(1));
    }

    /**
     * Roda no boot. Decide se ha transicao pendente de execucao
     * (recuperacao de downtime) ou se e a primeira execucao do plugin.
     */
    public void startup() {
        Optional<Season> detected = resolver.resolve();
        if (detected.isEmpty()) {
            plugin.getLogger().warning("Nao foi possivel ler a estacao no startup. "
                    + "A proxima verificacao tentara de novo.");
            return;
        }

        Optional<Season> saved = storage.load();
        if (saved.isEmpty()) {
            if (config.executeOnFirstRun()) {
                plugin.getLogger().info("Primeira execucao. Aplicando comandos de "
                        + detected.get().displayName() + ".");
                transitionTo(detected.get());
            } else {
                plugin.getLogger().info("Primeira execucao. Registrando estacao atual ("
                        + detected.get().displayName() + ") sem executar comandos.");
                current = detected.get();
                storage.save(detected.get());
            }
            return;
        }

        if (saved.get() == detected.get()) {
            current = detected.get();
            if (config.debug()) {
                plugin.getLogger().info("Boot sem mudanca de estacao (" + current.displayName() + ").");
            }
            return;
        }

        plugin.getLogger().info("Transicao detectada durante downtime: "
                + saved.get().displayName() + " -> " + detected.get().displayName() + ".");
        current = saved.get();
        transitionTo(detected.get());
    }

    /**
     * Verificacao periodica. Roda em thread async.
     */
    public void check() {
        lastCheckMillis = System.currentTimeMillis();

        Optional<Season> detected = resolver.resolve();
        if (detected.isEmpty()) {
            rateLimited.warn("placeholder-empty",
                    "Placeholder nao retornou valor valido. Sera tentado de novo na proxima verificacao.");
            return;
        }

        Season target = detected.get();
        if (target == current) {
            if (config.debug()) {
                plugin.getLogger().info("Verificacao: estacao mantida (" + target.displayName() + ").");
            }
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> transitionTo(target));
    }

    /**
     * Forca uma transicao mesmo que 'target' ja seja a estacao atual.
     * Usado pelo /cts force. Deve rodar na main thread.
     */
    public void forceTransition(Season target) {
        transitionTo(target);
    }

    private void transitionTo(Season target) {
        if (!lock.tryLock()) {
            if (config.debug()) {
                plugin.getLogger().info("Transicao ja em andamento; ignorando.");
            }
            return;
        }
        try {
            Season previous = current;
            List<String> cmds = config.commandsFor(target);
            if (cmds.isEmpty()) {
                plugin.getLogger().warning("Sem comandos configurados para "
                        + target.displayName() + ". Estado sera atualizado mesmo assim.");
            }

            int ok = executor.runBatch(cmds);
            current = target;
            lastTransitionMillis = System.currentTimeMillis();
            storage.save(target);

            plugin.getLogger().info("Transicao "
                    + (previous == null ? "(inicial)" : previous.displayName())
                    + " -> " + target.displayName()
                    + " (" + ok + "/" + cmds.size() + " comandos executados).");
        } finally {
            lock.unlock();
        }
    }

    public Optional<Season> currentSeason() {
        return Optional.ofNullable(current);
    }

    public long lastCheckMillis() {
        return lastCheckMillis;
    }

    public long lastTransitionMillis() {
        return lastTransitionMillis;
    }
}
