package me.rekis.cogworks.persistence;

import me.rekis.cogworks.kinetic.Axis3D;
import me.rekis.cogworks.kinetic.BlockPos;
import me.rekis.cogworks.kinetic.KineticBlockType;
import me.rekis.cogworks.kinetic.Rational;

import java.util.UUID;

public record MachineRecord(
        UUID worldUuid,
        BlockPos pos,
        KineticBlockType type,
        Axis3D axis,
        UUID ownerUuid,
        String companyId,
        Rational configuredRpm,
        boolean redstonePowered
) {}
