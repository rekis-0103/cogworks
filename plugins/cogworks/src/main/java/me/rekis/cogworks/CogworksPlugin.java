package me.rekis.cogworks;

import me.rekis.cogworks.command.CogworksCommand;
import me.rekis.cogworks.core.CentralizedScheduler;
import me.rekis.cogworks.core.CogworksItems;
import me.rekis.cogworks.interaction.CogworksListener;
import me.rekis.cogworks.machine.MachineRuntimeManager;
import me.rekis.cogworks.persistence.MachineRepository;
import me.rekis.cogworks.persistence.SqliteMachineRepository;
import me.rekis.cogworks.recipe.RecipeEngine;
import me.rekis.cogworks.render.DisplayEntityRenderer;
import me.rekis.cogworks.resourcepack.ResourcePackService;
import me.rekis.cogworks.security.BasicOwnershipGuard;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Entry point for Cogworks (Gearhaven core mechanical engineering plugin, Blueprint v2.0).
 */
public final class CogworksPlugin extends JavaPlugin {

    private CogworksItems items;
    private RecipeEngine recipeEngine;
    private MachineRepository repository;
    private ResourcePackService packService;
    private DisplayEntityRenderer renderer;
    private MachineRuntimeManager runtimeManager;
    private CentralizedScheduler scheduler;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.items = new CogworksItems(this);
        this.items.registerCraftingAndSmeltingRecipes();

        this.recipeEngine = new RecipeEngine();
        loadBundledRecipes();

        String dbRelPath = getConfig().getString("persistence.sqlite-file", "data/gearhaven.db");
        this.repository = new SqliteMachineRepository(new File(getDataFolder(), dbRelPath));
        this.repository.initialize();

        this.packService = new ResourcePackService(this);
        this.packService.start();

        this.renderer = new DisplayEntityRenderer(this);
        this.runtimeManager = new MachineRuntimeManager(
                this,
                items,
                recipeEngine,
                repository,
                new BasicOwnershipGuard(),
                renderer
        );
        this.runtimeManager.loadAllLoadedWorlds();

        Bukkit.getPluginManager().registerEvents(new CogworksListener(items, runtimeManager, packService), this);

        PluginCommand cmd = getCommand("cogworks");
        if (cmd != null) {
            CogworksCommand executor = new CogworksCommand(items, runtimeManager, packService);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        this.scheduler = new CentralizedScheduler(this);
        this.scheduler.start(
                runtimeManager::tickMachineSimulation,
                () -> runtimeManager.tickAnimations(scheduler.animationIntervalTicks()),
                runtimeManager::tickEnvironmentSensors,
                runtimeManager::tickGogglesHud,
                runtimeManager::flushDirtyAsync
        );

        getLogger().info("Cogworks v" + getPluginMeta().getVersion() + " enabled on Gearhaven! "
                + "(" + items.totalRegisteredCount() + " Create-named items/blocks | "
                + "Milling: " + recipeEngine.count(RecipeEngine.Category.MILLING)
                + ", Crushing: " + recipeEngine.count(RecipeEngine.Category.CRUSHING)
                + ", Pressing: " + recipeEngine.count(RecipeEngine.Category.PRESSING)
                + ", Mixing: " + recipeEngine.count(RecipeEngine.Category.MIXING) + " recipes)");
        getLogger().info("Inspired by Create Mod by simibubi & The Create Team (MIT source reference; 100% original Cogworks assets).");
    }

    private void loadBundledRecipes() {
        loadRecipeResource(RecipeEngine.Category.MILLING, "recipes/milling.json");
        loadRecipeResource(RecipeEngine.Category.PRESSING, "recipes/pressing.json");
        loadRecipeResource(RecipeEngine.Category.CRUSHING, "recipes/crushing.json");
        loadRecipeResource(RecipeEngine.Category.MIXING, "recipes/mixing.json");
    }

    private void loadRecipeResource(RecipeEngine.Category category, String resourcePath) {
        try (InputStream in = getResource(resourcePath)) {
            if (in == null) {
                getLogger().warning("Missing recipe resource: " + resourcePath);
                return;
            }
            recipeEngine.loadFromJson(category, new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            getLogger().severe("Failed to load recipes from " + resourcePath + ": " + e.getMessage());
        }
    }

    @Override
    public void onDisable() {
        if (scheduler != null) {
            scheduler.stop();
        }
        if (runtimeManager != null) {
            runtimeManager.shutdown();
        }
        if (packService != null) {
            packService.stop();
        }
        if (repository != null) {
            repository.close();
        }
        getLogger().info("Cogworks disabled cleanly.");
    }
}
