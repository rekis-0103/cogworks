package com.cogworks.kinetic;

import com.cogworks.core.CogworksItems;
import com.cogworks.render.DisplayEntityRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.RayTraceResult;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Manages placed kinetic blocks per world, persistence, generator sensors (Water Wheel / Hand Crank),
 * redstone coupling (Clutch / Gearshift), Millstone grinding, and Engineer's Goggles HUD.
 */
public final class KineticWorldManager {

    private static final float[] CREATIVE_MOTOR_SPEEDS = {16f, 32f, 64f, 128f, 256f, -32f, -64f, -128f};

    private final Plugin plugin;
    private final CogworksItems items;
    private final DisplayEntityRenderer renderer;
    private final KineticNetworkSolver solver = new KineticNetworkSolver();

    private final Map<UUID, Map<BlockPos, KineticNode>> worldNodes = new HashMap<>();
    private final Map<UUID, Map<BlockPos, Long>> handCrankExpiryTicks = new HashMap<>();
    private long serverTick = 0L;
    private boolean dirty = false;

    public KineticWorldManager(Plugin plugin, CogworksItems items, DisplayEntityRenderer renderer) {
        this.plugin = plugin;
        this.items = items;
        this.renderer = renderer;
    }

    public void loadAllWorlds() {
        for (World world : Bukkit.getWorlds()) {
            loadWorld(world);
        }
    }

