package com.cogworks;

import com.cogworks.command.CogworksCommand;
import com.cogworks.core.CogworksItems;
import com.cogworks.kinetic.KineticWorldManager;
import com.cogworks.listener.CogworksListener;
import com.cogworks.render.DisplayEntityRenderer;
import com.cogworks.resourcepack.EmbeddedResourcePackServer;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Entry point for the Cogworks plugin (Create Mod kinetics for Vanilla Minecraft clients).
 */
public final class CogworksPlugin extends JavaPlugin {

    private CogworksItems items;
    private DisplayEntityRenderer renderer;
    private KineticWorldManager worldManager;
    private EmbeddedResourcePackServer packServer;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.items = new CogworksItems(this);
        this.items.registerCraftingRecipes();

        this.packServer = new EmbeddedResourcePackServer(this);
        this.packServer.start();

        this.renderer = new DisplayEntityRenderer(this);
        this.worldManager = new KineticWorldManager(this, items, renderer);
        this.worldManager.loadAllWorlds();

        Bukkit.getPluginManager().registerEvents(new CogworksListener(items, worldManager, packServer), this);

        PluginCommand cmd = getCommand("cogworks");
        if (cmd != null) {
            CogworksCommand executor = new CogworksCommand(items, worldManager, packServer);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        int animInterval = Math.max(1, getConfig().getInt("kinetics.animation-interval-ticks", 2));
        int waterInterval = Math.max(5, getConfig().getInt("kinetics.water-check-interval-ticks", 10));
        int hudInterval = Math.max(2, getConfig().getInt("kinetics.hud-interval-ticks", 5));
        int autosaveInterval = Math.max(100, getConfig().getInt("kinetics.autosave-interval-ticks", 600));

        Bukkit.getScheduler().runTaskTimer(this, () -> worldManager.tickAnimations(animInterval), 1L, animInterval);
        Bukkit.getScheduler().runTaskTimer(this, () -> worldManager.tickEnvironmentSensors(), 10L, waterInterval);
        Bukkit.getScheduler().runTaskTimer(this, () -> worldManager.tickGogglesHud(), 10L, hudInterval);
        Bukkit.getScheduler().runTaskTimer(this, () -> worldManager.saveIfDirty(), autosaveInterval, autosaveInterval);

        getLogger().info("Cogworks v" + getPluginMeta().getVersion() + " enabled! Ready for kinetic engineering.");
    }

    @Override
    public void onDisable() {
        if (worldManager != null) {
            worldManager.shutdown();
        }
        if (packServer != null) {
            packServer.stop();
        }
        getLogger().info("Cogworks disabled cleanly.");
    }
}
