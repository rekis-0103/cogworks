package me.rekis.cogworks.kinetic;

/**
 * Machine & kinetic component types for Phase 1 Mechanical MVP (Blueprint v2.0).
 */
public enum KineticBlockType {
    // Generators
    HAND_CRANK("hand_crank", "Hand Crank", true, true, 32, 8, 0, false),
    WATER_WHEEL("water_wheel", "Water Wheel", true, true, 8, 32, 0, false),
    LARGE_WATER_WHEEL("large_water_wheel", "Large Water Wheel", true, true, 4, 128, 0, false),
    CREATIVE_MOTOR("creative_motor", "Creative Motor", true, true, 32, 16384, 0, true),

    // Transmission & Control
    SHAFT("shaft", "Shaft", true, false, 0, 0, 0, false),
    COGWHEEL("cogwheel", "Cogwheel", true, false, 0, 0, 0, false),
    LARGE_COGWHEEL("large_cogwheel", "Large Cogwheel", true, false, 0, 0, 0, false),
    GEARBOX("gearbox", "Gearbox", true, false, 0, 0, 0, true),
    VERTICAL_GEARBOX("vertical_gearbox", "Vertical Gearbox", true, false, 0, 0, 0, true),
    CLUTCH("clutch", "Clutch", true, false, 0, 0, 0, true),
    GEARSHIFT("gearshift", "Gearshift", true, false, 0, 0, 0, true),

    // Phase 1 MVP Processing Machines & Staging Platform
    MILLSTONE("millstone", "Millstone", true, false, 0, 0, 4, true),
    MECHANICAL_PRESS("mechanical_press", "Mechanical Press", true, false, 0, 0, 8, true),
    DEPOT("depot", "Depot", false, false, 0, 0, 0, true);

    private final String id;
    private final String displayName;
    private final boolean kinetic;
    private final boolean generator;
    private final long defaultBaseRpm;
    private final long stressCapacityPerRpm;
    private final long stressImpactPerRpm;
    private final boolean solidBlock;

    KineticBlockType(
            String id,
            String displayName,
            boolean kinetic,
            boolean generator,
            long defaultBaseRpm,
            long stressCapacityPerRpm,
            long stressImpactPerRpm,
            boolean solidBlock
    ) {
        this.id = id;
        this.displayName = displayName;
        this.kinetic = kinetic;
        this.generator = generator;
        this.defaultBaseRpm = defaultBaseRpm;
        this.stressCapacityPerRpm = stressCapacityPerRpm;
        this.stressImpactPerRpm = stressImpactPerRpm;
        this.solidBlock = solidBlock;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public boolean isKinetic() {
        return kinetic;
    }

    public boolean isGenerator() {
        return generator;
    }

    public Rational defaultBaseRpm() {
        return Rational.of(defaultBaseRpm);
    }

    public Rational stressCapacityPerRpm() {
        return Rational.of(stressCapacityPerRpm);
    }

    public Rational stressImpactPerRpm() {
        return Rational.of(stressImpactPerRpm);
    }

    public boolean isSolidBlock() {
        return solidBlock;
    }

    public boolean hasShaftOnAxis() {
        return switch (this) {
            case SHAFT, COGWHEEL, LARGE_COGWHEEL, WATER_WHEEL, LARGE_WATER_WHEEL,
                 HAND_CRANK, CREATIVE_MOTOR, CLUTCH, GEARSHIFT, MECHANICAL_PRESS -> true;
            case GEARBOX, VERTICAL_GEARBOX, MILLSTONE, DEPOT -> false;
        };
    }

    public boolean isGearbox() {
        return this == GEARBOX || this == VERTICAL_GEARBOX;
    }

    public boolean isSmallCogLike() {
        return this == COGWHEEL || this == MILLSTONE;
    }

    public static KineticBlockType fromId(String id) {
        if (id == null) return null;
        for (KineticBlockType type : values()) {
            if (type.id.equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
