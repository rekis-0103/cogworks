package me.rekis.cogworks.interaction;

import me.rekis.cogworks.core.CogworksItems;
import me.rekis.cogworks.kinetic.Axis3D;
import me.rekis.cogworks.kinetic.BlockPos;
import me.rekis.cogworks.kinetic.KineticBlockType;
import me.rekis.cogworks.kinetic.KineticNode;
import me.rekis.cogworks.machine.MachineRuntimeManager;
import me.rekis.cogworks.resourcepack.ResourcePackService;
import me.rekis.cogworks.security.OwnershipGuard;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Interaction, security, anti-grief, and chunk lifecycle router (Blueprint v2.0).
 */
public final class CogworksListener implements Listener {

    private final CogworksItems items;
    private final MachineRuntimeManager manager;
    private final ResourcePackService packService;

    public CogworksListener(
            CogworksItems items,
            MachineRuntimeManager manager,
            ResourcePackService packService
    ) {
        this.items = items;
        this.manager = manager;
        this.packService = packService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        packService.sendToPlayer(event.getPlayer());
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        manager.loadWorld(event.getWorld());
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        manager.onChunkLoad(event.getWorld(), event.getChunk().getX(), event.getChunk().getZ());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        manager.onChunkUnload(event.getWorld(), event.getChunk().getX(), event.getChunk().getZ());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        Action action = event.getAction();
        Block clicked = event.getClickedBlock();
        Player player = event.getPlayer();
        ItemStack handItem = event.getItem();

        if (action == Action.LEFT_CLICK_BLOCK && clicked != null) {
            KineticNode existing = manager.getNode(clicked);
            if (existing != null && player.getGameMode() != GameMode.CREATIVE) {
                event.setCancelled(true);
                if (!manager.ownershipGuard().canPerform(player, existing, OwnershipGuard.ActionType.ENGINEER)) {
                    denyOwnership(player);
                    return;
                }
                breakKineticBlock(player, clicked, existing);
            }
            return;
        }

        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            if (handleHandheldCreateTool(player, handItem)) {
                event.setCancelled(true);
                return;
            }
        }

        if (action != Action.RIGHT_CLICK_BLOCK || clicked == null) return;

        KineticNode clickedNode = manager.getNode(clicked);

        // 1. Wrench interaction (rotate / instant dismantle)
        if (clickedNode != null && items.isWrench(handItem)) {
            event.setCancelled(true);
            if (!manager.ownershipGuard().canPerform(player, clickedNode, OwnershipGuard.ActionType.ENGINEER)) {
                denyOwnership(player);
                return;
            }
            if (player.isSneaking()) {
                manager.removeNode(clicked.getWorld(), clickedNode.pos(), player.getUniqueId());
                if (player.getGameMode() != GameMode.CREATIVE) {
                    ItemStack drop = items.createBlockItem(clickedNode.type(), 1);
                    if (drop != null) {
                        var leftover = player.getInventory().addItem(drop);
                        leftover.values().forEach(it -> clicked.getWorld().dropItemNaturally(clicked.getLocation().add(0.5, 0.5, 0.5), it));
                    }
                }
                clicked.getWorld().playSound(clicked.getLocation(), Sound.BLOCK_WOOD_BREAK, 0.8f, 1.2f);
                player.sendActionBar(Component.text("Bongkar: " + clickedNode.type().displayName(), NamedTextColor.YELLOW));
            } else {
                manager.rotateWithWrench(player, clicked.getWorld(), clickedNode);
            }
            return;
        }

        // 2. Depot / Basin item place/take
        if (clickedNode != null && (clickedNode.type() == KineticBlockType.DEPOT || clickedNode.type() == KineticBlockType.BASIN)
                && items.getKineticBlockType(handItem) == null) {
            event.setCancelled(true);
            if (!manager.ownershipGuard().canPerform(player, clickedNode, OwnershipGuard.ActionType.OPERATE)) {
                denyOwnership(player);
                return;
            }
            manager.interactDepot(player, clicked.getWorld(), clickedNode, handItem);
            return;
        }

        // 2b. Blaze Burner fueling & Gauge readout
        if (clickedNode != null && clickedNode.type() == KineticBlockType.BLAZE_BURNER && items.getKineticBlockType(handItem) == null) {
            if (manager.tryFuelBlazeBurner(player, clicked.getWorld(), clickedNode, handItem)) {
                event.setCancelled(true);
                return;
            }
        }
        if (clickedNode != null && (clickedNode.type() == KineticBlockType.SPEEDOMETER || clickedNode.type() == KineticBlockType.STRESSOMETER)
                && items.getKineticBlockType(handItem) == null) {
            event.setCancelled(true);
            manager.showGaugeReadout(player, clicked.getWorld(), clickedNode);
            return;
        }

