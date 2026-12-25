package com.cogworks.render;

import com.cogworks.core.CogworksItems;
import com.cogworks.kinetic.Axis3D;
import com.cogworks.kinetic.BlockPos;
import com.cogworks.kinetic.KineticBlockType;
import com.cogworks.kinetic.KineticNode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Renders kinetic blocks using Vanilla ItemDisplay entities with client-side quaternion interpolation.
 * - Static blocks (RPM == 0) send zero transform packets.
 * - Rotating parts smoothly interpolate around their local shaft axis.
 * - Multi-part blocks (Gearbox, Clutch, Gearshift, Creative Motor, Millstone) split into a static
 *   housing display and a rotating core display.
 */
public final class DisplayEntityRenderer {

    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final float HALF_PI = (float) (Math.PI / 2.0);

    private final NamespacedKey displayTagKey;
    private final float viewRange;
    private final Map<UUID, Map<BlockPos, RenderHandle>> handles = new HashMap<>();
    private long tickCounter = 0L;

    private static final class RenderHandle {
        ItemDisplay rotorDisplay;
        ItemDisplay housingDisplay;
        float angleRad = 0f;
        Axis3D lastAxis;
        boolean lastPowered;
    }

    public DisplayEntityRenderer(Plugin plugin) {
        this.displayTagKey = new NamespacedKey(plugin, "display_pos");
        this.viewRange = (float) plugin.getConfig().getDouble("kinetics.display-view-range", 1.0);
    }

    /**
     * Removes any leftover Cogworks ItemDisplay entities in the given world (e.g. after server restart).
     */
    public void purgeOrphanDisplays(World world) {
        for (Entity entity : world.getEntitiesByClass(ItemDisplay.class)) {
            if (entity.getPersistentDataContainer().has(displayTagKey, PersistentDataType.STRING)) {
                entity.remove();
            }
        }
    }

    public void spawnOrUpdateVisual(World world, KineticNode node) {
        Map<BlockPos, RenderHandle> worldMap = handles.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        RenderHandle handle = worldMap.get(node.pos());

        if (handle == null || !isAlive(handle.rotorDisplay)
                || handle.lastAxis != node.axis()
                || handle.lastPowered != node.isRedstonePowered()) {
            removeVisual(world, node.pos());
            handle = createHandle(world, node);
            worldMap.put(node.pos(), handle);
        }
    }

    public void removeVisual(World world, BlockPos pos) {
        Map<BlockPos, RenderHandle> worldMap = handles.get(world.getUID());
        if (worldMap == null) {
            return;
        }
        RenderHandle handle = worldMap.remove(pos);
        if (handle != null) {
            if (handle.rotorDisplay != null && handle.rotorDisplay.isValid()) {
                handle.rotorDisplay.remove();
            }
            if (handle.housingDisplay != null && handle.housingDisplay.isValid()) {
                handle.housingDisplay.remove();
            }
        }
    }

    public void clearAll(World world) {
        Map<BlockPos, RenderHandle> worldMap = handles.remove(world.getUID());
        if (worldMap != null) {
            for (RenderHandle handle : worldMap.values()) {
                if (handle.rotorDisplay != null && handle.rotorDisplay.isValid()) {
                    handle.rotorDisplay.remove();
                }
                if (handle.housingDisplay != null && handle.housingDisplay.isValid()) {
                    handle.housingDisplay.remove();
                }
            }
        }
        purgeOrphanDisplays(world);
    }

