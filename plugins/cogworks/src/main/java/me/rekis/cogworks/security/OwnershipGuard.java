package me.rekis.cogworks.security;

import me.rekis.cogworks.kinetic.KineticNode;
import org.bukkit.entity.Player;

/**
 * Ownership & permission gate for all machine interactions.
 * Phase 1 checks direct owner / admin; Phase 3 extends cleanly to Company RBAC without modifying call sites.
 */
public interface OwnershipGuard {

    enum ActionType {
        VIEW_HUD,
        OPERATE,    // Insert/take items, crank hand crank, use millstone/depot
        ENGINEER,   // Wrench rotate, dismantle, break machine
        MANAGE      // Transfer ownership / claim administration
    }

    boolean canPerform(Player player, KineticNode node, ActionType action);
}
