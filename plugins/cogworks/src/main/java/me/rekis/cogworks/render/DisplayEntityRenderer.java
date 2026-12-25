package me.rekis.cogworks.render;

import me.rekis.cogworks.core.CogworksItems;
import me.rekis.cogworks.kinetic.Axis3D;
import me.rekis.cogworks.kinetic.BlockPos;
import me.rekis.cogworks.kinetic.KineticBlockType;
import me.rekis.cogworks.kinetic.KineticNode;
import org.bukkit.Color;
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
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Visual Presentation Layer (strictly separated from collision and domain logic):
 * - All ItemDisplay entities are non-persistent (setPersistent(false)) and cleaned on chunk unload.
 * - Idle nodes (RPM == 0 and no state change) send zero transform packets.
 * - Supports rotating rotors, static housings, Mechanical Press slamming head, and Depot item preview.
 */
public final class DisplayEntityRenderer {

    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final float HALF_PI = (float) (Math.PI / 2.0);
    private static final Particle.DustOptions CONFLICT_DUST = new Particle.DustOptions(Color.fromRGB(235, 45, 45), 1.1f);

    private final NamespacedKey displayTagKey;
    private final float viewRange;
    private final Map<UUID, Map<BlockPos, RenderHandle>> handles = new HashMap<>();
    private long tickCounter = 0L;

    private static final class RenderHandle {
        ItemDisplay rotorDisplay;
        ItemDisplay housingDisplay;
        ItemDisplay auxiliaryDisplay; // Mechanical Press stamper head OR Depot held item preview
        float angleRad = 0f;
        Axis3D lastAxis;
        boolean lastPowered;
        boolean lastPressDown;
        String lastPreviewItemId;
    }

    public DisplayEntityRenderer(Plugin plugin) {
        this.displayTagKey = new NamespacedKey(plugin, "display_pos");
        this.viewRange = (float) plugin.getConfig().getDouble("kinetics.display-view-range", 1.0);
    }

    public void purgeOrphanDisplays(World world) {
        for (Entity entity : world.getEntitiesByClass(ItemDisplay.class)) {
            if (entity.getPersistentDataContainer().has(displayTagKey, PersistentDataType.STRING)) {
                entity.remove();
            }
        }
    }

