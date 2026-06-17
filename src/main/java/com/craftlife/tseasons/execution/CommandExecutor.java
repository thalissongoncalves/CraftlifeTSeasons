package com.craftlife.tseasons.execution;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class CommandExecutor {

    private final JavaPlugin plugin;

    public CommandExecutor(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Executa cada comando como console, na ordem. Falha em um comando
     * nao interrompe os demais. Deve ser chamado na main thread.
     *
     * Obs: o retorno booleano de dispatchCommand e pouco confiavel em
     * versoes recentes do Paper (comandos vanilla via Brigadier voltam
     * false mesmo executando), entao so contamos como falha o que
     * lanca excecao.
     */
    public int runBatch(List<String> commands) {
        int ok = 0;
        for (String cmd : commands) {
            if (cmd == null || cmd.isBlank()) {
                continue;
            }
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                ok++;
            } catch (Throwable t) {
                plugin.getLogger().warning("Falha ao executar: " + cmd + " (" + t.getMessage() + ")");
            }
        }
        return ok;
    }
}