    /**
     * Advances rotation interpolation for all spinning nodes in a world.
     */
    public void tickAnimations(World world, Map<BlockPos, KineticNode> nodes, int intervalTicks) {
        tickCounter += intervalTicks;
        Map<BlockPos, RenderHandle> worldMap = handles.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        float dtSeconds = intervalTicks / 20.0f;

        for (KineticNode node : nodes.values()) {
            BlockPos pos = node.pos();
            if (!world.isChunkLoaded(pos.x() >> 4, pos.z() >> 4)) {
                continue;
            }

            RenderHandle handle = worldMap.get(pos);
            if (handle == null || !isAlive(handle.rotorDisplay)) {
                handle = createHandle(world, node);
                worldMap.put(pos, handle);
            }

            // Refresh housing if redstone state or axis changed
            if (handle.lastAxis != node.axis() || handle.lastPowered != node.isRedstonePowered()) {
                spawnOrUpdateVisual(world, node);
                handle = worldMap.get(pos);
            }

            // Overstress / Speed conflict visual feedback (dark smoke)
            if ((node.isOverstressed() || node.hasSpeedConflict()) && (tickCounter % 10 == 0)) {
                Location smokeLoc = new Location(world, pos.x() + 0.5, pos.y() + 0.85, pos.z() + 0.5);
                world.spawnParticle(Particle.SMOKE, smokeLoc, 2, 0.15, 0.1, 0.15, 0.01);
            }

            float rpm = node.speedRpm();
            if (Math.abs(rpm) < 0.01f) {
                continue;
            }

            // Advance angle: rad/s = (RPM / 60) * 2*PI
            float deltaRad = (rpm / 60.0f) * TWO_PI * dtSeconds;
            // Clamp per-step delta strictly below PI so quaternion slerp never takes the backwards path
            if (deltaRad > 2.8f) deltaRad = 2.8f;
            if (deltaRad < -2.8f) deltaRad = -2.8f;

            handle.angleRad = normalizeAngle(handle.angleRad + deltaRad);

            Quaternionf targetRotation = buildRotation(node.axis(), handle.angleRad);
            Vector3f scale = rotorScaleFor(node.type());

            handle.rotorDisplay.setInterpolationDelay(0);
            handle.rotorDisplay.setInterpolationDuration(intervalTicks);
            handle.rotorDisplay.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    targetRotation,
                    scale,
                    new Quaternionf()
            ));
        }
    }

    private RenderHandle createHandle(World world, KineticNode node) {
        RenderHandle handle = new RenderHandle();
        handle.lastAxis = node.axis();
        handle.lastPowered = node.isRedstonePowered();

        Location center = new Location(world, node.pos().x() + 0.5, node.pos().y() + 0.5, node.pos().z() + 0.5);

        if (hasSeparateHousing(node.type())) {
            String housingModel = housingModelId(node);
            handle.housingDisplay = spawnDisplay(world, center, node.pos(), housingModel,
                    buildRotation(housingAxisFor(node), 0f), new Vector3f(1.001f, 1.001f, 1.001f));

            String rotorModel = rotorModelId(node.type());
            handle.rotorDisplay = spawnDisplay(world, center, node.pos(), rotorModel,
                    buildRotation(node.axis(), handle.angleRad), rotorScaleFor(node.type()));
        } else {
            handle.rotorDisplay = spawnDisplay(world, center, node.pos(), node.type().id(),
                    buildRotation(node.axis(), handle.angleRad), rotorScaleFor(node.type()));
        }

        return handle;
    }

    private ItemDisplay spawnDisplay(
            World world,
            Location center,
            BlockPos pos,
            String modelId,
            Quaternionf rotation,
            Vector3f scale
    ) {
        return world.spawn(center, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setGravity(false);
            display.setInvulnerable(true);
            display.setBillboard(Display.Billboard.FIXED);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setViewRange(viewRange);
            display.setDisplayWidth(2.0f);
            display.setDisplayHeight(2.0f);
            display.setItemStack(createVisualItem(modelId));
            display.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    rotation,
                    scale,
                    new Quaternionf()
            ));
            display.getPersistentDataContainer().set(displayTagKey, PersistentDataType.STRING, pos.toKey());
        });
    }

    private ItemStack createVisualItem(String modelId) {
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        meta.setItemModel(new NamespacedKey(CogworksItems.NAMESPACE, modelId));
        stack.setItemMeta(meta);
        return stack;
    }

    private static boolean hasSeparateHousing(KineticBlockType type) {
        return switch (type) {
            case GEARBOX, VERTICAL_GEARBOX, CLUTCH, GEARSHIFT, CREATIVE_MOTOR, MILLSTONE -> true;
            default -> false;
        };
    }

    private static String housingModelId(KineticNode node) {
        if (node.type() == KineticBlockType.CLUTCH && node.isRedstonePowered()) {
            return "clutch_powered";
        }
        if (node.type() == KineticBlockType.GEARSHIFT && node.isRedstonePowered()) {
            return "gearshift_powered";
        }
        return node.type().id();
    }

    private static String rotorModelId(KineticBlockType type) {
        return switch (type) {
            case MILLSTONE -> "millstone_rotor";
            case GEARBOX, VERTICAL_GEARBOX -> "cogwheel";
            default -> "shaft";
        };
    }

    private static Axis3D housingAxisFor(KineticNode node) {
        if (node.type() == KineticBlockType.MILLSTONE || node.type() == KineticBlockType.GEARBOX) {
            return Axis3D.Y;
        }
        return node.axis();
    }

    private static Vector3f rotorScaleFor(KineticBlockType type) {
        return switch (type) {
            case WATER_WHEEL -> new Vector3f(1.35f, 1.35f, 1.35f);
            case LARGE_WATER_WHEEL -> new Vector3f(2.15f, 2.15f, 2.15f);
            case LARGE_COGWHEEL -> new Vector3f(1.35f, 1.0f, 1.35f);
            case GEARBOX, VERTICAL_GEARBOX -> new Vector3f(0.75f, 0.75f, 0.75f);
            default -> new Vector3f(1.0f, 1.0f, 1.0f);
        };
    }

    private static Quaternionf buildRotation(Axis3D axis, float spinAngleRad) {
        Quaternionf base = switch (axis) {
            case Y -> new Quaternionf();
            case X -> new Quaternionf().rotateZ(-HALF_PI);
            case Z -> new Quaternionf().rotateX(HALF_PI);
        };
        if (spinAngleRad != 0f) {
            base.rotateY(spinAngleRad);
        }
        return base;
    }

    private static float normalizeAngle(float rad) {
        while (rad >= TWO_PI) rad -= TWO_PI;
        while (rad < 0f) rad += TWO_PI;
        return rad;
    }

    private static boolean isAlive(ItemDisplay display) {
        return display != null && display.isValid() && !display.isDead();
    }
}