    public void despawnChunkVisuals(World world, int chunkX, int chunkZ) {
        Map<BlockPos, RenderHandle> worldMap = handles.get(world.getUID());
        if (worldMap == null) return;
        Iterator<Map.Entry<BlockPos, RenderHandle>> it = worldMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, RenderHandle> entry = it.next();
            BlockPos pos = entry.getKey();
            if (pos.chunkX() == chunkX && pos.chunkZ() == chunkZ) {
                removeHandleEntities(entry.getValue());
                it.remove();
            }
        }
    }

    public void spawnOrUpdateVisual(World world, KineticNode node, ItemStack depotItem) {
        if (!world.isChunkLoaded(node.pos().chunkX(), node.pos().chunkZ())) {
            return;
        }
        Map<BlockPos, RenderHandle> worldMap = handles.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        RenderHandle handle = worldMap.get(node.pos());

        if (handle == null || !isPrimaryAlive(node.type(), handle)
                || handle.lastAxis != node.axis()
                || handle.lastPowered != node.isRedstonePowered()) {
            removeVisual(world, node.pos());
            handle = createHandle(world, node, depotItem);
            worldMap.put(node.pos(), handle);
            return;
        }

        // Update Depot / Basin preview item only if changed (dirty check)
        if (node.type() == KineticBlockType.DEPOT || node.type() == KineticBlockType.BASIN) {
            updateDepotPreview(world, node.pos(), handle, depotItem);
        }
    }

    public void removeVisual(World world, BlockPos pos) {
        Map<BlockPos, RenderHandle> worldMap = handles.get(world.getUID());
        if (worldMap == null) return;
        RenderHandle handle = worldMap.remove(pos);
        if (handle != null) {
            removeHandleEntities(handle);
        }
    }

    public void clearAll(World world) {
        Map<BlockPos, RenderHandle> worldMap = handles.remove(world.getUID());
        if (worldMap != null) {
            worldMap.values().forEach(DisplayEntityRenderer::removeHandleEntities);
        }
        purgeOrphanDisplays(world);
    }

    public void tickAnimations(
            World world,
            Map<BlockPos, KineticNode> nodes,
            Map<BlockPos, ItemStack> depotItems,
            int intervalTicks
    ) {
        tickCounter += intervalTicks;
        Map<BlockPos, RenderHandle> worldMap = handles.computeIfAbsent(world.getUID(), ignored -> new HashMap<>());
        float dtSeconds = intervalTicks / 20.0f;

        for (KineticNode node : nodes.values()) {
            BlockPos pos = node.pos();
            if (!world.isChunkLoaded(pos.chunkX(), pos.chunkZ())) {
                continue;
            }

            RenderHandle handle = worldMap.get(pos);
            if (handle == null || !isPrimaryAlive(node.type(), handle)) {
                handle = createHandle(world, node, depotItems.get(pos));
                worldMap.put(pos, handle);
            }

            if (handle.lastAxis != node.axis() || handle.lastPowered != node.isRedstonePowered()) {
                spawnOrUpdateVisual(world, node, depotItems.get(pos));
                handle = worldMap.get(pos);
            }

            // Update Mechanical Press vertical slam animation
            if (node.type() == KineticBlockType.MECHANICAL_PRESS && handle.auxiliaryDisplay != null && handle.auxiliaryDisplay.isValid()) {
                boolean down = node.isPressAnimatingDown();
                if (down != handle.lastPressDown) {
                    handle.lastPressDown = down;
                    float yOffset = down ? -1.15f : -0.15f;
                    handle.auxiliaryDisplay.setInterpolationDelay(0);
                    handle.auxiliaryDisplay.setInterpolationDuration(down ? 3 : 6);
                    handle.auxiliaryDisplay.setTransformation(new Transformation(
                            new Vector3f(0f, yOffset, 0f),
                            new Quaternionf(),
                            new Vector3f(0.85f, 0.85f, 0.85f),
                            new Quaternionf()
                    ));
                }
            }

            // Overstress & Safe Speed Conflict visual diagnostics
            if (node.isOverstressed() && (tickCounter % 12 == 0)) {
                Location smokeLoc = new Location(world, pos.x() + 0.5, pos.y() + 0.85, pos.z() + 0.5);
                world.spawnParticle(Particle.SMOKE, smokeLoc, 2, 0.15, 0.1, 0.15, 0.01);
            } else if (node.hasSpeedConflict() && node.isConflictOrigin() && (tickCounter % 8 == 0)) {
                Location dustLoc = new Location(world, pos.x() + 0.5, pos.y() + 0.95, pos.z() + 0.5);
                world.spawnParticle(Particle.DUST, dustLoc, 4, 0.2, 0.15, 0.2, 0.0, CONFLICT_DUST);
            }

            // Skip idle rotors -> zero packets sent!
            float rpm = node.speedRpm().toFloat();
            if (handle.rotorDisplay == null || !handle.rotorDisplay.isValid() || Math.abs(rpm) < 0.01f) {
                continue;
            }

            float deltaRad = (rpm / 60.0f) * TWO_PI * dtSeconds;
            // Clamp strictly below PI so client quaternion slerp never reverses direction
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

    private RenderHandle createHandle(World world, KineticNode node, ItemStack depotItem) {
        RenderHandle handle = new RenderHandle();
        handle.lastAxis = node.axis();
        handle.lastPowered = node.isRedstonePowered();

        Location center = new Location(world, node.pos().x() + 0.5, node.pos().y() + 0.5, node.pos().z() + 0.5);

        if (node.type() == KineticBlockType.DEPOT || node.type() == KineticBlockType.BASIN) {
            handle.housingDisplay = spawnDisplay(world, center, node.pos(), node.type().id(),
                    new Quaternionf(), new Vector3f(1.001f, 1.001f, 1.001f));
            updateDepotPreview(world, node.pos(), handle, depotItem);
            return handle;
        }

        if (!node.type().isKinetic()) {
            handle.housingDisplay = spawnDisplay(world, center, node.pos(), housingModelId(node),
                    buildRotation(housingAxisFor(node), 0f), new Vector3f(1.001f, 1.001f, 1.001f));
            return handle;
        }

        if (hasSeparateHousing(node.type())) {
            handle.housingDisplay = spawnDisplay(world, center, node.pos(), housingModelId(node),
                    buildRotation(housingAxisFor(node), 0f), new Vector3f(1.001f, 1.001f, 1.001f));
            handle.rotorDisplay = spawnDisplay(world, center, node.pos(), rotorModelId(node.type()),
                    buildRotation(node.axis(), handle.angleRad), rotorScaleFor(node.type()));

            if (node.type() == KineticBlockType.MECHANICAL_PRESS) {
                handle.auxiliaryDisplay = spawnDisplay(world, center, node.pos(), "mechanical_press_head",
                        new Quaternionf(), new Vector3f(0.85f, 0.85f, 0.85f));
                handle.auxiliaryDisplay.setTransformation(new Transformation(
                        new Vector3f(0f, -0.15f, 0f),
                        new Quaternionf(),
                        new Vector3f(0.85f, 0.85f, 0.85f),
                        new Quaternionf()
                ));
            }
        } else {
            handle.rotorDisplay = spawnDisplay(world, center, node.pos(), node.type().id(),
                    buildRotation(node.axis(), handle.angleRad), rotorScaleFor(node.type()));
        }

        return handle;
    }

    private void updateDepotPreview(World world, BlockPos pos, RenderHandle handle, ItemStack depotItem) {
        String key = (depotItem == null || depotItem.getType().isAir())
                ? null
                : depotItem.getType().name() + ":" + depotItem.getAmount() + ":" + depotItem.hashCode();
        if (key == null) {
            if (handle.auxiliaryDisplay != null && handle.auxiliaryDisplay.isValid()) {
                handle.auxiliaryDisplay.remove();
            }
            handle.auxiliaryDisplay = null;
            handle.lastPreviewItemId = null;
            return;
        }
        if (key.equals(handle.lastPreviewItemId) && handle.auxiliaryDisplay != null && handle.auxiliaryDisplay.isValid()) {
            return;
        }
        if (handle.auxiliaryDisplay != null && handle.auxiliaryDisplay.isValid()) {
            handle.auxiliaryDisplay.remove();
        }
        Location itemLoc = new Location(world, pos.x() + 0.5, pos.y() + 0.88, pos.z() + 0.5);
        ItemStack displayStack = depotItem.clone();
        displayStack.setAmount(1);
        handle.auxiliaryDisplay = world.spawn(itemLoc, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setGravity(false);
            display.setInvulnerable(true);
            display.setBillboard(Display.Billboard.FIXED);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GROUND);
            display.setViewRange(viewRange);
            display.setItemStack(displayStack);
            display.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new Quaternionf().rotateX(HALF_PI),
                    new Vector3f(0.65f, 0.65f, 0.65f),
                    new Quaternionf()
            ));
            display.getPersistentDataContainer().set(displayTagKey, PersistentDataType.STRING, pos.toKey());
        });
        handle.lastPreviewItemId = key;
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
            case GEARBOX, VERTICAL_GEARBOX, CLUTCH, GEARSHIFT,
                 ENCASED_CHAIN_DRIVE, ADJUSTABLE_CHAIN_GEARSHIFT,
                 ROTATION_SPEED_CONTROLLER, SPEEDOMETER, STRESSOMETER,
                 CREATIVE_MOTOR, WINDMILL_BEARING, STEAM_ENGINE,
                 MILLSTONE, MECHANICAL_PRESS, MECHANICAL_MIXER,
                 ENCASED_FAN, MECHANICAL_DRILL, MECHANICAL_SAW,
                 DEPLOYER, MECHANICAL_CRAFTER, MECHANICAL_ARM,
                 BELT, WEIGHTED_EJECTOR, MECHANICAL_PUMP, FLUID_VALVE,
                 HOSE_PULLEY, MECHANICAL_BEARING, MECHANICAL_PISTON,
                 ROPE_PULLEY, ELEVATOR_PULLEY, GANTRY_CARRIAGE -> true;
            default -> false;
        };
    }

    private static String housingModelId(KineticNode node) {
        if (node.type() == KineticBlockType.CLUTCH && node.isRedstonePowered()) return "clutch_powered";
        if (node.type() == KineticBlockType.GEARSHIFT && node.isRedstonePowered()) return "gearshift_powered";
        return node.type().id();
    }

    private static String rotorModelId(KineticBlockType type) {
        return switch (type) {
            case MILLSTONE -> "millstone_rotor";
            case GEARBOX, VERTICAL_GEARBOX, ROTATION_SPEED_CONTROLLER, MECHANICAL_MIXER -> "cogwheel";
            default -> "shaft";
        };
    }

    private static Axis3D housingAxisFor(KineticNode node) {
        return switch (node.type()) {
            case MILLSTONE, GEARBOX, MECHANICAL_PRESS, MECHANICAL_MIXER, BASIN, BLAZE_BURNER,
                 DEPOT, CHUTE, SMART_CHUTE, ITEM_VAULT, FLUID_TANK, SPOUT, ITEM_DRAIN,
                 TRAIN_TRACK, TRAIN_STATION, TRAIN_CONTROLS,
                 ANDESITE_CASING, COPPER_CASING, BRASS_CASING, RAILWAY_CASING,
                 INDUSTRIAL_IRON_BLOCK, WHITE_SAIL, LINEAR_CHASSIS, RADIAL_CHASSIS,
                 CART_ASSEMBLER, STOCK_LINK, PACKAGE_FROGPORT -> Axis3D.Y;
            default -> node.axis();
        };
    }

    private static Vector3f rotorScaleFor(KineticBlockType type) {
        return switch (type) {
            case WATER_WHEEL -> new Vector3f(1.35f, 1.35f, 1.35f);
            case LARGE_WATER_WHEEL -> new Vector3f(2.15f, 2.15f, 2.15f);
            case CRUSHING_WHEEL -> new Vector3f(1.65f, 1.0f, 1.65f);
            case LARGE_COGWHEEL -> new Vector3f(1.35f, 1.0f, 1.35f);
            case GEARBOX, VERTICAL_GEARBOX, ROTATION_SPEED_CONTROLLER, MECHANICAL_MIXER -> new Vector3f(0.75f, 0.75f, 0.75f);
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

    private static boolean isPrimaryAlive(KineticBlockType type, RenderHandle handle) {
        if (!type.isKinetic()) {
            return handle.housingDisplay != null && handle.housingDisplay.isValid();
        }
        return handle.rotorDisplay != null && handle.rotorDisplay.isValid();
    }

    private static void removeHandleEntities(RenderHandle handle) {
        if (handle.rotorDisplay != null && handle.rotorDisplay.isValid()) handle.rotorDisplay.remove();
        if (handle.housingDisplay != null && handle.housingDisplay.isValid()) handle.housingDisplay.remove();
        if (handle.auxiliaryDisplay != null && handle.auxiliaryDisplay.isValid()) handle.auxiliaryDisplay.remove();
    }
}
