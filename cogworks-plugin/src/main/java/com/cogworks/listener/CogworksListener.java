package com.cogworks.listener;

import com.cogworks.core.CogworksItems;
import com.cogworks.kinetic.Axis3D;
import com.cogworks.kinetic.BlockPos;
import com.cogworks.kinetic.KineticBlockType;
import com.cogworks.kinetic.KineticNode;
import com.cogworks.kinetic.KineticWorldManager;
import com.cogworks.resourcepack.EmbeddedResourcePackServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Handles player placement, breaking, Wrench rotation/dismantling, Hand Crank spinning,
 * Millstone grinding, redstone updates, and Resource Pack delivery on join.
 */
public final class CogworksListener implements Listener {

    private final CogworksItems items;
    private final KineticWorldManager worldManager;
    private final EmbeddedResourcePackServer packServer;

    public CogworksListener(
            CogworksItems items,
            KineticWorldManager worldManager,
            EmbeddedResourcePackServer packServer
    ) {
        this.items = items;
        this.worldManager = worldManager;
        this.packServer = packServer;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        packServer.sendToPlayer(event.getPlayer());
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        worldManager.loadWorld(event.getWorld());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        Block clicked = event.getClickedBlock();
        Player player = event.getPlayer();
        ItemStack handItem = event.getItem();

        if (action == Action.LEFT_CLICK_BLOCK && clicked != null) {
            // Allow survival players to break BARRIER-backed kinetic blocks cleanly with left click
            KineticNode existing = worldManager.getNode(clicked);
            if (existing != null && player.getGameMode() != GameMode.CREATIVE) {
                event.setCancelled(true);
                breakKineticBlock(player, clicked, existing);
            }
            return;
        }

        if (action != Action.RIGHT_CLICK_BLOCK || clicked == null) {
            return;
        }

        KineticNode clickedNode = worldManager.getNode(clicked);

        // 1. Wrench interaction on existing kinetic block
        if (clickedNode != null && items.isWrench(handItem)) {
            event.setCancelled(true);
            if (player.isSneaking()) {
                // Instant dismantle directly to inventory
                BlockPos pos = clickedNode.pos();
                worldManager.removeNode(clicked.getWorld(), pos);
                if (player.getGameMode() != GameMode.CREATIVE) {
                    ItemStack drop = items.createBlockItem(clickedNode.type(), 1);
                    if (drop != null) {
                        var leftover = player.getInventory().addItem(drop);
                        leftover.values().forEach(item -> clicked.getWorld().dropItemNaturally(clicked.getLocation().add(0.5, 0.5, 0.5), item));
                    }
                }
                clicked.getWorld().playSound(clicked.getLocation(), Sound.BLOCK_WOOD_BREAK, 0.8f, 1.2f);
                player.sendActionBar(Component.text("Bongkar: " + clickedNode.type().displayName(), NamedTextColor.YELLOW));
            } else {
                worldManager.rotateWithWrench(player, clicked.getWorld(), clickedNode);
            }
            return;
        }

        // 2. Hand Crank click
        if (clickedNode != null && clickedNode.type() == KineticBlockType.HAND_CRANK && items.getKineticBlockType(handItem) == null) {
            event.setCancelled(true);
            worldManager.crankHandCrank(player, clicked.getWorld(), clickedNode, player.isSneaking());
            return;
        }

        // 3. Millstone interactive grinding
        if (clickedNode != null && clickedNode.type() == KineticBlockType.MILLSTONE && items.getKineticBlockType(handItem) == null) {
            if (worldManager.tryGrindInMillstone(player, clicked.getWorld(), clickedNode, handItem)) {
                event.setCancelled(true);
                return;
            }
        }

        // 4. Placing a new Cogworks kinetic block
        KineticBlockType placeType = items.getKineticBlockType(handItem);
        if (placeType != null) {
            event.setCancelled(true);
            BlockFace face = event.getBlockFace();
            Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(face);
            if (!target.isReplaceable() && target.getType() != Material.AIR && target.getType() != Material.WATER) {
                return;
            }
            if (worldManager.getNode(target) != null) {
                return;
            }

            Axis3D axis = determinePlacementAxis(player, face, placeType, clickedNode);
            BlockPos pos = new BlockPos(target.getX(), target.getY(), target.getZ());
            worldManager.placeNode(target.getWorld(), pos, placeType, axis);

            if (player.getGameMode() != GameMode.CREATIVE && handItem != null) {
                handItem.setAmount(handItem.getAmount() - 1);
            }
            target.getWorld().playSound(target.getLocation(), Sound.BLOCK_WOOD_PLACE, 0.9f, 1.0f);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        KineticNode node = worldManager.getNode(block);
        if (node == null) {
            return;
        }
        event.setCancelled(true);
        breakKineticBlock(event.getPlayer(), block, node);
    }

    @EventHandler
    public void onBlockRedstone(BlockRedstoneEvent event) {
        worldManager.syncRedstoneAround(event.getBlock());
    }

    @EventHandler
    public void onBlockPhysics(BlockPhysicsEvent event) {
        Material type = event.getChangedType();
        if (type == Material.REDSTONE_WIRE || type == Material.LEVER || type == Material.REDSTONE_TORCH
                || type == Material.REPEATER || type == Material.REDSTONE_BLOCK || type == Material.STONE_BUTTON) {
            worldManager.syncRedstoneAround(event.getBlock());
        }
    }

    private void breakKineticBlock(Player player, Block block, KineticNode node) {
        worldManager.removeNode(block.getWorld(), node.pos());
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_WOOD_BREAK, 0.9f, 1.0f);
        if (player.getGameMode() != GameMode.CREATIVE) {
            ItemStack drop = items.createBlockItem(node.type(), 1);
            if (drop != null) {
                block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), drop);
            }
        }
    }

    private static Axis3D determinePlacementAxis(Player player, BlockFace clickedFace, KineticBlockType placeType, KineticNode clickedNode) {
        if (placeType == KineticBlockType.GEARBOX || placeType == KineticBlockType.MILLSTONE) {
            return Axis3D.Y;
        }
        // Sneaking aligns to player look direction; otherwise align to clicked face (Create Mod convention)
        if (player.isSneaking()) {
            float pitch = player.getLocation().getPitch();
            if (Math.abs(pitch) > 55f && placeType != KineticBlockType.VERTICAL_GEARBOX) {
                return Axis3D.Y;
            }
            BlockFace facing = player.getFacing();
            return switch (facing) {
                case EAST, WEST -> Axis3D.X;
                default -> Axis3D.Z;
            };
        }
        // If placing a cogwheel next to an existing cogwheel on its perpendicular face, match the cogwheel's axis!
        if (clickedNode != null
                && (placeType == KineticBlockType.COGWHEEL || placeType == KineticBlockType.LARGE_COGWHEEL)
                && (clickedNode.type() == KineticBlockType.COGWHEEL || clickedNode.type() == KineticBlockType.LARGE_COGWHEEL)) {
            Axis3D faceAxis = faceToAxis(clickedFace);
            if (faceAxis != clickedNode.axis()) {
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
