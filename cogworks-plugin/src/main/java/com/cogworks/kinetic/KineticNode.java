package com.cogworks.kinetic;

import java.util.Objects;

/**
 * State of a single kinetic block placed in a world.
 */
public final class KineticNode {
    private final BlockPos pos;
    private final KineticBlockType type;
    private Axis3D axis;
    private boolean redstonePowered;
    private boolean generatorActive;
    private float configuredRpm;

    // Computed by KineticNetworkSolver
    private long networkId = -1L;
    private float speedRpm = 0f;
    private boolean overstressed = false;
    private boolean speedConflict = false;
    private float networkStressUsed = 0f;
    private float networkStressCapacity = 0f;

    public KineticNode(BlockPos pos, KineticBlockType type, Axis3D axis) {
        this.pos = Objects.requireNonNull(pos, "pos");
        this.type = Objects.requireNonNull(type, "type");
        this.axis = Objects.requireNonNull(axis, "axis");
        this.configuredRpm = type.defaultBaseRpm();
        this.generatorActive = (type == KineticBlockType.CREATIVE_MOTOR);
    }

    public BlockPos pos() {
        return pos;
    }

    public KineticBlockType type() {
        return type;
    }

    public Axis3D axis() {
        return axis;
    }

    public void setAxis(Axis3D axis) {
        this.axis = Objects.requireNonNull(axis, "axis");
    }

    public boolean isRedstonePowered() {
        return redstonePowered;
    }

    public void setRedstonePowered(boolean redstonePowered) {
        this.redstonePowered = redstonePowered;
    }

    public boolean isGeneratorActive() {
        return generatorActive;
    }

    public void setGeneratorActive(boolean generatorActive) {
        this.generatorActive = generatorActive;
    }

    public float configuredRpm() {
        return configuredRpm;
    }

    public void setConfiguredRpm(float configuredRpm) {
        this.configuredRpm = Math.max(-256f, Math.min(256f, configuredRpm));
    }

    public float generatedRpm() {
        if (!type.isGenerator() || !generatorActive) {
            return 0f;
        }
        return configuredRpm;
    }

    public float generatedStressCapacity() {
        if (!type.isGenerator() || !generatorActive) {
            return 0f;
        }
        return Math.abs(configuredRpm) * type.stressCapacityPerRpm();
    }

    public float stressImpactAtCurrentSpeed() {
        return Math.abs(speedRpm) * type.stressImpactPerRpm();
    }

    public long networkId() {
        return networkId;
    }

    public float speedRpm() {
        return speedRpm;
    }

    public boolean isOverstressed() {
        return overstressed;
    }

    public boolean hasSpeedConflict() {
        return speedConflict;
    }

    public float networkStressUsed() {
        return networkStressUsed;
    }

    public float networkStressCapacity() {
        return networkStressCapacity;
    }

    void resetComputedState() {
        this.networkId = -1L;
        this.speedRpm = 0f;
        this.overstressed = false;
        this.speedConflict = false;
        this.networkStressUsed = 0f;
        this.networkStressCapacity = 0f;
    }

    void applyComputedState(
            long networkId,
            float speedRpm,
            boolean overstressed,
            boolean speedConflict,
            float networkStressUsed,
            float networkStressCapacity
    ) {
        this.networkId = networkId;
        this.speedRpm = speedRpm;
        this.overstressed = overstressed;
        this.speedConflict = speedConflict;
        this.networkStressUsed = networkStressUsed;
        this.networkStressCapacity = networkStressCapacity;
    }

    /**
     * Checks whether this node exposes a shaft connection port on the given face.
     */
    public boolean hasShaftPortOn(Direction3D face) {
        if (type == KineticBlockType.MILLSTONE) {
            // Millstone accepts shaft input from the bottom or meshes as a small cog on Y axis
            return face == Direction3D.DOWN;
        }
        if (type == KineticBlockType.GEARBOX) {
            // Horizontal gearbox (axis Y) exposes ports on NORTH, SOUTH, EAST, WEST
            return face.axis() != Axis3D.Y;
        }
        if (type == KineticBlockType.VERTICAL_GEARBOX) {
            // Vertical gearbox exposes ports on the 4 faces perpendicular to its axis
            return face.axis() != axis;
        }
        if (type.hasShaftOnAxis()) {
            return face.axis() == axis;
        }
        return false;
    }

    /**
     * Gets the shaft axis along a given port face.
     */
    public Axis3D portAxis(Direction3D face) {
        return face.axis();
    }
}
