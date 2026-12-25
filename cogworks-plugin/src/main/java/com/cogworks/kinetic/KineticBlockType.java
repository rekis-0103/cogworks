package com.cogworks.kinetic;

/**
 * Kinetic component types inspired by Create Mod (Phase 1 core set).
 */
public enum KineticBlockType {
    // Generators
    HAND_CRANK("hand_crank", "Hand Crank", true, 32f, 8f, 0f, false),
    WATER_WHEEL("water_wheel", "Water Wheel", true, 8f, 32f, 0f, false),
    LARGE_WATER_WHEEL("large_water_wheel", "Large Water Wheel", true, 4f, 128f, 0f, false),
    CREATIVE_MOTOR("creative_motor", "Creative Motor", true, 32f, 16384f, 0f, true),

    // Transmission & Control
    SHAFT("shaft", "Shaft", false, 0f, 0f, 0f, false),
    COGWHEEL("cogwheel", "Cogwheel", false, 0f, 0f, 0f, false),
    LARGE_COGWHEEL("large_cogwheel", "Large Cogwheel", false, 0f, 0f, 0f, false),
    GEARBOX("gearbox", "Gearbox", false, 0f, 0f, 0f, true),
    VERTICAL_GEARBOX("vertical_gearbox", "Vertical Gearbox", false, 0f, 0f, 0f, true),
    CLUTCH("clutch", "Clutch", false, 0f, 0f, 0f, true),
    GEARSHIFT("gearshift", "Gearshift", false, 0f, 0f, 0f, true),

    // Basic Kinetic Consumer (allows testing Stress & Overstress in Phase 1!)
    MILLSTONE("millstone", "Millstone", false, 0f, 0f, 4f, true);

    private final String id;
    private final String displayName;
    private final boolean generator;
    private final float defaultBaseRpm;
    private final float stressCapacityPerRpm;
    private final float stressImpactPerRpm;
    private final boolean solidBlock;

    KineticBlockType(
            String id,
            String displayName,
            boolean generator,
            float defaultBaseRpm,
            float stressCapacityPerRpm,
            float stressImpactPerRpm,
            boolean solidBlock
    ) {
        this.id = id;
        this.displayName = displayName;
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

    public boolean isGenerator() {
        return generator;
    }

    public float defaultBaseRpm() {
        return defaultBaseRpm;
    }

    public float stressCapacityPerRpm() {
        return stressCapacityPerRpm;
    }

    public float stressImpactPerRpm() {
        return stressImpactPerRpm;
    }

    public boolean isSolidBlock() {
        return solidBlock;
    }

    public boolean hasShaftOnAxis() {
        return switch (this) {
            case SHAFT, COGWHEEL, LARGE_COGWHEEL, WATER_WHEEL, LARGE_WATER_WHEEL,
                 HAND_CRANK, CREATIVE_MOTOR, CLUTCH, GEARSHIFT -> true;
            case GEARBOX, VERTICAL_GEARBOX, MILLSTONE -> false;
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
