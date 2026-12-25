package me.rekis.cogworks.persistence;

import me.rekis.cogworks.kinetic.BlockPos;

import java.util.UUID;

public record MachineInventoryRecord(
        UUID worldUuid,
        BlockPos pos,
        int slotIndex,
        String itemId,
        int amount
) {}
