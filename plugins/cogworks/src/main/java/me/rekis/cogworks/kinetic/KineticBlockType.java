package me.rekis.cogworks.kinetic;

/**
 * Full Create-inspired kinetic, processing, logistics, fluid, casing, contraption, and train block catalog.
 * All block names match official Create Mod (by simibubi & The Create Team) exact names.
 */
public enum KineticBlockType {
    // --- Generators (Rotational Power Sources) ---
    HAND_CRANK("hand_crank", "Hand Crank", true, true, 32, 8, 0, false),
    WATER_WHEEL("water_wheel", "Water Wheel", true, true, 8, 32, 0, false),
    LARGE_WATER_WHEEL("large_water_wheel", "Large Water Wheel", true, true, 4, 128, 0, false),
    WINDMILL_BEARING("windmill_bearing", "Windmill Bearing", true, true, 8, 64, 0, true),
    STEAM_ENGINE("steam_engine", "Steam Engine", true, true, 64, 32, 0, true),
    CREATIVE_MOTOR("creative_motor", "Creative Motor", true, true, 32, 16384, 0, true),

    // --- Kinetic Transmission & Control ---
    SHAFT("shaft", "Shaft", true, false, 0, 0, 0, false),
    COGWHEEL("cogwheel", "Cogwheel", true, false, 0, 0, 0, false),
    LARGE_COGWHEEL("large_cogwheel", "Large Cogwheel", true, false, 0, 0, 0, false),
    GEARBOX("gearbox", "Gearbox", true, false, 0, 0, 0, true),
    VERTICAL_GEARBOX("vertical_gearbox", "Vertical Gearbox", true, false, 0, 0, 0, true),
    CLUTCH("clutch", "Clutch", true, false, 0, 0, 0, true),
    GEARSHIFT("gearshift", "Gearshift", true, false, 0, 0, 0, true),
    ENCASED_CHAIN_DRIVE("encased_chain_drive", "Encased Chain Drive", true, false, 0, 0, 0, true),
    ADJUSTABLE_CHAIN_GEARSHIFT("adjustable_chain_gearshift", "Adjustable Chain Gearshift", true, false, 0, 0, 0, true),
    ROTATION_SPEED_CONTROLLER("rotation_speed_controller", "Rotation Speed Controller", true, false, 0, 0, 0, true),
    SPEEDOMETER("speedometer", "Speedometer", true, false, 0, 0, 0, true),
    STRESSOMETER("stressometer", "Stressometer", true, false, 0, 0, 0, true),
    TURNTABLE("turntable", "Turntable", true, false, 0, 0, 1, true),

    // --- Processing & Automation Machines ---
    MILLSTONE("millstone", "Millstone", true, false, 0, 0, 4, true),
    CRUSHING_WHEEL("crushing_wheel", "Crushing Wheel", true, false, 0, 0, 8, true),
    MECHANICAL_PRESS("mechanical_press", "Mechanical Press", true, false, 0, 0, 8, true),
    MECHANICAL_MIXER("mechanical_mixer", "Mechanical Mixer", true, false, 0, 0, 4, true),
    BASIN("basin", "Basin", false, false, 0, 0, 0, true),
    BLAZE_BURNER("blaze_burner", "Blaze Burner", false, false, 0, 0, 0, true),
    ENCASED_FAN("encased_fan", "Encased Fan", true, false, 0, 0, 2, true),
    MECHANICAL_DRILL("mechanical_drill", "Mechanical Drill", true, false, 0, 0, 4, true),
    MECHANICAL_SAW("mechanical_saw", "Mechanical Saw", true, false, 0, 0, 4, true),
    DEPLOYER("deployer", "Deployer", true, false, 0, 0, 4, true),
    MECHANICAL_CRAFTER("mechanical_crafter", "Mechanical Crafter", true, false, 0, 0, 2, true),
    MECHANICAL_ARM("mechanical_arm", "Mechanical Arm", true, false, 0, 0, 2, true),

    // --- Logistics & Storage ---
    BELT("belt", "Mechanical Belt", true, false, 0, 0, 1, true),
    DEPOT("depot", "Depot", false, false, 0, 0, 0, true),
    CHUTE("chute", "Chute", false, false, 0, 0, 0, true),
    SMART_CHUTE("smart_chute", "Smart Chute", false, false, 0, 0, 0, true),
    ANDESITE_FUNNEL("andesite_funnel", "Andesite Funnel", false, false, 0, 0, 0, true),
    BRASS_FUNNEL("brass_funnel", "Brass Funnel", false, false, 0, 0, 0, true),
    ANDESITE_TUNNEL("andesite_tunnel", "Andesite Tunnel", false, false, 0, 0, 0, true),
    BRASS_TUNNEL("brass_tunnel", "Brass Tunnel", false, false, 0, 0, 0, true),
    ITEM_VAULT("item_vault", "Item Vault", false, false, 0, 0, 0, true),
    WEIGHTED_EJECTOR("weighted_ejector", "Weighted Ejector", true, false, 0, 0, 2, true),
    STOCK_LINK("stock_link", "Stock Link", false, false, 0, 0, 0, true),
    PACKAGE_FROGPORT("package_frogport", "Package Frogport", false, false, 0, 0, 0, true),

