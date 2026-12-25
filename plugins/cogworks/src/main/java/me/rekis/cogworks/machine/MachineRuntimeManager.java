package me.rekis.cogworks.machine;

import me.rekis.cogworks.core.CogworksItems;
import me.rekis.cogworks.kinetic.Axis3D;
import me.rekis.cogworks.kinetic.BlockPos;
import me.rekis.cogworks.kinetic.KineticBlockType;
import me.rekis.cogworks.kinetic.KineticNetworkSolver;
import me.rekis.cogworks.kinetic.KineticNode;
import me.rekis.cogworks.kinetic.NetworkStatus;
import me.rekis.cogworks.kinetic.Rational;
import me.rekis.cogworks.kinetic.WaterFlowTorque;
import me.rekis.cogworks.persistence.MachineInventoryRecord;
import me.rekis.cogworks.persistence.MachineRecord;
import me.rekis.cogworks.persistence.MachineRepository;
import me.rekis.cogworks.recipe.RecipeEngine;
import me.rekis.cogworks.render.DisplayEntityRenderer;
import me.rekis.cogworks.security.OwnershipGuard;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Coordinates world machines, chunk-indexed SQLite persistence, incremental kinetic solves,
 * Mechanical Press + Depot + Millstone processing, ownership checks, and benchmark spawning.
 */
public final class MachineRuntimeManager {

    private static final Rational[] CREATIVE_MOTOR_SPEEDS = {
            Rational.of(16), Rational.of(32), Rational.of(64), Rational.of(128), Rational.of(256),
            Rational.of(-32), Rational.of(-64), Rational.of(-128)
    };
    private static final Rational[] SPEED_CONTROLLER_RATIOS = {
            Rational.ONE, Rational.TWO, Rational.of(4), Rational.of(8),
            Rational.MINUS_ONE, Rational.MINUS_TWO, Rational.of(-4), Rational.HALF
    };

    private final Plugin plugin;
    private final CogworksItems items;
    private final RecipeEngine recipes;
    private final MachineRepository repository;
    private final OwnershipGuard ownershipGuard;
    private final DisplayEntityRenderer renderer;
    private final KineticNetworkSolver solver;

    private final int maxMachinesPerChunk;
    private final int redstoneDebounceTicks;

    private final Map<UUID, Map<BlockPos, KineticNode>> worldNodes = new HashMap<>();
    private final Map<UUID, Map<BlockPos, ItemStack>> depotItems = new HashMap<>();
    private final Map<UUID, Map<BlockPos, Long>> handCrankExpiryTicks = new HashMap<>();
    private final Map<UUID, Set<BlockPos>> dirtyMachines = new HashMap<>();
    private final Map<UUID, List<BlockPos>> benchmarkSpawns = new HashMap<>();

    private long currentTick = 0L;

    public MachineRuntimeManager(
            Plugin plugin,
            CogworksItems items,
            RecipeEngine recipes,
            MachineRepository repository,
            OwnershipGuard ownershipGuard,
            DisplayEntityRenderer renderer
    ) {
        this.plugin = plugin;
        this.items = items;
        this.recipes = recipes;
        this.repository = repository;
        this.ownershipGuard = ownershipGuard;
        this.renderer = renderer;
        this.maxMachinesPerChunk = plugin.getConfig().getInt("kinetics.max-machines-per-chunk", 64);
        this.redstoneDebounceTicks = plugin.getConfig().getInt("kinetics.redstone-debounce-ticks", 5);
        int maxNodes = plugin.getConfig().getInt("kinetics.max-nodes-per-network", 512);
        this.solver = new KineticNetworkSolver(maxNodes);
    }

    public OwnershipGuard ownershipGuard() {
        return ownershipGuard;
    }

    public void loadAllLoadedWorlds() {
        for (World world : Bukkit.getWorlds()) {
            loadWorld(world);
        }
    }

    public void loadWorld(World world) {
        renderer.purgeOrphanDisplays(world);
        worldNodes.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        depotItems.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());

        // Only hydrate machines belonging to currently loaded chunks (zero force-loading!)
        int loadedCount = 0;
        for (Chunk chunk : world.getLoadedChunks()) {
            loadedCount += hydrateChunk(world, chunk.getX(), chunk.getZ());
        }

