package me.rekis.cogworks.core;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Single centralized master scheduler (Blueprint v2.0 Section 8).
 * Dispatches all simulation, visual interpolation, sensor, HUD, and async persistence buckets
 * from one heartbeat — never spawns per-machine tasks.
 */
public final class CentralizedScheduler {

    private final Plugin plugin;
    private final int animInterval;
    private final int sensorInterval;
    private final int hudInterval;
    private final int flushInterval;

    private BukkitTask masterTask;
    private long tickCount = 0L;

    public CentralizedScheduler(Plugin plugin) {
        this.plugin = plugin;
        this.animInterval = Math.max(1, plugin.getConfig().getInt("kinetics.animation-interval-ticks", 2));
        this.sensorInterval = Math.max(5, plugin.getConfig().getInt("kinetics.sensor-interval-ticks", 10));
        this.hudInterval = Math.max(2, plugin.getConfig().getInt("kinetics.hud-interval-ticks", 5));
        this.flushInterval = Math.max(40, plugin.getConfig().getInt("persistence.flush-interval-ticks", 200));
    }

    public void start(
            Runnable machineSimulationTick,
            Runnable animationTick,
            Runnable sensorTick,
            Runnable hudTick,
            Runnable asyncFlushTick
    ) {
        stop();
        this.masterTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            tickCount++;
            machineSimulationTick.run();

            if (tickCount % animInterval == 0) {
                animationTick.run();
            }
            if (tickCount % sensorInterval == 0) {
                sensorTick.run();
            }
            if (tickCount % hudInterval == 0) {
                hudTick.run();
            }
            if (tickCount % flushInterval == 0) {
                asyncFlushTick.run();
            }
        }, 1L, 1L);
    }

    public void stop() {
        if (masterTask != null) {
            masterTask.cancel();
            masterTask = null;
        }
    }

    public long currentTick() {
        return tickCount;
    }

    public int animationIntervalTicks() {
        return animInterval;
    }
}