    public void loadWorld(World world) {
        renderer.purgeOrphanDisplays(world);
        Map<BlockPos, KineticNode> nodes = new HashMap<>();
        worldNodes.put(world.getUID(), nodes);

        File file = worldDataFile(world);
        if (file.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            ConfigurationSection section = yaml.getConfigurationSection("nodes");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    ConfigurationSection nodeSec = section.getConfigurationSection(key);
                    if (nodeSec == null) continue;
                    try {
                        BlockPos pos = BlockPos.fromKey(key);
                        KineticBlockType type = KineticBlockType.fromId(nodeSec.getString("type"));
                        Axis3D axis = Axis3D.valueOf(nodeSec.getString("axis", "Y"));
                        if (type == null) continue;

                        KineticNode node = new KineticNode(pos, type, axis);
                        node.setConfiguredRpm((float) nodeSec.getDouble("rpm", type.defaultBaseRpm()));
                        node.setRedstonePowered(nodeSec.getBoolean("powered", false));
                        nodes.put(pos, node);

                        // Ensure physical barrier exists
                        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
                        if (block.getType() != Material.BARRIER) {
                            block.setType(Material.BARRIER, false);
                        }
                        renderer.spawnOrUpdateVisual(world, node);
                    } catch (Exception ex) {
                        plugin.getLogger().warning("Skipping malformed kinetic node '" + key + "': " + ex.getMessage());
                    }
                }
            }
        }

        updateEnvironmentSensors(world);
        solver.solveAll(nodes);
        plugin.getLogger().info("Loaded " + nodes.size() + " kinetic blocks in world '" + world.getName() + "'.");
    }

    public void saveAllWorlds() {
        for (World world : Bukkit.getWorlds()) {
            saveWorld(world);
        }
        dirty = false;
    }

    public void saveIfDirty() {
        if (dirty) {
            saveAllWorlds();
        }
    }

    public void saveWorld(World world) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null) return;

        File file = worldDataFile(world);
        file.getParentFile().mkdirs();
        YamlConfiguration yaml = new YamlConfiguration();

        for (KineticNode node : nodes.values()) {
            String path = "nodes." + node.pos().toKey();
            yaml.set(path + ".type", node.type().id());
            yaml.set(path + ".axis", node.axis().name());
            yaml.set(path + ".rpm", node.configuredRpm());
            yaml.set(path + ".powered", node.isRedstonePowered());
        }

        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save kinetic data for world '" + world.getName() + "': " + e.getMessage());
        }
    }

    public void shutdown() {
        saveAllWorlds();
        for (World world : Bukkit.getWorlds()) {
            renderer.clearAll(world);
        }
    }

    public Map<BlockPos, KineticNode> getNodes(World world) {
        return worldNodes.getOrDefault(world.getUID(), Collections.emptyMap());
    }

    public KineticNode getNode(World world, BlockPos pos) {
        return getNodes(world).get(pos);
    }

    public KineticNode getNode(Block block) {
        return getNode(block.getWorld(), new BlockPos(block.getX(), block.getY(), block.getZ()));
    }

    public KineticNode placeNode(World world, BlockPos pos, KineticBlockType type, Axis3D axis) {
        Map<BlockPos, KineticNode> nodes = worldNodes.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        if (type == KineticBlockType.GEARBOX || type == KineticBlockType.MILLSTONE) {
            axis = Axis3D.Y;
        } else if (type == KineticBlockType.VERTICAL_GEARBOX && axis == Axis3D.Y) {
            axis = Axis3D.X;
        }

        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        block.setType(Material.BARRIER, false);

        KineticNode node = new KineticNode(pos, type, axis);
        node.setRedstonePowered(isRedstonePowered(block));
        nodes.put(pos, node);

        updateSingleEnvironmentSensor(world, node);
        solveAndSync(world);
        dirty = true;
        return node;
    }

    public KineticNode removeNode(World world, BlockPos pos) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null) return null;
        KineticNode removed = nodes.remove(pos);
        if (removed == null) return null;

        Map<BlockPos, Long> cranks = handCrankExpiryTicks.get(world.getUID());
        if (cranks != null) {
            cranks.remove(pos);
        }

        renderer.removeVisual(world, pos);
        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        if (block.getType() == Material.BARRIER) {
            block.setType(Material.AIR, false);
        }

        solveAndSync(world);
        dirty = true;
        return removed;
    }

    public void rotateWithWrench(Player player, World world, KineticNode node) {
        if (node.type() == KineticBlockType.CREATIVE_MOTOR) {
            float current = node.configuredRpm();
            float next = CREATIVE_MOTOR_SPEEDS[0];
            for (int i = 0; i < CREATIVE_MOTOR_SPEEDS.length; i++) {
                if (Math.abs(CREATIVE_MOTOR_SPEEDS[i] - current) < 0.1f) {
                    next = CREATIVE_MOTOR_SPEEDS[(i + 1) % CREATIVE_MOTOR_SPEEDS.length];
                    break;
                }
            }
            node.setConfiguredRpm(next);
            solveAndSync(world);
            dirty = true;
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, 1.4f);
            player.sendActionBar(Component.text("Creative Motor RPM: " + (int) next + " RPM", NamedTextColor.LIGHT_PURPLE));
            return;
        }

        if (node.type() == KineticBlockType.MILLSTONE || node.type() == KineticBlockType.GEARBOX) {
            player.sendActionBar(Component.text(node.type().displayName() + " memiliki sumbu tetap (Y).", NamedTextColor.GRAY));
            return;
        }

        Axis3D nextAxis = switch (node.axis()) {
            case Y -> Axis3D.X;
            case X -> Axis3D.Z;
            case Z -> (node.type() == KineticBlockType.VERTICAL_GEARBOX) ? Axis3D.X : Axis3D.Y;
        };
        node.setAxis(nextAxis);
        updateSingleEnvironmentSensor(world, node);
        solveAndSync(world);
        dirty = true;
        player.playSound(player.getLocation(), Sound.BLOCK_COPPER_PLACE, 0.7f, 1.3f);
        player.sendActionBar(Component.text("Sumbu " + node.type().displayName() + " diubah ke: " + nextAxis.name(), NamedTextColor.GOLD));
    }

    public void crankHandCrank(Player player, World world, KineticNode node, boolean reverse) {
        if (node.type() != KineticBlockType.HAND_CRANK) return;
        float rpm = reverse ? -node.type().defaultBaseRpm() : node.type().defaultBaseRpm();
        node.setConfiguredRpm(rpm);
        node.setGeneratorActive(true);
        handCrankExpiryTicks
                .computeIfAbsent(world.getUID(), ignored -> new HashMap<>())
                .put(node.pos(), serverTick + 25L);

        solveAndSync(world);
        world.playSound(
                new Location(world, node.pos().x() + 0.5, node.pos().y() + 0.5, node.pos().z() + 0.5),
                Sound.BLOCK_WOODEN_BUTTON_CLICK_ON, 0.7f, reverse ? 0.85f : 1.15f
        );
    }

    /**
     * Processes one Millstone grinding interaction when a player right-clicks a spinning Millstone with a valid item.
     */
    public boolean tryGrindInMillstone(Player player, World world, KineticNode node, ItemStack handItem) {
        if (node.type() != KineticBlockType.MILLSTONE || handItem == null || handItem.getType().isAir()) {
            return false;
        }
        if (node.isOverstressed()) {
            player.sendActionBar(Component.text("⚠ Millstone OVERSTRESSED! Tambahkan Water Wheel / kurangi RPM.", NamedTextColor.RED));
            return true;
        }
        if (Math.abs(node.speedRpm()) < 0.5f) {
            player.sendActionBar(Component.text("⚙ Millstone tidak berputar! Sambungkan ke tenaga kinetik.", NamedTextColor.YELLOW));
            return true;
        }

        ItemStack output = millstoneOutput(handItem.getType());
        if (output == null) {
            return false;
        }

        handItem.setAmount(handItem.getAmount() - 1);
        Location dropLoc = new Location(world, node.pos().x() + 0.5, node.pos().y() + 1.1, node.pos().z() + 0.5);
        world.dropItem(dropLoc, output);
        world.spawnParticle(Particle.CLOUD, dropLoc, 6, 0.2, 0.1, 0.2, 0.02);
        world.playSound(dropLoc, Sound.BLOCK_GRINDSTONE_USE, 0.8f, 1.0f + Math.min(0.6f, Math.abs(node.speedRpm()) / 128f));
        player.sendActionBar(Component.text(
                "⚙ Millstone menggiling (" + (int) Math.abs(node.speedRpm()) + " RPM) -> " + output.getAmount() + "x " + output.getType().name(),
                NamedTextColor.GREEN
        ));
        return true;
    }

    private static ItemStack millstoneOutput(Material input) {
        return switch (input) {
            case COBBLESTONE -> new ItemStack(Material.GRAVEL, 1);
            case GRAVEL -> new ItemStack(Material.SAND, 1);
            case WHEAT -> new ItemStack(Material.BREAD, 1);
            case BONE -> new ItemStack(Material.BONE_MEAL, 4);
            case BLAZE_ROD -> new ItemStack(Material.BLAZE_POWDER, 3);
            case SUGAR_CANE -> new ItemStack(Material.SUGAR, 2);
            case WHITE_WOOL, LIGHT_GRAY_WOOL, GRAY_WOOL, BLACK_WOOL -> new ItemStack(Material.STRING, 2);
            default -> null;
        };
    }

    public void syncRedstoneAround(Block centerBlock) {
        World world = centerBlock.getWorld();
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null || nodes.isEmpty()) return;

        boolean changed = false;
        BlockPos base = new BlockPos(centerBlock.getX(), centerBlock.getY(), centerBlock.getZ());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    KineticNode node = nodes.get(base.offset(dx, dy, dz));
                    if (node != null && (node.type() == KineticBlockType.CLUTCH || node.type() == KineticBlockType.GEARSHIFT)) {
                        Block b = world.getBlockAt(node.pos().x(), node.pos().y(), node.pos().z());
                        boolean powered = isRedstonePowered(b);
                        if (powered != node.isRedstonePowered()) {
                            node.setRedstonePowered(powered);
                            changed = true;
                        }
                    }
                }
            }
        }
        if (changed) {
            solveAndSync(world);
            dirty = true;
        }
    }

    public void tickAnimations(int intervalTicks) {
        serverTick += intervalTicks;
        for (World world : Bukkit.getWorlds()) {
            // Expire finished Hand Cranks
            Map<BlockPos, Long> cranks = handCrankExpiryTicks.get(world.getUID());
            if (cranks != null && !cranks.isEmpty()) {
                boolean crankChanged = false;
                Iterator<Map.Entry<BlockPos, Long>> it = cranks.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<BlockPos, Long> entry = it.next();
                    if (serverTick >= entry.getValue()) {
                        KineticNode node = getNode(world, entry.getKey());
                        if (node != null && node.isGeneratorActive()) {
                            node.setGeneratorActive(false);
                            crankChanged = true;
                        }
                        it.remove();
                    }
                }
                if (crankChanged) {
                    solveAndSync(world);
                }
            }

            Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
            if (nodes != null && !nodes.isEmpty()) {
                renderer.tickAnimations(world, nodes, intervalTicks);
            }
        }
    }

    public void tickEnvironmentSensors() {
        for (World world : Bukkit.getWorlds()) {
            if (updateEnvironmentSensors(world)) {
                solveAndSync(world);
            }
        }
    }

    private boolean updateEnvironmentSensors(World world) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null || nodes.isEmpty()) return false;

        boolean changed = false;
        for (KineticNode node : nodes.values()) {
            if (!world.isChunkLoaded(node.pos().x() >> 4, node.pos().z() >> 4)) continue;
            if (updateSingleEnvironmentSensor(world, node)) {
                changed = true;
            }
        }
        return changed;
    }

    private boolean updateSingleEnvironmentSensor(World world, KineticNode node) {
        boolean changed = false;
        if (node.type() == KineticBlockType.WATER_WHEEL || node.type() == KineticBlockType.LARGE_WATER_WHEEL) {
            boolean hasWater = hasAdjacentWaterPerpendicularToAxis(world, node.pos(), node.axis());
            if (hasWater != node.isGeneratorActive()) {
                node.setGeneratorActive(hasWater);
                changed = true;
            }
        } else if (node.type() == KineticBlockType.CLUTCH || node.type() == KineticBlockType.GEARSHIFT) {
            Block block = world.getBlockAt(node.pos().x(), node.pos().y(), node.pos().z());
            boolean powered = isRedstonePowered(block);
            if (powered != node.isRedstonePowered()) {
                node.setRedstonePowered(powered);
                changed = true;
            }
        }
        return changed;
    }

    private boolean hasAdjacentWaterPerpendicularToAxis(World world, BlockPos pos, Axis3D axis) {
        int radius = 1;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    // Only check the plane perpendicular to the wheel's rotation axis
                    if (axis.component(dx, dy, dz) != 0) continue;
                    Material mat = world.getBlockAt(pos.x() + dx, pos.y() + dy, pos.z() + dz).getType();
                    if (mat == Material.WATER) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isRedstonePowered(Block block) {
        if (block.isBlockIndirectlyPowered() || block.isBlockPowered()) {
            return true;
        }
        // Barrier blocks sometimes don't conduct indirect power; check directly adjacent powered blocks/repeaters/levers
        for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN}) {
            Block rel = block.getRelative(face);
            if (rel.getBlockPower(face.getOppositeFace()) > 0 || rel.getType() == Material.REDSTONE_BLOCK) {
                return true;
            }
        }
        return false;
    }

    public void solveAndSync(World world) {
        Map<BlockPos, KineticNode> nodes = worldNodes.get(world.getUID());
        if (nodes == null) return;
        solver.solveAll(nodes);
        for (KineticNode node : nodes.values()) {
            if (world.isChunkLoaded(node.pos().x() >> 4, node.pos().z() >> 4)) {
                renderer.spawnOrUpdateVisual(world, node);
            }
        }
    }

    /**
     * Displays real-time Engineer's Goggles HUD in ActionBar when looking at a kinetic block.
     */
    public void tickGogglesHud() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean wearingGoggles = items.isGoggles(player.getInventory().getHelmet());
            boolean holdingWrench = items.isWrench(player.getInventory().getItemInMainHand());
            if (!wearingGoggles && !holdingWrench) {
                continue;
            }

            RayTraceResult ray = player.rayTraceBlocks(6.0, FluidCollisionMode.NEVER);
            if (ray == null || ray.getHitBlock() == null) {
                continue;
            }

            KineticNode node = getNode(ray.getHitBlock());
            if (node == null) {
                continue;
            }

            player.sendActionBar(formatGogglesHud(node));
        }
    }

    private Component formatGogglesHud(KineticNode node) {
        String name = node.type().displayName();
        if (node.hasSpeedConflict()) {
            return Component.text("✖ " + name + " | SPEED CONFLICT! (Periksa arah/rasio gir)", NamedTextColor.DARK_RED);
        }
        if (node.isOverstressed()) {
            return Component.text(
                    "⚠ " + name + " | OVERSTRESSED! (" + (int) node.networkStressUsed() + " / " + (int) node.networkStressCapacity() + " SU)",
                    NamedTextColor.RED
            );
        }
        int rpm = Math.round(node.speedRpm());
        String dir = rpm == 0 ? "Idle" : (rpm > 0 ? "CW" : "CCW");
        String text = String.format(
                "⚙ %s [%s] | %d RPM (%s) | Stress: %d / %d SU",
                name,
                node.axis().name(),
                Math.abs(rpm),
                dir,
                Math.round(node.networkStressUsed()),
                Math.round(node.networkStressCapacity())
        );
        NamedTextColor color = rpm == 0 ? NamedTextColor.GRAY : NamedTextColor.GOLD;
        return Component.text(text, color);
    }

    public String debugSummary(World world) {
        Map<BlockPos, KineticNode> nodes = getNodes(world);
        long active = nodes.values().stream().filter(n -> Math.abs(n.speedRpm()) > 0.01f).count();
        long overstressed = nodes.values().stream().filter(KineticNode::isOverstressed).count();
        long conflicts = nodes.values().stream().filter(KineticNode::hasSpeedConflict).count();
        return "World '" + world.getName() + "': " + nodes.size() + " blok kinetik ("
                + active + " berputar, " + overstressed + " overstressed, " + conflicts + " conflict)";
    }

    private File worldDataFile(World world) {
        return new File(new File(plugin.getDataFolder(), "data"), world.getUID() + ".yml");
    }
}