        if (loadedCount > 0) {
            solveAllLoaded(world);
        }
        plugin.getLogger().info("Hydrated " + loadedCount + " machines in loaded chunks of world '" + world.getName() + "'.");
    }

    public void onChunkLoad(World world, int chunkX, int chunkZ) {
        int loaded = hydrateChunk(world, chunkX, chunkZ);
        if (loaded > 0) {
            List<BlockPos> seeds = new ArrayList<>();
            Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
            if (nodes != null) {
                for (BlockPos pos : nodes.keySet()) {
                    if (pos.chunkX() == chunkX && pos.chunkZ() == chunkZ) {
                        seeds.addAll(KineticNetworkSolver.affectedNeighborhood(pos));
                    }
                }
            }
            solveIncremental(world, seeds);
        }
    }

    public void onChunkUnload(World world, int chunkX, int chunkZ) {
        // Flush any dirty machines in this chunk synchronously before evicting visuals
        flushChunkDirtySync(world, chunkX, chunkZ);
        renderer.despawnChunkVisuals(world, chunkX, chunkZ);

        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        Map<BlockPos, ItemStack> depots = depotItems.get(world.getUID());
        List<BlockPos> neighborSeeds = new ArrayList<>();

        if (nodes != null) {
            Iterator<Map.Entry<BlockPos, KineticNode>> it = nodes.entrySet().iterator();
            while (it.hasNext()) {
                BlockPos pos = it.next().getKey();
                if (pos.chunkX() == chunkX && pos.chunkZ() == chunkZ) {
                    neighborSeeds.addAll(KineticNetworkSolver.affectedNeighborhood(pos));
                    it.remove();
                    if (depots != null) depots.remove(pos);
                }
            }
        }
        if (!neighborSeeds.isEmpty()) {
            solveIncremental(world, neighborSeeds);
        }
    }

    private int hydrateChunk(World world, int chunkX, int chunkZ) {
        List<MachineRecord> records = repository.findByChunk(world.getUID(), chunkX, chunkZ);
        if (records.isEmpty()) return 0;

        Map<BlockPos, KineticNode> nodes = worldNodes.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        Map<BlockPos, ItemStack> depots = depotItems.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());

        List<MachineInventoryRecord> invs = repository.findInventoriesByChunk(world.getUID(), chunkX, chunkZ);
        for (MachineInventoryRecord inv : invs) {
            if (inv.slotIndex() == 0) {
                ItemStack stack = items.fromCanonicalId(inv.itemId(), inv.amount());
                if (stack != null) {
                    depots.put(inv.pos(), stack);
                }
            }
        }

        for (MachineRecord rec : records) {
            KineticNode node = new KineticNode(rec.pos(), rec.type(), rec.axis(), rec.ownerUuid(), rec.companyId());
            node.setConfiguredRpm(rec.configuredRpm());
            node.setRedstonePowered(rec.redstonePowered());
            nodes.put(rec.pos(), node);

            Block block = world.getBlockAt(rec.pos().x(), rec.pos().y(), rec.pos().z());
            if (block.getType() != Material.BARRIER) {
                placePhysicalBlockPreservingWater(block);
            }
            updateSingleEnvironmentSensor(world, node);
            renderer.spawnOrUpdateVisual(world, node, depots.get(rec.pos()));
        }
        return records.size();
    }

    public KineticNode getNode(Block block) {
        return getNode(block.getWorld(), new BlockPos(block.getX(), block.getY(), block.getZ()));
    }

    public KineticNode getNode(World world, BlockPos pos) {
        return worldNodes.getOrDefault(world.getUID(), Collections.emptyMap()).get(pos);
    }

    public Map<BlockPos, KineticNode> getNodes(World world) {
        return worldNodes.getOrDefault(world.getUID(), Collections.emptyMap());
    }

    public boolean canPlaceInChunk(World world, BlockPos pos) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null) return true;
        int count = 0;
        for (BlockPos existing : nodes.keySet()) {
            if (existing.chunkX() == pos.chunkX() && existing.chunkZ() == pos.chunkZ()) {
                count++;
                if (count >= maxMachinesPerChunk) return false;
            }
        }
        return true;
    }

    public KineticNode placeNode(World world, BlockPos pos, KineticBlockType type, Axis3D axis, UUID ownerUuid) {
        Map<BlockPos, KineticNode> nodes = worldNodes.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        if (type == KineticBlockType.GEARBOX || type == KineticBlockType.MILLSTONE
                || type == KineticBlockType.DEPOT || type == KineticBlockType.BASIN
                || type == KineticBlockType.MECHANICAL_MIXER || type == KineticBlockType.BLAZE_BURNER
                || type == KineticBlockType.TURNTABLE) {
            axis = Axis3D.Y;
        } else if (type == KineticBlockType.VERTICAL_GEARBOX && axis == Axis3D.Y) {
            axis = Axis3D.X;
        } else if (type == KineticBlockType.MECHANICAL_PRESS && axis == Axis3D.Y) {
            axis = Axis3D.X;
        }

        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        placePhysicalBlockPreservingWater(block);

        KineticNode node = new KineticNode(pos, type, axis, ownerUuid, null);
        node.setRedstonePowered(isRedstonePowered(block));
        nodes.put(pos, node);

        updateSingleEnvironmentSensor(world, node);
        solveIncremental(world, KineticNetworkSolver.affectedNeighborhood(pos));
        markDirty(world.getUID(), pos);
        return node;
    }

    public KineticNode removeNode(World world, BlockPos pos, UUID actorUuid) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null) return null;
        KineticNode removed = nodes.remove(pos);
        if (removed == null) return null;

        // Drop held Depot item safely (atomic remove-before-grant!)
        Map<BlockPos, ItemStack> depots = depotItems.get(world.getUID());
        if (depots != null) {
            ItemStack held = depots.remove(pos);
            if (held != null && !held.getType().isAir()) {
                world.dropItemNaturally(new Location(world, pos.x() + 0.5, pos.y() + 0.8, pos.z() + 0.5), held);
            }
        }

        Map<BlockPos, Long> cranks = handCrankExpiryTicks.get(world.getUID());
        if (cranks != null) cranks.remove(pos);

        Set<BlockPos> dirty = dirtyMachines.get(world.getUID());
        if (dirty != null) dirty.remove(pos);

        renderer.removeVisual(world, pos);
        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        restorePhysicalBlockPreservingWater(block);

        repository.delete(world.getUID(), pos);
        if (actorUuid != null) {
            repository.recordAudit(actorUuid, "REMOVE", pos.toKey(), removed.type().id());
        }

        solveIncremental(world, KineticNetworkSolver.affectedNeighborhood(pos));
        return removed;
    }

    public void rotateWithWrench(Player player, World world, KineticNode node) {
        if (node.type() == KineticBlockType.CREATIVE_MOTOR) {
            Rational current = node.configuredRpm();
            Rational next = CREATIVE_MOTOR_SPEEDS[0];
            for (int i = 0; i < CREATIVE_MOTOR_SPEEDS.length; i++) {
                if (CREATIVE_MOTOR_SPEEDS[i].equals(current)) {
                    next = CREATIVE_MOTOR_SPEEDS[(i + 1) % CREATIVE_MOTOR_SPEEDS.length];
                    break;
                }
            }
            node.setConfiguredRpm(next);
            solveIncremental(world, KineticNetworkSolver.affectedNeighborhood(node.pos()));
            markDirty(world.getUID(), node.pos());
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, 1.4f);
            player.sendActionBar(Component.text("Creative Motor RPM: " + next.toDisplayString() + " RPM", NamedTextColor.LIGHT_PURPLE));
            return;
        }

        if (node.type() == KineticBlockType.ROTATION_SPEED_CONTROLLER) {
            Rational current = node.configuredRpm().isZero() ? Rational.ONE : node.configuredRpm();
            Rational next = SPEED_CONTROLLER_RATIOS[0];
            for (int i = 0; i < SPEED_CONTROLLER_RATIOS.length; i++) {
                if (SPEED_CONTROLLER_RATIOS[i].equals(current)) {
                    next = SPEED_CONTROLLER_RATIOS[(i + 1) % SPEED_CONTROLLER_RATIOS.length];
                    break;
                }
            }
            node.setConfiguredRpm(next);
            solveIncremental(world, KineticNetworkSolver.affectedNeighborhood(node.pos()));
            markDirty(world.getUID(), node.pos());
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.3f);
            player.sendActionBar(Component.text("Rotation Speed Controller Ratio: " + next + "x", NamedTextColor.GOLD));
            return;
        }

        if (node.type() == KineticBlockType.MILLSTONE || node.type() == KineticBlockType.GEARBOX
                || node.type() == KineticBlockType.DEPOT || node.type() == KineticBlockType.BASIN
                || node.type() == KineticBlockType.MECHANICAL_MIXER || node.type() == KineticBlockType.BLAZE_BURNER
                || node.type() == KineticBlockType.TURNTABLE) {
            player.sendActionBar(Component.text(node.type().displayName() + " memiliki sumbu tetap (Y).", NamedTextColor.GRAY));
            return;
        }

        Axis3D nextAxis = switch (node.axis()) {
            case Y -> Axis3D.X;
            case X -> Axis3D.Z;
            case Z -> (node.type() == KineticBlockType.VERTICAL_GEARBOX || node.type() == KineticBlockType.MECHANICAL_PRESS)
                    ? Axis3D.X : Axis3D.Y;
        };
        node.setAxis(nextAxis);
        updateSingleEnvironmentSensor(world, node);
        solveIncremental(world, KineticNetworkSolver.affectedNeighborhood(node.pos()));
        markDirty(world.getUID(), node.pos());
        player.playSound(player.getLocation(), Sound.BLOCK_COPPER_PLACE, 0.7f, 1.3f);
        player.sendActionBar(Component.text("Sumbu " + node.type().displayName() + " -> " + nextAxis.name(), NamedTextColor.GOLD));
    }

    public void crankHandCrank(Player player, World world, KineticNode node, boolean reverse) {
        if (node.type() != KineticBlockType.HAND_CRANK) return;
        Rational rpm = reverse ? node.type().defaultBaseRpm().negate() : node.type().defaultBaseRpm();
        node.setConfiguredRpm(rpm);
        node.setGeneratorActive(true);
        handCrankExpiryTicks
                .computeIfAbsent(world.getUID(), ignored -> new HashMap<>())
                .put(node.pos(), currentTick + 25L);

        solveIncremental(world, KineticNetworkSolver.affectedNeighborhood(node.pos()));
        world.playSound(
                new Location(world, node.pos().x() + 0.5, node.pos().y() + 0.5, node.pos().z() + 0.5),
                Sound.BLOCK_WOODEN_BUTTON_CLICK_ON, 0.7f, reverse ? 0.85f : 1.15f
        );
    }

    /**
     * Depot right-click interaction: place item onto empty depot, or take item back into inventory.
     */
    public void interactDepot(Player player, World world, KineticNode depotNode, ItemStack handItem) {
        Map<BlockPos, ItemStack> depots = depotItems.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        ItemStack existing = depots.get(depotNode.pos());

        // If depot already holds an item -> take it back atomically
        if (existing != null && !existing.getType().isAir()) {
            depots.remove(depotNode.pos());
            repository.deleteInventorySlot(world.getUID(), depotNode.pos(), 0);
            var leftover = player.getInventory().addItem(existing);
            leftover.values().forEach(it -> world.dropItemNaturally(player.getLocation(), it));
            renderer.spawnOrUpdateVisual(world, depotNode, null);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.2f);
            return;
        }

        // Empty depot -> place held stack onto depot (remove-before-grant!)
        if (handItem == null || handItem.getType().isAir()) return;
        String canonicalId = items.toCanonicalId(handItem);
        if (canonicalId == null) return;

        ItemStack placed = handItem.clone();
        handItem.setAmount(0);
        depots.put(depotNode.pos(), placed);
        repository.upsertInventorySlot(new MachineInventoryRecord(world.getUID(), depotNode.pos(), 0, canonicalId, placed.getAmount()));
        renderer.spawnOrUpdateVisual(world, depotNode, placed);
        player.playSound(player.getLocation(), Sound.BLOCK_STONE_PLACE, 0.6f, 1.2f);
    }

    /**
     * Interactive Millstone grinding using data-driven RecipeEngine.
     */
    public boolean tryGrindInMillstone(Player player, World world, KineticNode node, ItemStack handItem) {
        if (node.type() != KineticBlockType.MILLSTONE || handItem == null || handItem.getType().isAir()) {
            return false;
        }
        if (node.hasSpeedConflict()) {
            player.sendActionBar(Component.text("✖ Millstone SPEED CONFLICT! Perbaiki arah gir.", NamedTextColor.DARK_RED));
            return true;
        }
        if (node.isOverstressed()) {
            player.sendActionBar(Component.text("⚠ Millstone OVERSTRESSED! Tambahkan Water Wheel / kurangi RPM.", NamedTextColor.RED));
            return true;
        }
        if (node.speedRpm().isZero()) {
            player.sendActionBar(Component.text("⚙ Millstone belum berputar! Sambungkan ke tenaga kinetik.", NamedTextColor.YELLOW));
            return true;
        }

        String inputId = items.toCanonicalId(handItem);
        Optional<RecipeEngine.MachineRecipe> opt = recipes.find(RecipeEngine.Category.MILLING, inputId);
        if (opt.isEmpty()) {
            return false;
        }
        RecipeEngine.MachineRecipe recipe = opt.get();
        ItemStack output = items.fromCanonicalId(recipe.outputId(), recipe.outputCount());
        if (output == null) return false;

        // Atomic remove-before-grant
        handItem.setAmount(handItem.getAmount() - 1);
        Location dropLoc = new Location(world, node.pos().x() + 0.5, node.pos().y() + 1.1, node.pos().z() + 0.5);
        world.dropItem(dropLoc, output);
        world.spawnParticle(Particle.CLOUD, dropLoc, 6, 0.2, 0.1, 0.2, 0.02);
        float pitch = 1.0f + Math.min(0.6f, node.speedRpm().abs().toFloat() / 128f);
        world.playSound(dropLoc, Sound.BLOCK_GRINDSTONE_USE, 0.8f, pitch);
        player.sendActionBar(Component.text(
                "⚙ Millstone (" + node.speedRpm().abs().toDisplayString() + " RPM) -> " + recipe.outputCount() + "x " + recipe.outputId(),
                NamedTextColor.GREEN
        ));
        return true;
    }

    /**
     * Interactive Crushing Wheel grinding via RecipeEngine.Category.CRUSHING.
     */
    public boolean tryCrushInCrushingWheel(Player player, World world, KineticNode node, ItemStack handItem) {
        if (node.type() != KineticBlockType.CRUSHING_WHEEL || handItem == null || handItem.getType().isAir()) {
            return false;
        }
        if (node.hasSpeedConflict() || node.isOverstressed() || node.speedRpm().isZero()) {
            player.sendActionBar(Component.text("⚙ Crushing Wheel butuh tenaga kinetik aktif!", NamedTextColor.YELLOW));
            return true;
        }
        String inputId = items.toCanonicalId(handItem);
        Optional<RecipeEngine.MachineRecipe> opt = recipes.find(RecipeEngine.Category.CRUSHING, inputId);
        if (opt.isEmpty()) return false;

        RecipeEngine.MachineRecipe recipe = opt.get();
        ItemStack output = items.fromCanonicalId(recipe.outputId(), recipe.outputCount());
        if (output == null) return false;

        handItem.setAmount(handItem.getAmount() - 1);
        Location dropLoc = new Location(world, node.pos().x() + 0.5, node.pos().y() + 1.1, node.pos().z() + 0.5);
        world.dropItem(dropLoc, output);
        world.spawnParticle(Particle.CRIT, dropLoc, 10, 0.25, 0.15, 0.25, 0.05);
        world.playSound(dropLoc, Sound.BLOCK_BASALT_BREAK, 0.8f, 1.1f);
        player.sendActionBar(Component.text(
                "⚙ Crushing Wheel (" + node.speedRpm().abs().toDisplayString() + " RPM) -> " + recipe.outputCount() + "x " + recipe.outputId(),
                NamedTextColor.GREEN
        ));
        return true;
    }

    /**
     * Interactive Mechanical Saw: converts any vanilla log into 6x matching planks when spinning.
     */
    public boolean trySawInMechanicalSaw(Player player, World world, KineticNode node, ItemStack handItem) {
        if (node.type() != KineticBlockType.MECHANICAL_SAW || handItem == null || handItem.getType().isAir()) {
            return false;
        }
        Material plank = logToPlanks(handItem.getType());
        if (plank == null) return false;
        if (node.hasSpeedConflict() || node.isOverstressed() || node.speedRpm().isZero()) {
            player.sendActionBar(Component.text("⚙ Mechanical Saw butuh tenaga kinetik aktif!", NamedTextColor.YELLOW));
            return true;
        }
        handItem.setAmount(handItem.getAmount() - 1);
        Location dropLoc = new Location(world, node.pos().x() + 0.5, node.pos().y() + 1.1, node.pos().z() + 0.5);
        world.dropItem(dropLoc, new ItemStack(plank, 6));
        world.spawnParticle(Particle.CRIT, dropLoc, 8, 0.2, 0.1, 0.2, 0.03);
        world.playSound(dropLoc, Sound.UI_STONECUTTER_TAKE_RESULT, 0.8f, 1.2f);
        player.sendActionBar(Component.text("⚙ Mechanical Saw -> 6x " + plank.name(), NamedTextColor.GREEN));
        return true;
    }

    public boolean tryFuelBlazeBurner(Player player, World world, KineticNode node, ItemStack handItem) {
        if (node.type() != KineticBlockType.BLAZE_BURNER || handItem == null || handItem.getType().isAir()) {
            return false;
        }
        String cid = items.getCustomItemId(handItem);
        boolean isBlazeCake = CogworksItems.ID_BLAZE_CAKE.equals(cid);
        boolean isCoal = handItem.getType() == Material.COAL || handItem.getType() == Material.CHARCOAL || handItem.getType() == Material.BLAZE_ROD;
        if (!isBlazeCake && !isCoal) return false;

        handItem.setAmount(handItem.getAmount() - 1);
        node.setRedstonePowered(true);
        markDirty(world.getUID(), node.pos());
        Location loc = new Location(world, node.pos().x() + 0.5, node.pos().y() + 0.8, node.pos().z() + 0.5);
        world.spawnParticle(isBlazeCake ? Particle.SOUL_FIRE_FLAME : Particle.FLAME, loc, 18, 0.25, 0.25, 0.25, 0.03);
        world.playSound(loc, Sound.ITEM_FIRECHARGE_USE, 0.8f, isBlazeCake ? 1.4f : 1.0f);
        player.sendActionBar(Component.text(
                isBlazeCake ? "🔥 Blaze Burner SUPERHEATED!" : "🔥 Blaze Burner menyala (Heated)!",
                isBlazeCake ? NamedTextColor.AQUA : NamedTextColor.GOLD
        ));
        return true;
    }

    public void showGaugeReadout(Player player, World world, KineticNode node) {
        player.sendActionBar(formatGogglesHud(world, node));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1.6f);
    }

    private static Material logToPlanks(Material log) {
        return switch (log) {
            case OAK_LOG, STRIPPED_OAK_LOG, OAK_WOOD -> Material.OAK_PLANKS;
            case SPRUCE_LOG, STRIPPED_SPRUCE_LOG, SPRUCE_WOOD -> Material.SPRUCE_PLANKS;
            case BIRCH_LOG, STRIPPED_BIRCH_LOG, BIRCH_WOOD -> Material.BIRCH_PLANKS;
            case JUNGLE_LOG, STRIPPED_JUNGLE_LOG, JUNGLE_WOOD -> Material.JUNGLE_PLANKS;
            case ACACIA_LOG, STRIPPED_ACACIA_LOG, ACACIA_WOOD -> Material.ACACIA_PLANKS;
            case DARK_OAK_LOG, STRIPPED_DARK_OAK_LOG, DARK_OAK_WOOD -> Material.DARK_OAK_PLANKS;
            case MANGROVE_LOG, STRIPPED_MANGROVE_LOG, MANGROVE_WOOD -> Material.MANGROVE_PLANKS;
            case CHERRY_LOG, STRIPPED_CHERRY_LOG, CHERRY_WOOD -> Material.CHERRY_PLANKS;
            case CRIMSON_STEM, STRIPPED_CRIMSON_STEM -> Material.CRIMSON_PLANKS;
            case WARPED_STEM, STRIPPED_WARPED_STEM -> Material.WARPED_PLANKS;
            default -> null;
        };
    }

    /**
     * Master 1-tick simulation bucket (Hand Crank timers, Mechanical Press/Mixer, Belt/Fan/Turntable).
     */
    public void tickMachineSimulation() {
        currentTick++;
        for (World world : Bukkit.getWorlds()) {
            // 1. Hand Crank expiry
            Map<BlockPos, Long> cranks = handCrankExpiryTicks.get(world.getUID());
            if (cranks != null && !cranks.isEmpty()) {
                List<BlockPos> expiredSeeds = new ArrayList<>();
                Iterator<Map.Entry<BlockPos, Long>> it = cranks.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<BlockPos, Long> entry = it.next();
                    if (currentTick >= entry.getValue()) {
                        KineticNode node = getNode(world, entry.getKey());
                        if (node != null && node.isGeneratorActive()) {
                            node.setGeneratorActive(false);
                            expiredSeeds.addAll(KineticNetworkSolver.affectedNeighborhood(node.pos()));
                        }
                        it.remove();
                    }
                }
                if (!expiredSeeds.isEmpty()) {
                    solveIncremental(world, expiredSeeds);
                }
            }

            // 2. Active machine simulation (Mechanical Press, Mechanical Mixer, Belt, Fan, Turntable, Ejector)
            Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
            Map<BlockPos, ItemStack> depots = depotItems.get(world.getUID());
            if (nodes == null || nodes.isEmpty()) continue;

            for (KineticNode node : nodes.values()) {
                if (node.type() == KineticBlockType.MECHANICAL_PRESS) {
                    node.tickPressAnimation();
                    if (node.status() != NetworkStatus.OK || node.speedRpm().isZero() || depots == null) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    KineticNode depot = findPlatformBelow(nodes, node.pos(), KineticBlockType.DEPOT);
                    if (depot == null) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    ItemStack inputStack = depots.get(depot.pos());
                    if (inputStack == null || inputStack.getType().isAir()) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    String inputId = items.toCanonicalId(inputStack);
                    Optional<RecipeEngine.MachineRecipe> opt = recipes.find(RecipeEngine.Category.PRESSING, inputId);
                    if (opt.isEmpty()) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    int rpmStep = Math.max(1, (int) Math.ceil(node.speedRpm().abs().toDouble() / 16.0));
                    int nextProgress = node.processTicks() + rpmStep;
                    RecipeEngine.MachineRecipe recipe = opt.get();
                    if (nextProgress >= recipe.baseProcessingTicks()) {
                        node.setProcessTicks(0);
                        node.triggerPressSlam(6);
                        executePressStamp(world, depot, inputStack, recipe);
                    } else {
                        node.setProcessTicks(nextProgress);
                    }
                } else if (node.type() == KineticBlockType.MECHANICAL_MIXER) {
                    if (node.status() != NetworkStatus.OK || node.speedRpm().abs().toDouble() < 32.0 || depots == null) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    KineticNode basin = findPlatformBelow(nodes, node.pos(), KineticBlockType.BASIN);
                    if (basin == null) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    ItemStack inputStack = depots.get(basin.pos());
                    if (inputStack == null || inputStack.getType().isAir()) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    Optional<RecipeEngine.MachineRecipe> opt = recipes.find(RecipeEngine.Category.MIXING, items.toCanonicalId(inputStack));
                    if (opt.isEmpty()) {
                        node.setProcessTicks(0);
                        continue;
                    }
                    int rpmStep = Math.max(1, (int) Math.ceil(node.speedRpm().abs().toDouble() / 32.0));
                    int nextProgress = node.processTicks() + rpmStep;
                    RecipeEngine.MachineRecipe recipe = opt.get();
                    if (nextProgress >= recipe.baseProcessingTicks()) {
                        node.setProcessTicks(0);
                        executePressStamp(world, basin, inputStack, recipe);
                    } else {
                        node.setProcessTicks(nextProgress);
                    }
                } else if ((currentTick % 4 == 0) && node.status() == NetworkStatus.OK && !node.speedRpm().isZero()) {
                    if (node.type() == KineticBlockType.BELT) {
                        tickBeltTransport(world, node);
                    } else if (node.type() == KineticBlockType.ENCASED_FAN) {
                        tickEncasedFanAirflow(world, node);
                    } else if (node.type() == KineticBlockType.WEIGHTED_EJECTOR) {
                        tickWeightedEjector(world, node);
                    }
                }
            }
        }
    }

    private void tickBeltTransport(World world, KineticNode belt) {
        Location center = new Location(world, belt.pos().x() + 0.5, belt.pos().y() + 1.05, belt.pos().z() + 0.5);
        double speed = Math.min(0.28, Math.max(0.05, belt.speedRpm().abs().toDouble() / 160.0));
        double sign = belt.speedRpm().signum() >= 0 ? 1.0 : -1.0;
        Vector vel = (belt.axis() == Axis3D.X) ? new Vector(0, 0, sign * speed) : new Vector(sign * speed, 0, 0);
        for (Entity entity : world.getNearbyEntities(center, 0.55, 0.45, 0.55)) {
            if (entity instanceof Item) {
                entity.setVelocity(vel);
            }
        }
    }

    private void tickEncasedFanAirflow(World world, KineticNode fan) {
        double sign = fan.speedRpm().signum() >= 0 ? 1.0 : -1.0;
        double power = Math.min(0.45, Math.max(0.10, fan.speedRpm().abs().toDouble() / 128.0));
        Vector push = switch (fan.axis()) {
            case X -> new Vector(sign * power, 0.02, 0);
            case Y -> new Vector(0, sign * power, 0);
            case Z -> new Vector(0, 0.02, sign * power);
        };
        Location zone = new Location(
                world,
                fan.pos().x() + 0.5 + push.getX() * 4.0,
                fan.pos().y() + 0.5 + push.getY() * 4.0,
                fan.pos().z() + 0.5 + push.getZ() * 4.0
        );
        for (Entity entity : world.getNearbyEntities(zone, 1.2, 1.2, 1.2)) {
            if (entity instanceof Item) {
                entity.setVelocity(entity.getVelocity().multiply(0.5).add(push));
            }
        }
    }

    private void tickWeightedEjector(World world, KineticNode ejector) {
        Location top = new Location(world, ejector.pos().x() + 0.5, ejector.pos().y() + 1.0, ejector.pos().z() + 0.5);
        double sign = ejector.speedRpm().signum() >= 0 ? 1.0 : -1.0;
        Vector launch = (ejector.axis() == Axis3D.X) ? new Vector(0, 0.72, sign * 0.65) : new Vector(sign * 0.65, 0.72, 0);
        for (Entity entity : world.getNearbyEntities(top, 0.5, 0.4, 0.5)) {
            if (entity instanceof Item || entity instanceof Player) {
                entity.setVelocity(launch);
                world.playSound(top, Sound.BLOCK_PISTON_EXTEND, 0.5f, 1.4f);
            }
        }
    }

    private KineticNode findPlatformBelow(Map<BlockPos, KineticNode> nodes, BlockPos machinePos, KineticBlockType targetType) {
        KineticNode twoBelow = nodes.get(machinePos.offset(0, -2, 0));
        if (twoBelow != null && twoBelow.type() == targetType) return twoBelow;
        KineticNode oneBelow = nodes.get(machinePos.offset(0, -1, 0));
        if (oneBelow != null && oneBelow.type() == targetType) return oneBelow;
        return null;
    }

    private void executePressStamp(World world, KineticNode depot, ItemStack inputStack, RecipeEngine.MachineRecipe recipe) {
        ItemStack output = items.fromCanonicalId(recipe.outputId(), recipe.outputCount());
        if (output == null) return;

        Map<BlockPos, ItemStack> depots = depotItems.get(world.getUID());
        int remaining = inputStack.getAmount() - 1;
        Location effectLoc = new Location(world, depot.pos().x() + 0.5, depot.pos().y() + 1.0, depot.pos().z() + 0.5);

        if (remaining <= 0) {
            // Replace directly on Depot so player sees the freshly stamped Sheet!
            depots.put(depot.pos(), output);
            repository.upsertInventorySlot(new MachineInventoryRecord(world.getUID(), depot.pos(), 0, recipe.outputId(), output.getAmount()));
            renderer.spawnOrUpdateVisual(world, depot, output);
        } else {
            // Decrement input stack on Depot and eject stamped Sheet cleanly
            inputStack.setAmount(remaining);
            String inputId = items.toCanonicalId(inputStack);
            repository.upsertInventorySlot(new MachineInventoryRecord(world.getUID(), depot.pos(), 0, inputId, remaining));
            renderer.spawnOrUpdateVisual(world, depot, inputStack);
            world.dropItem(effectLoc, output);
        }

        world.playSound(effectLoc, Sound.BLOCK_ANVIL_LAND, 0.45f, 1.35f);
        world.spawnParticle(Particle.CRIT, effectLoc, 8, 0.2, 0.1, 0.2, 0.05);
    }

    public void tickAnimations(int intervalTicks) {
        for (World world : Bukkit.getWorlds()) {
            Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
            if (nodes != null && !nodes.isEmpty()) {
                Map<BlockPos, ItemStack> depots = depotItems.getOrDefault(world.getUID(), Collections.emptyMap());
                renderer.tickAnimations(world, nodes, depots, intervalTicks);
            }
        }
    }

    public void tickEnvironmentSensors() {
        for (World world : Bukkit.getWorlds()) {
            Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
            if (nodes == null || nodes.isEmpty()) continue;

            List<BlockPos> changedSeeds = new ArrayList<>();
            for (KineticNode node : nodes.values()) {
                if (!world.isChunkLoaded(node.pos().chunkX(), node.pos().chunkZ())) continue;
                if (updateSingleEnvironmentSensor(world, node)) {
                    changedSeeds.addAll(KineticNetworkSolver.affectedNeighborhood(node.pos()));
                    markDirty(world.getUID(), node.pos());
                }
            }
            if (!changedSeeds.isEmpty()) {
                solveIncremental(world, changedSeeds);
            }
        }
    }

    public void syncRedstoneAround(Block centerBlock) {
        World world = centerBlock.getWorld();
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null || nodes.isEmpty()) return;

        List<BlockPos> changedSeeds = new ArrayList<>();
        BlockPos base = new BlockPos(centerBlock.getX(), centerBlock.getY(), centerBlock.getZ());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    KineticNode node = nodes.get(base.offset(dx, dy, dz));
                    if (node == null) continue;
                    if (node.type() != KineticBlockType.CLUTCH
                            && node.type() != KineticBlockType.GEARSHIFT
                            && node.type() != KineticBlockType.ADJUSTABLE_CHAIN_GEARSHIFT) continue;

                    // Redstone debounce guardrail against 20 Hz clocks
                    if (currentTick - node.lastRedstoneToggleTick() < redstoneDebounceTicks) continue;

                    Block b = world.getBlockAt(node.pos().x(), node.pos().y(), node.pos().z());
                    boolean powered = isRedstonePowered(b);
                    if (powered != node.isRedstonePowered()) {
                        node.setRedstonePowered(powered);
                        node.setLastRedstoneToggleTick(currentTick);
                        changedSeeds.addAll(KineticNetworkSolver.affectedNeighborhood(node.pos()));
                        markDirty(world.getUID(), node.pos());
                    }
                }
            }
        }
        if (!changedSeeds.isEmpty()) {
            solveIncremental(world, changedSeeds);
        }
    }

    public void tickGogglesHud() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Copper Backtank passive underwater air supply
            if (items.isBacktank(player.getInventory().getChestplate()) && player.isInWater()) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 40, 0, true, false, false));
            }

            boolean wearingGoggles = items.isGoggles(player.getInventory().getHelmet());
            boolean holdingWrench = items.isWrench(player.getInventory().getItemInMainHand());
            if (!wearingGoggles && !holdingWrench) continue;

            RayTraceResult ray = player.rayTraceBlocks(6.0, FluidCollisionMode.NEVER);
            if (ray == null || ray.getHitBlock() == null) continue;

            KineticNode node = getNode(ray.getHitBlock());
            if (node == null) continue;

            player.sendActionBar(formatGogglesHud(ray.getHitBlock().getWorld(), node));
        }
    }

    private Component formatGogglesHud(World world, KineticNode node) {
        String name = node.type().displayName();
        if (node.type() == KineticBlockType.DEPOT || node.type() == KineticBlockType.BASIN) {
            ItemStack held = depotItems.getOrDefault(world.getUID(), Collections.emptyMap()).get(node.pos());
            String content = (held == null || held.getType().isAir()) ? "Kosong" : (held.getAmount() + "x " + items.toCanonicalId(held));
            return Component.text("⚙ " + name + " | Isi: " + content, NamedTextColor.GRAY);
        }
        if (node.hasSpeedConflict()) {
            String reason = node.conflictReason() != null ? node.conflictReason() : "Periksa rasio/arah gir";
            return Component.text("✖ " + name + " | SPEED CONFLICT: " + reason, NamedTextColor.DARK_RED);
        }
        if (node.isOverstressed()) {
            return Component.text(
                    "⚠ " + name + " | OVERSTRESSED! (" + node.networkStressUsed().toDisplayString()
                            + " / " + node.networkStressCapacity().toDisplayString() + " SU)",
                    NamedTextColor.RED
            );
        }
        String rpmStr = node.speedRpm().abs().toDisplayString();
        String dir = node.speedRpm().isZero() ? "Idle" : (node.speedRpm().signum() > 0 ? "CW" : "CCW");
        String boundaryTag = node.hasUnloadedBoundary() ? " [Chunk Edge]" : "";
        String text = String.format(
                "⚙ %s [%s] | %s RPM (%s) | Stress: %s / %s SU%s",
                name,
                node.axis().name(),
                rpmStr,
                dir,
                node.networkStressUsed().toDisplayString(),
                node.networkStressCapacity().toDisplayString(),
                boundaryTag
        );
        return Component.text(text, node.speedRpm().isZero() ? NamedTextColor.GRAY : NamedTextColor.GOLD);
    }

    /**
     * Async write-behind batch flush of dirty machines to SQLite.
     */
    public void flushDirtyAsync() {
        List<MachineRecord> batch = collectAndClearDirtyRecords();
        if (batch.isEmpty()) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> repository.upsertBatch(batch));
    }

    public void flushAllSync() {
        List<MachineRecord> batch = collectAndClearDirtyRecords();
        if (!batch.isEmpty()) {
            repository.upsertBatch(batch);
        }
    }

    private void flushChunkDirtySync(World world, int chunkX, int chunkZ) {
        Set<BlockPos> dirty = dirtyMachines.get(world.getUID());
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (dirty == null || dirty.isEmpty() || nodes == null) return;

        List<MachineRecord> batch = new ArrayList<>();
        Iterator<BlockPos> it = dirty.iterator();
        while (it.hasNext()) {
            BlockPos pos = it.next();
            if (pos.chunkX() == chunkX && pos.chunkZ() == chunkZ) {
                KineticNode n = nodes.get(pos);
                if (n != null) batch.add(toRecord(world.getUID(), n));
                it.remove();
            }
        }
        if (!batch.isEmpty()) {
            repository.upsertBatch(batch);
        }
    }

    private List<MachineRecord> collectAndClearDirtyRecords() {
        List<MachineRecord> batch = new ArrayList<>();
        for (Map.Entry<UUID, Set<BlockPos>> entry : dirtyMachines.entrySet()) {
            UUID worldId = entry.getKey();
            Set<BlockPos> dirtySet = entry.getValue();
            if (dirtySet.isEmpty()) continue;
            Map<BlockPos, KineticNode> nodes = worldNodes.get(worldId);
            if (nodes != null) {
                for (BlockPos pos : dirtySet) {
                    KineticNode n = nodes.get(pos);
                    if (n != null) batch.add(toRecord(worldId, n));
                }
            }
            dirtySet.clear();
        }
        return batch;
    }

    private static MachineRecord toRecord(UUID worldUuid, KineticNode n) {
        return new MachineRecord(worldUuid, n.pos(), n.type(), n.axis(), n.ownerUuid(), n.companyId(), n.configuredRpm(), n.isRedstonePowered());
    }

    private void markDirty(UUID worldId, BlockPos pos) {
        dirtyMachines.computeIfAbsent(worldId, ignored -> new HashSet<>()).add(pos);
    }

    private boolean updateSingleEnvironmentSensor(World world, KineticNode node) {
        boolean changed = false;
        if (node.type() == KineticBlockType.WATER_WHEEL || node.type() == KineticBlockType.LARGE_WATER_WHEEL) {
            int flowDir = computeWaterWheelDirection(world, node.pos(), node.axis());
            boolean active = (flowDir != 0);
            Rational targetRpm = (flowDir < 0)
                    ? node.type().defaultBaseRpm().negate()
                    : node.type().defaultBaseRpm();
            if (active != node.isGeneratorActive()) {
                node.setGeneratorActive(active);
                changed = true;
            }
            if (active && !targetRpm.equals(node.configuredRpm())) {
                node.setConfiguredRpm(targetRpm);
                changed = true;
            }
        } else if (node.type() == KineticBlockType.WINDMILL_BEARING) {
            Map<BlockPos, KineticNode> nodes = worldNodes.getOrDefault(world.getUID(), Collections.emptyMap());
            int sailCount = 0;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        KineticNode n = nodes.get(node.pos().offset(dx, dy, dz));
                        if (n != null && n.type() == KineticBlockType.WHITE_SAIL) sailCount++;
                    }
                }
            }
            boolean active = sailCount > 0;
            Rational targetRpm = sailCount >= 8 ? Rational.of(16) : Rational.of(8);
            if (active != node.isGeneratorActive()) {
                node.setGeneratorActive(active);
                changed = true;
            }
            if (active && !targetRpm.equals(node.configuredRpm())) {
                node.setConfiguredRpm(targetRpm);
                changed = true;
            }
        } else if (node.type() == KineticBlockType.STEAM_ENGINE) {
            Map<BlockPos, KineticNode> nodes = worldNodes.getOrDefault(world.getUID(), Collections.emptyMap());
            boolean hasTank = false;
            boolean hasBurner = false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        KineticNode n = nodes.get(node.pos().offset(dx, dy, dz));
                        if (n != null && n.type() == KineticBlockType.FLUID_TANK) {
                            hasTank = true;
                            KineticNode underTank = nodes.get(n.pos().offset(0, -1, 0));
                            if (underTank != null && underTank.type() == KineticBlockType.BLAZE_BURNER) {
                                hasBurner = true;
                            }
                        }
                    }
                }
            }
            boolean active = hasTank;
            Rational targetRpm = hasBurner ? Rational.of(64) : Rational.of(32);
            if (active != node.isGeneratorActive()) {
                node.setGeneratorActive(active);
                changed = true;
            }
            if (active && !targetRpm.equals(node.configuredRpm())) {
                node.setConfiguredRpm(targetRpm);
                changed = true;
            }
        } else if (node.type() == KineticBlockType.CLUTCH
                || node.type() == KineticBlockType.GEARSHIFT
                || node.type() == KineticBlockType.ADJUSTABLE_CHAIN_GEARSHIFT) {
            Block block = world.getBlockAt(node.pos().x(), node.pos().y(), node.pos().z());
            boolean powered = isRedstonePowered(block);
            if (powered != node.isRedstonePowered()) {
                node.setRedstonePowered(powered);
                changed = true;
            }
        }
        return changed;
    }

    private int computeWaterWheelDirection(World world, BlockPos pos, Axis3D axis) {
        List<WaterFlowTorque.FlowSample> samples = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    if (axis.component(dx, dy, dz) != 0) continue;

                    Block waterBlock = world.getBlockAt(pos.x() + dx, pos.y() + dy, pos.z() + dz);
                    if (!isWaterPresent(waterBlock)) continue;

                    double[] flow = estimateWaterFlowVector(waterBlock, pos);
                    samples.add(new WaterFlowTorque.FlowSample(dx, dy, dz, flow[0], flow[1], flow[2]));
                }
            }
        }
        int hNegX = effectiveWaterHeight(world.getBlockAt(pos.x() - 1, pos.y(), pos.z()));
        int hPosX = effectiveWaterHeight(world.getBlockAt(pos.x() + 1, pos.y(), pos.z()));
        int hNegZ = effectiveWaterHeight(world.getBlockAt(pos.x(), pos.y(), pos.z() - 1));
        int hPosZ = effectiveWaterHeight(world.getBlockAt(pos.x(), pos.y(), pos.z() + 1));
        return WaterFlowTorque.computeWheelDirection(axis, samples, hNegX, hPosX, hNegZ, hPosZ);
    }

    private static double[] estimateWaterFlowVector(Block waterBlock, BlockPos wheelPos) {
        double fx = 0.0;
        double fy = 0.0;
        double fz = 0.0;

        int myHeight = effectiveWaterHeight(waterBlock);
        boolean falling = isFallingWater(waterBlock);
        if (falling) {
            fy -= 1.0;
        } else if (isWaterPresent(waterBlock.getRelative(BlockFace.UP)) && waterBlock.getRelative(BlockFace.DOWN).isPassable()) {
            fy -= 1.0;
        }

        int[][] horiz = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : horiz) {
            Block neighbor = waterBlock.getRelative(dir[0], 0, dir[1]);
            boolean isWheelBlock = neighbor.getX() == wheelPos.x()
                    && neighbor.getY() == wheelPos.y()
                    && neighbor.getZ() == wheelPos.z();
            if (isWaterPresent(neighbor)) {
                int nHeight = effectiveWaterHeight(neighbor);
                int diff = myHeight - nHeight;
                if (diff != 0) {
                    fx += dir[0] * Math.signum(diff);
                    fz += dir[1] * Math.signum(diff);
                }
            } else if ((neighbor.isPassable() || isWheelBlock) && myHeight > 0) {
                // Water at an open drop or pushing against the water wheel flows outward into it
                fx += dir[0] * 0.5;
                fz += dir[1] * 0.5;
            }
        }

        return new double[]{fx, fy, fz};
    }

    private static boolean isWaterPresent(Block block) {
        if (block.getType() == Material.WATER) return true;
        BlockData data = block.getBlockData();
        return (data instanceof Waterlogged wl) && wl.isWaterlogged();
    }

    private static boolean isFallingWater(Block block) {
        if (block.getType() != Material.WATER) return false;
        BlockData data = block.getBlockData();
        return (data instanceof Levelled lvl) && lvl.getLevel() >= 8;
    }

    private static int effectiveWaterHeight(Block block) {
        if (block.getType() == Material.WATER && block.getBlockData() instanceof Levelled lvl) {
            int level = lvl.getLevel();
            if (level == 0 || level >= 8) return 8;
            return Math.max(1, 8 - level);
        }
        BlockData data = block.getBlockData();
        if (data instanceof Waterlogged wl && wl.isWaterlogged()) {
            return 8;
        }
        return 0;
    }

    private static void placePhysicalBlockPreservingWater(Block block) {
        boolean wasWaterSource = (block.getType() == Material.WATER
                && block.getBlockData() instanceof Levelled lvl
                && lvl.getLevel() == 0)
                || (block.getBlockData() instanceof Waterlogged existingWl && existingWl.isWaterlogged());

        block.setType(Material.BARRIER, true);
        if (wasWaterSource && block.getBlockData() instanceof Waterlogged wl) {
            wl.setWaterlogged(true);
            block.setBlockData(wl, true);
        }
    }

    private static void restorePhysicalBlockPreservingWater(Block block) {
        if (block.getType() != Material.BARRIER) return;
        boolean wasWaterlogged = (block.getBlockData() instanceof Waterlogged wl && wl.isWaterlogged());
        if (wasWaterlogged) {
            block.setType(Material.WATER, true);
        } else {
            block.setType(Material.AIR, true);
        }
    }

    private static boolean isRedstonePowered(Block block) {
        if (block.isBlockIndirectlyPowered() || block.isBlockPowered()) return true;
        for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN}) {
            Block rel = block.getRelative(face);
            if (rel.getBlockPower(face.getOppositeFace()) > 0 || rel.getType() == Material.REDSTONE_BLOCK) {
                return true;
            }
        }
        return false;
    }

    private void solveAllLoaded(World world) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null) return;
        solver.solveAll(nodes, pos -> world.isChunkLoaded(pos.chunkX(), pos.chunkZ()));
        Map<BlockPos, ItemStack> depots = depotItems.getOrDefault(world.getUID(), Collections.emptyMap());
        for (KineticNode node : nodes.values()) {
            renderer.spawnOrUpdateVisual(world, node, depots.get(node.pos()));
        }
    }

    private void solveIncremental(World world, Collection<BlockPos> seeds) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null) return;
        solver.solveSubgraph(seeds, nodes, pos -> world.isChunkLoaded(pos.chunkX(), pos.chunkZ()));
        Map<BlockPos, ItemStack> depots = depotItems.getOrDefault(world.getUID(), Collections.emptyMap());
        for (BlockPos seed : seeds) {
            KineticNode node = nodes.get(seed);
            if (node != null) {
                renderer.spawnOrUpdateVisual(world, node, depots.get(node.pos()));
            }
        }
    }

    /**
     * Synthetic benchmark helper (/cogworks bench spawn <n> | clear) for Spark MSPT profiling.
     */
    public int spawnBenchmarkGrid(Location origin, int count, UUID ownerUuid) {
        World world = origin.getWorld();
        clearBenchmarkGrid(world);
        int capped = Math.max(1, Math.min(400, count));
        List<BlockPos> spawned = new ArrayList<>(capped);

        int baseX = origin.getBlockX();
        int baseY = origin.getBlockY();
        int baseZ = origin.getBlockZ();

        // Row of Creative Motors driving long Shaft/Cogwheel lines
        int cols = (int) Math.ceil(Math.sqrt(capped));
        int placed = 0;
        for (int row = 0; row < cols && placed < capped; row++) {
            for (int col = 0; col < cols && placed < capped; col++) {
                BlockPos pos = new BlockPos(baseX + col, baseY, baseZ + row * 2);
                KineticBlockType type = (col == 0) ? KineticBlockType.CREATIVE_MOTOR
                        : ((col % 2 == 0) ? KineticBlockType.COGWHEEL : KineticBlockType.SHAFT);
                placeNode(world, pos, type, Axis3D.X, ownerUuid);
                spawned.add(pos);
                placed++;
            }
        }
        benchmarkSpawns.put(world.getUID(), spawned);
        return spawned.size();
    }

    public int clearBenchmarkGrid(World world) {
        List<BlockPos> spawned = benchmarkSpawns.remove(world.getUID());
        if (spawned == null || spawned.isEmpty()) return 0;
        for (BlockPos pos : spawned) {
            removeNode(world, pos, null);
        }
        return spawned.size();
    }

    public void shutdown() {
        flushAllSync();
        for (World world : Bukkit.getWorlds()) {
            renderer.clearAll(world);
        }
    }

    public String debugSummary(World world) {
        Map<BlockPos, KineticNode> nodes = getNodes(world);
        long active = nodes.values().stream().filter(n -> !n.speedRpm().isZero()).count();
        long overstressed = nodes.values().stream().filter(KineticNode::isOverstressed).count();
        long conflicts = nodes.values().stream().filter(KineticNode::hasSpeedConflict).count();
        long boundaries = nodes.values().stream().filter(KineticNode::hasUnloadedBoundary).count();
        return "World '" + world.getName() + "': " + nodes.size() + " mesin loaded ("
                + active + " berputar, " + overstressed + " overstressed, "
                + conflicts + " conflict, " + boundaries + " chunk-boundary)";
    }
}