    // --- Fluids & Piping ---
    FLUID_PIPE("fluid_pipe", "Fluid Pipe", false, false, 0, 0, 0, false),
    MECHANICAL_PUMP("mechanical_pump", "Mechanical Pump", true, false, 0, 0, 4, true),
    FLUID_VALVE("fluid_valve", "Fluid Valve", true, false, 0, 0, 0, true),
    FLUID_TANK("fluid_tank", "Fluid Tank", false, false, 0, 0, 0, true),
    SPOUT("spout", "Spout", false, false, 0, 0, 0, true),
    ITEM_DRAIN("item_drain", "Item Drain", false, false, 0, 0, 0, true),
    HOSE_PULLEY("hose_pulley", "Hose Pulley", true, false, 0, 0, 4, true),

    // --- Contraptions, Sails & Trains ---
    WHITE_SAIL("white_sail", "Windmill Sail", false, false, 0, 0, 0, true),
    MECHANICAL_BEARING("mechanical_bearing", "Mechanical Bearing", true, false, 0, 0, 4, true),
    MECHANICAL_PISTON("mechanical_piston", "Mechanical Piston", true, false, 0, 0, 4, true),
    ROPE_PULLEY("rope_pulley", "Rope Pulley", true, false, 0, 0, 4, true),
    ELEVATOR_PULLEY("elevator_pulley", "Elevator Pulley", true, false, 0, 0, 4, true),
    GANTRY_CARRIAGE("gantry_carriage", "Gantry Carriage", true, false, 0, 0, 4, true),
    LINEAR_CHASSIS("linear_chassis", "Linear Chassis", false, false, 0, 0, 0, true),
    RADIAL_CHASSIS("radial_chassis", "Radial Chassis", false, false, 0, 0, 0, true),
    CART_ASSEMBLER("cart_assembler", "Cart Assembler", false, false, 0, 0, 0, true),
    TRAIN_TRACK("track", "Train Track", false, false, 0, 0, 0, true),
    TRAIN_STATION("track_station", "Train Station", false, false, 0, 0, 0, true),
    TRAIN_CONTROLS("controls", "Train Controls", false, false, 0, 0, 0, true),

    // --- Structural Casings & Building Blocks ---
    ANDESITE_CASING("andesite_casing", "Andesite Casing", false, false, 0, 0, 0, true),
    COPPER_CASING("copper_casing", "Copper Casing", false, false, 0, 0, 0, true),
    BRASS_CASING("brass_casing", "Brass Casing", false, false, 0, 0, 0, true),
    RAILWAY_CASING("railway_casing", "Railway Casing", false, false, 0, 0, 0, true),
    INDUSTRIAL_IRON_BLOCK("industrial_iron_block", "Industrial Iron Block", false, false, 0, 0, 0, true);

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
                 HAND_CRANK, WINDMILL_BEARING, STEAM_ENGINE, CREATIVE_MOTOR,
                 CLUTCH, GEARSHIFT, ENCASED_CHAIN_DRIVE, ADJUSTABLE_CHAIN_GEARSHIFT,
                 ROTATION_SPEED_CONTROLLER, SPEEDOMETER, STRESSOMETER, TURNTABLE,
                 CRUSHING_WHEEL, MECHANICAL_PRESS, ENCASED_FAN, MECHANICAL_DRILL,
                 MECHANICAL_SAW, DEPLOYER, BELT, WEIGHTED_EJECTOR,
                 MECHANICAL_PUMP, FLUID_VALVE, HOSE_PULLEY,
                 MECHANICAL_BEARING, MECHANICAL_PISTON, ROPE_PULLEY,
                 ELEVATOR_PULLEY, GANTRY_CARRIAGE -> true;
            default -> false;
        };
    }

    public boolean isGearbox() {
        return this == GEARBOX || this == VERTICAL_GEARBOX;
    }

    public boolean isChainDrive() {
        return this == ENCASED_CHAIN_DRIVE || this == ADJUSTABLE_CHAIN_GEARSHIFT;
    }

    public boolean isSmallCogLike() {
        return this == COGWHEEL || this == MILLSTONE || this == MECHANICAL_MIXER
                || this == MECHANICAL_CRAFTER || this == MECHANICAL_ARM
                || this == MECHANICAL_PUMP;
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