        // 3. Hand Crank spin
        if (clickedNode != null && clickedNode.type() == KineticBlockType.HAND_CRANK && items.getKineticBlockType(handItem) == null) {
            event.setCancelled(true);
            if (!manager.ownershipGuard().canPerform(player, clickedNode, OwnershipGuard.ActionType.OPERATE)) {
                denyOwnership(player);
                return;
            }
            manager.crankHandCrank(player, clicked.getWorld(), clickedNode, player.isSneaking());
            return;
        }

        // 4. Millstone / Crushing Wheel / Mechanical Saw processing
        if (clickedNode != null && clickedNode.type() == KineticBlockType.MILLSTONE && items.getKineticBlockType(handItem) == null) {
            if (!manager.ownershipGuard().canPerform(player, clickedNode, OwnershipGuard.ActionType.OPERATE)) {
                event.setCancelled(true);
                denyOwnership(player);
                return;
            }
            if (manager.tryGrindInMillstone(player, clicked.getWorld(), clickedNode, handItem)) {
                event.setCancelled(true);
                return;
            }
        }
        if (clickedNode != null && clickedNode.type() == KineticBlockType.CRUSHING_WHEEL && items.getKineticBlockType(handItem) == null) {
            if (!manager.ownershipGuard().canPerform(player, clickedNode, OwnershipGuard.ActionType.OPERATE)) {
                event.setCancelled(true);
                denyOwnership(player);
                return;
            }
            if (manager.tryCrushInCrushingWheel(player, clicked.getWorld(), clickedNode, handItem)) {
                event.setCancelled(true);
                return;
            }
        }
        if (clickedNode != null && clickedNode.type() == KineticBlockType.MECHANICAL_SAW && items.getKineticBlockType(handItem) == null) {
            if (!manager.ownershipGuard().canPerform(player, clickedNode, OwnershipGuard.ActionType.OPERATE)) {
                event.setCancelled(true);
                denyOwnership(player);
                return;
            }
            if (manager.trySawInMechanicalSaw(player, clicked.getWorld(), clickedNode, handItem)) {
                event.setCancelled(true);
                return;
            }
        }

        // 5. Place new Cogworks machine/block
        KineticBlockType placeType = items.getKineticBlockType(handItem);
        if (placeType != null) {
            event.setCancelled(true);
            BlockFace face = event.getBlockFace();
            Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(face);
            if (!target.isReplaceable() && target.getType() != Material.AIR && target.getType() != Material.WATER) {
                return;
            }
            if (manager.getNode(target) != null) return;

            BlockPos pos = new BlockPos(target.getX(), target.getY(), target.getZ());
            if (!manager.canPlaceInChunk(target.getWorld(), pos)) {
                player.sendActionBar(Component.text("Batas maksimum mesin per chunk tercapai!", NamedTextColor.RED));
                return;
            }

            Axis3D axis = determinePlacementAxis(player, face, placeType, clickedNode);
            manager.placeNode(target.getWorld(), pos, placeType, axis, player.getUniqueId());

            if (player.getGameMode() != GameMode.CREATIVE && handItem != null) {
                handItem.setAmount(handItem.getAmount() - 1);
            }
            target.getWorld().playSound(target.getLocation(), Sound.BLOCK_WOOD_PLACE, 0.9f, 1.0f);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        KineticNode node = manager.getNode(block);
        if (node == null) return;
        event.setCancelled(true);
        if (!manager.ownershipGuard().canPerform(event.getPlayer(), node, OwnershipGuard.ActionType.ENGINEER)) {
            denyOwnership(event.getPlayer());
            return;
        }
        breakKineticBlock(event.getPlayer(), block, node);
    }

