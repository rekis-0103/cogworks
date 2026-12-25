package me.rekis.cogworks.security;

import me.rekis.cogworks.kinetic.KineticNode;
import org.bukkit.entity.Player;

/**
 * Phase 1 basic ownership guard:
 * - Anyone can read Engineer's Goggles HUD.
 * - Unowned legacy machines are accessible.
 * - Owners and players with cogworks.admin bypass can operate & engineer machines.
 */
public final class BasicOwnershipGuard implements OwnershipGuard {

    @Override
    public boolean canPerform(Player player, KineticNode node, ActionType action) {
        if (action == ActionType.VIEW_HUD) {
            return true;
        }
        if (player.hasPermission("cogworks.admin")) {
            return true;
        }
        if (node.ownerUuid() == null) {
            return true;
        }
        return node.ownerUuid().equals(player.getUniqueId());
    }
}
