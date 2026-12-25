package com.cogworks.kinetic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KineticNetworkSolverTest {

    private KineticNetworkSolver solver;
    private Map<BlockPos, KineticNode> world;

    @BeforeEach
    void setUp() {
        solver = new KineticNetworkSolver();
        world = new HashMap<>();
    }

    private KineticNode place(int x, int y, int z, KineticBlockType type, Axis3D axis) {
        BlockPos pos = new BlockPos(x, y, z);
        KineticNode node = new KineticNode(pos, type, axis);
        world.put(pos, node);
        return node;
    }

    @Test
    void waterWheelDrivesLinearShaftLine() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.X);
        wheel.setGeneratorActive(true);
        KineticNode shaft1 = place(1, 0, 0, KineticBlockType.SHAFT, Axis3D.X);
        KineticNode shaft2 = place(2, 0, 0, KineticBlockType.SHAFT, Axis3D.X);

        solver.solveAll(world);

        assertEquals(8f, wheel.speedRpm(), 0.01f);
        assertEquals(8f, shaft1.speedRpm(), 0.01f);
        assertEquals(8f, shaft2.speedRpm(), 0.01f);
        assertEquals(256f, shaft2.networkStressCapacity(), 0.01f);
        assertFalse(shaft2.isOverstressed());
    }

    @Test
    void smallCogwheelsReverseDirection() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        KineticNode cog1 = place(0, 1, 0, KineticBlockType.COGWHEEL, Axis3D.Y);
        KineticNode cog2 = place(1, 1, 0, KineticBlockType.COGWHEEL, Axis3D.Y);
        KineticNode cog3 = place(2, 1, 0, KineticBlockType.COGWHEEL, Axis3D.Y);

        solver.solveAll(world);

        assertEquals(8f, cog1.speedRpm(), 0.01f);
        assertEquals(-8f, cog2.speedRpm(), 0.01f);
        assertEquals(8f, cog3.speedRpm(), 0.01f);
    }

    @Test
    void largeToSmallCogwheelDoublesSpeedAndReverses() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        KineticNode largeCog = place(0, 1, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);
        // Diagonal in XZ plane
        KineticNode smallCog = place(1, 1, 1, KineticBlockType.COGWHEEL, Axis3D.Y);
        // Step up again: shaft to another large cog, diagonal to another small cog -> 32 RPM
        KineticNode largeCog2 = place(1, 2, 1, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);
        KineticNode smallCog2 = place(2, 2, 2, KineticBlockType.COGWHEEL, Axis3D.Y);

        solver.solveAll(world);

        assertEquals(8f, largeCog.speedRpm(), 0.01f);
        assertEquals(-16f, smallCog.speedRpm(), 0.01f);
        assertEquals(-16f, largeCog2.speedRpm(), 0.01f);
        assertEquals(32f, smallCog2.speedRpm(), 0.01f);
    }

    @Test
    void largeCogwheelsAtNinetyDegreesTransferAxis() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        KineticNode largeY = place(0, 1, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);
        // Offset (+1 along X (other axis), +1 along Y (this axis), 0 along Z)
        KineticNode largeX = place(1, 2, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.X);
        KineticNode shaftX = place(2, 2, 0, KineticBlockType.SHAFT, Axis3D.X);

        solver.solveAll(world);

        assertEquals(8f, Math.abs(largeX.speedRpm()), 0.01f);
        assertEquals(largeX.speedRpm(), shaftX.speedRpm(), 0.01f);
        assertEquals(largeY.networkId(), shaftX.networkId());
    }

    @Test
    void gearboxTurnsNinetyDegreesAndReversesOppositeFace() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.X);
        wheel.setGeneratorActive(true);
        KineticNode gearbox = place(1, 0, 0, KineticBlockType.GEARBOX, Axis3D.Y);
        KineticNode eastShaft = place(2, 0, 0, KineticBlockType.SHAFT, Axis3D.X);
        KineticNode southShaft = place(1, 0, 1, KineticBlockType.SHAFT, Axis3D.Z);

        solver.solveAll(world);

        // Opposite face across gearbox reverses direction
        assertEquals(-8f, eastShaft.speedRpm(), 0.01f);
        // 90-degree face rotates smoothly
        assertEquals(8f, Math.abs(southShaft.speedRpm()), 0.01f);
        assertEquals(gearbox.networkId(), southShaft.networkId());
    }

    @Test
    void clutchDisconnectsDownstreamWhenRedstonePowered() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.X);
        wheel.setGeneratorActive(true);
        KineticNode clutch = place(1, 0, 0, KineticBlockType.CLUTCH, Axis3D.X);
        KineticNode downstream = place(2, 0, 0, KineticBlockType.SHAFT, Axis3D.X);

        // Unpowered -> transmits
        solver.solveAll(world);
        assertEquals(8f, downstream.speedRpm(), 0.01f);

        // Powered -> stops downstream while wheel keeps spinning
        clutch.setRedstonePowered(true);
        solver.solveAll(world);
        assertEquals(8f, wheel.speedRpm(), 0.01f);
        assertEquals(0f, clutch.speedRpm(), 0.01f);
        assertEquals(0f, downstream.speedRpm(), 0.01f);
    }

    @Test
    void gearshiftReversesRotationWhenRedstonePowered() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.X);
        wheel.setGeneratorActive(true);
        KineticNode gearshift = place(1, 0, 0, KineticBlockType.GEARSHIFT, Axis3D.X);
        KineticNode downstream = place(2, 0, 0, KineticBlockType.SHAFT, Axis3D.X);

        solver.solveAll(world);
        assertEquals(8f, downstream.speedRpm(), 0.01f);

        gearshift.setRedstonePowered(true);
        solver.solveAll(world);
        assertEquals(-8f, downstream.speedRpm(), 0.01f);
    }

    @Test
    void overstressStopsNetworkWhenDemandExceedsCapacity() {
        // 1 Water Wheel = 256 SU at 8 RPM
        // Gear up 8 -> 16 -> 32 -> 64 -> 128 RPM, put a Millstone (4 SU/RPM * 128 = 512 SU > 256 SU!)
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        place(0, 1, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // 8
        place(1, 1, 1, KineticBlockType.COGWHEEL, Axis3D.Y);       // -16
        place(1, 2, 1, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // -16
        place(2, 2, 2, KineticBlockType.COGWHEEL, Axis3D.Y);       // 32
        place(2, 3, 2, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // 32
        place(3, 3, 3, KineticBlockType.COGWHEEL, Axis3D.Y);       // -64
        place(3, 4, 3, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // -64
        KineticNode fastCog = place(4, 4, 4, KineticBlockType.COGWHEEL, Axis3D.Y); // 128
        KineticNode millstone = place(4, 5, 4, KineticBlockType.MILLSTONE, Axis3D.Y); // 128 * 4 = 512 SU

        KineticNetworkSolver.SolveResult result = solver.solveAll(world);

        assertTrue(millstone.isOverstressed());
        assertEquals(0f, millstone.speedRpm(), 0.01f);
        assertEquals(512f, millstone.networkStressUsed(), 0.01f);
        assertEquals(256f, millstone.networkStressCapacity(), 0.01f);
        assertFalse(result.overstressedNodes().isEmpty());

        // Add a second Water Wheel (+256 SU -> 512 SU total) -> no longer overstressed!
        KineticNode wheel2 = place(0, -1, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel2.setGeneratorActive(true);

        solver.solveAll(world);
        assertFalse(millstone.isOverstressed());
        assertEquals(128f, Math.abs(millstone.speedRpm()), 0.01f);
        assertEquals(512f, fastCog.networkStressCapacity(), 0.01f);
    }

    @Test
    void oddLoopOfSmallCogwheelsTriggersSpeedConflict() {
        // 3 small cogs cannot mesh in a closed loop without conflict; let's build a 2x2x2 shaft+cog mismatch loop:
        // (0,0,0) cog1 -- (1,0,0) cog2 (-1)
        //    |               |
        // (0,1,0) cog3 -- (1,1,0) cog4  <-- actually 2x2 is consistent; mismatch is shaft directly bridging reversed cogs via gearbox!
        // Build: cog1(0,0,0) Y -> cog2(1,0,0) Y (-1) -> gearbox(1,1,0) -> shaft -> back?
        // Even simpler: LargeCog(0,0,0) Y -> SmallCog(1,0,1) Y (-2x) -> Shaft(1,1,1) Y -> SmallCog(1,1,1) already has -2x
        // Put LargeCog(0,1,0) Y connected vertically to LargeCog(0,0,0) (+1x), AND connect to SmallCog(1,1,1) (-2x): consistent!
        // To force conflict: LargeCog(0,0,0) -> SmallCog(1,0,1) (-2x) -> LargeCog(2,0,2) (+4x? no, -2 * -0.5 = +1x)
        // Put SmallCog(0,0,0) -> SmallCog(1,0,0) (-1) -> LargeCog(1,1,0) (-1) -> SmallCog(0,1,1) (+2) -> SmallCog(0,1,0) (-2) -- connected via shaft to SmallCog(0,0,0) (+1)! CONFLICT!
        KineticNode wheel = place(0, -1, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        place(0, 0, 0, KineticBlockType.COGWHEEL, Axis3D.Y);
        place(1, 0, 0, KineticBlockType.COGWHEEL, Axis3D.Y);
        place(1, 1, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);
        place(0, 1, 1, KineticBlockType.COGWHEEL, Axis3D.Y);
        KineticNode conflictCog = place(0, 1, 0, KineticBlockType.COGWHEEL, Axis3D.Y);

        KineticNetworkSolver.SolveResult result = solver.solveAll(world);

        assertTrue(conflictCog.hasSpeedConflict());
        assertEquals(0f, conflictCog.speedRpm(), 0.01f);
        assertFalse(result.conflictNodes().isEmpty());
    }
}
