package com.craftlife.tseasons.scheduler;

import com.craftlife.tseasons.season.SeasonManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class SeasonCheckTask {

    private final JavaPlugin plugin;
    private final SeasonManager manager;

    private BukkitTask task;

    public SeasonCheckTask(JavaPlugin plugin, SeasonManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public void start(long intervalTicks) {
        cancel();
        task = plugin.getServer().getScheduler().runTaskTimerAsynchronously(
                plugin, manager::check, intervalTicks, intervalTicks);
    }

    public void cancel() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
