package me.rekis.cogworks.kinetic;

import java.util.Objects;
import java.util.UUID;

/**
 * Runtime state of a placed Cogworks machine/kinetic node (decoupled from Bukkit/Paper).
 */
public final class KineticNode {

    private static final Rational MIN_RPM = Rational.of(-256);
    private static final Rational MAX_RPM = Rational.of(256);

    private final BlockPos pos;
    private final KineticBlockType type;
    private Axis3D axis;
    private UUID ownerUuid;
    private String companyId;
    private boolean redstonePowered;
    private boolean generatorActive;
    private Rational configuredRpm;
    private long lastRedstoneToggleTick = -1000L;

    // Machine processing progress (Millstone / Mechanical Press)
    private int processTicks = 0;
    private boolean pressAnimatingDown = false;
    private int pressAnimTicksRemaining = 0;

    // Computed by KineticNetworkSolver
    private long networkId = -1L;
    private Rational speedRpm = Rational.ZERO;
    private NetworkStatus status = NetworkStatus.IDLE;
    private boolean conflictOrigin = false;
    private String conflictReason = null;
    private boolean hasUnloadedBoundary = false;
    private Rational networkStressUsed = Rational.ZERO;
    private Rational networkStressCapacity = Rational.ZERO;

    public KineticNode(BlockPos pos, KineticBlockType type, Axis3D axis) {
        this(pos, type, axis, null, null);
    }

    public KineticNode(BlockPos pos, KineticBlockType type, Axis3D axis, UUID ownerUuid, String companyId) {
        this.pos = Objects.requireNonNull(pos, "pos");
        this.type = Objects.requireNonNull(type, "type");
        this.axis = Objects.requireNonNull(axis, "axis");
        this.ownerUuid = ownerUuid;
        this.companyId = companyId;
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

    public UUID ownerUuid() {
        return ownerUuid;
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    public String companyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public boolean isRedstonePowered() {
        return redstonePowered;
    }

    public void setRedstonePowered(boolean redstonePowered) {
        this.redstonePowered = redstonePowered;
    }

    public long lastRedstoneToggleTick() {
        return lastRedstoneToggleTick;
    }

    public void setLastRedstoneToggleTick(long lastRedstoneToggleTick) {
        this.lastRedstoneToggleTick = lastRedstoneToggleTick;
    }

    public boolean isGeneratorActive() {
        return generatorActive;
    }

    public void setGeneratorActive(boolean generatorActive) {
        this.generatorActive = generatorActive;
    }

    public Rational configuredRpm() {
        return configuredRpm;
    }

    public void setConfiguredRpm(Rational configuredRpm) {
        this.configuredRpm = Objects.requireNonNull(configuredRpm).clamp(MIN_RPM, MAX_RPM);
    }

    public int processTicks() {
        return processTicks;
    }

    public void setProcessTicks(int processTicks) {
        this.processTicks = Math.max(0, processTicks);
    }

    public boolean isPressAnimatingDown() {
        return pressAnimatingDown;
    }

    public void triggerPressSlam(int durationTicks) {
        this.pressAnimatingDown = true;
        this.pressAnimTicksRemaining = durationTicks;
    }

    public boolean tickPressAnimation() {
        if (pressAnimTicksRemaining > 0) {
            pressAnimTicksRemaining--;
            if (pressAnimTicksRemaining == 0) {
                pressAnimatingDown = false;
                return true; // state changed back to up
            }
        }
        return false;
    }

    public Rational generatedRpm() {
        if (!type.isGenerator() || !generatorActive) {
            return Rational.ZERO;
        }
        return configuredRpm;
    }

    public Rational generatedStressCapacity() {
        if (!type.isGenerator() || !generatorActive) {
            return Rational.ZERO;
        }
        return configuredRpm.abs().mul(type.stressCapacityPerRpm());
    }

    public long networkId() {
        return networkId;
    }

    public Rational speedRpm() {
        return speedRpm;
    }

    public NetworkStatus status() {
        return status;
    }

    public boolean isOverstressed() {
        return status == NetworkStatus.OVERSTRESSED;
    }

    public boolean hasSpeedConflict() {
        return status == NetworkStatus.SPEED_CONFLICT;
    }

    public boolean isConflictOrigin() {
        return conflictOrigin;
    }

    public String conflictReason() {
        return conflictReason;
    }

    public boolean hasUnloadedBoundary() {
        return hasUnloadedBoundary;
    }

    public Rational networkStressUsed() {
        return networkStressUsed;
    }

    public Rational networkStressCapacity() {
        return networkStressCapacity;
    }

    void resetComputedState() {
        this.networkId = -1L;
        this.speedRpm = Rational.ZERO;
        this.status = NetworkStatus.IDLE;
        this.conflictOrigin = false;
        this.conflictReason = null;
        this.hasUnloadedBoundary = false;
        this.networkStressUsed = Rational.ZERO;
        this.networkStressCapacity = Rational.ZERO;
    }

    void applyComputedState(
            long networkId,
            Rational speedRpm,
            NetworkStatus status,
            boolean conflictOrigin,
            String conflictReason,
            boolean hasUnloadedBoundary,
            Rational networkStressUsed,
            Rational networkStressCapacity
    ) {
        this.networkId = networkId;
        this.speedRpm = speedRpm;
        this.status = status;
        this.conflictOrigin = conflictOrigin;
        this.conflictReason = conflictReason;
        this.hasUnloadedBoundary = hasUnloadedBoundary;
        this.networkStressUsed = networkStressUsed;
        this.networkStressCapacity = networkStressCapacity;
    }

    public boolean hasShaftPortOn(Direction3D face) {
        if (!type.isKinetic()) {
            return false;
        }
        if (type == KineticBlockType.MILLSTONE || type == KineticBlockType.TURNTABLE) {
            return face == Direction3D.DOWN;
        }
        if (type == KineticBlockType.MECHANICAL_MIXER) {
            return face == Direction3D.UP;
        }
        if (type == KineticBlockType.GEARBOX) {
            return face.axis() != Axis3D.Y;
        }
        if (type == KineticBlockType.VERTICAL_GEARBOX) {
            return face.axis() != axis;
        }
        if (type.hasShaftOnAxis()) {
            return face.axis() == axis;
        }
        return false;
    }
}