    // Anti-grief: prevent vanilla pistons from pushing/pulling Cogworks blocks
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block b : event.getBlocks()) {
            if (manager.getNode(b) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block b : event.getBlocks()) {
            if (manager.getNode(b) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    // Anti-grief: protect Cogworks machines from explosions
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(b -> manager.getNode(b) != null);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(b -> manager.getNode(b) != null);
    }

    @EventHandler
    public void onBlockRedstone(BlockRedstoneEvent event) {
        manager.syncRedstoneAround(event.getBlock());
    }

    @EventHandler
    public void onBlockPhysics(BlockPhysicsEvent event) {
        Material type = event.getChangedType();
        if (type == Material.REDSTONE_WIRE || type == Material.LEVER || type == Material.REDSTONE_TORCH
                || type == Material.REPEATER || type == Material.REDSTONE_BLOCK || type == Material.STONE_BUTTON) {
            manager.syncRedstoneAround(event.getBlock());
        }
    }

    private void breakKineticBlock(Player player, Block block, KineticNode node) {
        manager.removeNode(block.getWorld(), node.pos(), player.getUniqueId());
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_WOOD_BREAK, 0.9f, 1.0f);
        if (player.getGameMode() != GameMode.CREATIVE) {
            ItemStack drop = items.createBlockItem(node.type(), 1);
            if (drop != null) {
                block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), drop);
            }
        }
    }

    private boolean handleHandheldCreateTool(Player player, ItemStack handItem) {
        String id = items.getCustomItemId(handItem);
        if (id == null) return false;

        // 1. Sand Paper / Red Sand Paper polishing Rose Quartz in offhand
        if (items.isSandPaper(handItem)) {
            ItemStack offhand = player.getInventory().getItemInOffHand();
            if (CogworksItems.ID_ROSE_QUARTZ.equals(items.getCustomItemId(offhand))) {
                offhand.setAmount(offhand.getAmount() - 1);
                ItemStack polished = items.createItem(CogworksItems.ID_POLISHED_ROSE_QUARTZ, 1);
                var leftover = player.getInventory().addItem(polished);
                leftover.values().forEach(it -> player.getWorld().dropItemNaturally(player.getLocation(), it));
                player.getWorld().playSound(player.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.7f, 1.5f);
                player.getWorld().spawnParticle(Particle.CRIT, player.getEyeLocation().add(player.getLocation().getDirection().multiply(0.8)), 8, 0.15, 0.15, 0.15, 0.03);
                player.sendActionBar(Component.text("✨ Memoles Rose Quartz -> Polished Rose Quartz!", NamedTextColor.LIGHT_PURPLE));
                return true;
            }
            return false;
        }

        // 2. Nugget of Experience -> absorb +5 XP
        if (CogworksItems.ID_EXPERIENCE_NUGGET.equals(id)) {
            handItem.setAmount(handItem.getAmount() - 1);
            player.giveExp(5);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
            return true;
        }

        // 3. Builder's Tea -> Haste I for 60s
        if (CogworksItems.ID_BUILDERS_TEA.equals(id)) {
            handItem.setAmount(handItem.getAmount() - 1);
            player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 1200, 0));
            player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_DRINK, 0.8f, 1.1f);
            player.sendActionBar(Component.text("☕ Builder's Tea: Haste I (60 detik)!", NamedTextColor.GOLD));
            return true;
        }

        // 4. Potato Cannon -> fires Potato / Baked Potato from inventory
        if (CogworksItems.ID_POTATO_CANNON.equals(id)) {
            Material ammo = null;
            if (player.getInventory().contains(Material.BAKED_POTATO)) ammo = Material.BAKED_POTATO;
            else if (player.getInventory().contains(Material.POTATO)) ammo = Material.POTATO;
            if (ammo == null) {
                player.sendActionBar(Component.text("🥔 Potato Cannon butuh Potato atau Baked Potato di inventory!", NamedTextColor.YELLOW));
                return true;
            }
            player.getInventory().removeItem(new ItemStack(ammo, 1));
            Snowball proj = player.launchProjectile(Snowball.class, player.getLocation().getDirection().multiply(2.1));
            proj.setItem(new ItemStack(ammo));
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.35f, 1.7f);
            return true;
        }

        return false;
    }

    private static void denyOwnership(Player player) {
        player.sendActionBar(Component.text("✖ Anda tidak memiliki izin pada mesin Cogworks milik pemain lain.", NamedTextColor.RED));
    }

    private static Axis3D determinePlacementAxis(Player player, BlockFace clickedFace, KineticBlockType placeType, KineticNode clickedNode) {
        if (placeType == KineticBlockType.GEARBOX || placeType == KineticBlockType.MILLSTONE || placeType == KineticBlockType.DEPOT) {
            return Axis3D.Y;
        }
        if (placeType == KineticBlockType.MECHANICAL_PRESS) {
            return switch (player.getFacing()) {
                case EAST, WEST -> Axis3D.Z;
                default -> Axis3D.X;
            };
        }
        if (player.isSneaking()) {
            float pitch = player.getLocation().getPitch();
            if (Math.abs(pitch) > 55f && placeType != KineticBlockType.VERTICAL_GEARBOX) {
                return Axis3D.Y;
            }
            return switch (player.getFacing()) {
                case EAST, WEST -> Axis3D.X;
                default -> Axis3D.Z;
            };
        }
        if (clickedNode != null
                && (placeType == KineticBlockType.COGWHEEL || placeType == KineticBlockType.LARGE_COGWHEEL)
                && (clickedNode.type() == KineticBlockType.COGWHEEL || clickedNode.type() == KineticBlockType.LARGE_COGWHEEL)) {
            if (faceToAxis(clickedFace) != clickedNode.axis()) {
                return clickedNode.axis();
            }
        }
        Axis3D faceAxis = faceToAxis(clickedFace);
        if (placeType == KineticBlockType.VERTICAL_GEARBOX && faceAxis == Axis3D.Y) {
            return switch (player.getFacing()) {
                case EAST, WEST -> Axis3D.X;
                default -> Axis3D.Z;
            };
        }
        return faceAxis;
    }

    private static Axis3D faceToAxis(BlockFace face) {
        return switch (face) {
            case EAST, WEST -> Axis3D.X;
            case UP, DOWN -> Axis3D.Y;
            default -> Axis3D.Z;
        };
    }
}
