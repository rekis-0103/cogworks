package me.rekis.cogworks.kinetic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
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
    void waterWheelDrivesShaftAndPressWithExactRationalRpm() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.X);
        wheel.setGeneratorActive(true);
        KineticNode shaft = place(1, 0, 0, KineticBlockType.SHAFT, Axis3D.X);
        KineticNode press = place(2, 0, 0, KineticBlockType.MECHANICAL_PRESS, Axis3D.X);

        solver.solveAll(world);

        assertEquals(Rational.of(8), wheel.speedRpm());
        assertEquals(Rational.of(8), shaft.speedRpm());
        assertEquals(Rational.of(8), press.speedRpm());
        assertEquals(NetworkStatus.OK, press.status());
        assertEquals(Rational.of(64), press.networkStressUsed());      // 8 RPM * 8 SU/RPM
        assertEquals(Rational.of(256), press.networkStressCapacity()); // 8 RPM * 32 SU/RPM
    }

    @Test
    void chainedLargeAndSmallCogsStepUpExactly() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        place(0, 1, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);
        KineticNode small1 = place(1, 1, 1, KineticBlockType.COGWHEEL, Axis3D.Y);
        place(1, 2, 1, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);
        KineticNode small2 = place(2, 2, 2, KineticBlockType.COGWHEEL, Axis3D.Y);

        solver.solveAll(world);

        assertEquals(Rational.of(-16), small1.speedRpm());
        assertEquals(Rational.of(32), small2.speedRpm());
    }

    @Test
    void clutchSplitsAndGearshiftReverses() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.X);
        wheel.setGeneratorActive(true);
        KineticNode gearshift = place(1, 0, 0, KineticBlockType.GEARSHIFT, Axis3D.X);
        KineticNode clutch = place(2, 0, 0, KineticBlockType.CLUTCH, Axis3D.X);
        KineticNode end = place(3, 0, 0, KineticBlockType.SHAFT, Axis3D.X);

        gearshift.setRedstonePowered(true);
        solver.solveAll(world);
        assertEquals(Rational.of(-8), end.speedRpm());

        clutch.setRedstonePowered(true);
        solver.solveSubgraph(KineticNetworkSolver.affectedNeighborhood(clutch.pos()), world, pos -> true);
        assertEquals(Rational.of(8), wheel.speedRpm());
        assertEquals(Rational.ZERO, end.speedRpm());
        assertEquals(NetworkStatus.IDLE, end.status());
    }

    @Test
    void overstressHaltsSafelyAndRecoversWhenCapacityAdded() {
        KineticNode wheel = place(0, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        place(0, 1, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // 8
        place(1, 1, 1, KineticBlockType.COGWHEEL, Axis3D.Y);       // -16
        place(1, 2, 1, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // -16
        place(2, 2, 2, KineticBlockType.COGWHEEL, Axis3D.Y);       // 32
        place(2, 3, 2, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // 32
        place(3, 3, 3, KineticBlockType.COGWHEEL, Axis3D.Y);       // -64
        place(3, 4, 3, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y); // -64
        place(4, 4, 4, KineticBlockType.COGWHEEL, Axis3D.Y);       // 128
        KineticNode mill = place(4, 5, 4, KineticBlockType.MILLSTONE, Axis3D.Y); // 128 * 4 = 512 SU > 256 SU

        solver.solveAll(world);
        assertTrue(mill.isOverstressed());
        assertEquals(Rational.ZERO, mill.speedRpm());
        assertEquals(Rational.of(512), mill.networkStressUsed());

        KineticNode wheel2 = place(0, -1, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel2.setGeneratorActive(true);
        solver.solveSubgraph(List.of(wheel2.pos()), world, pos -> true);

        assertFalse(mill.isOverstressed());
        assertEquals(Rational.of(128), mill.speedRpm().abs());
    }

    @Test
    void speedConflictShutsDownSafelyWithOriginDiagnosticWithoutDestroyingNodes() {
        KineticNode wheel = place(0, -1, 0, KineticBlockType.WATER_WHEEL, Axis3D.Y);
        wheel.setGeneratorActive(true);
        place(0, 0, 0, KineticBlockType.COGWHEEL, Axis3D.Y);
        place(1, 0, 0, KineticBlockType.COGWHEEL, Axis3D.Y);
        place(1, 1, 0, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);
        place(0, 1, 1, KineticBlockType.COGWHEEL, Axis3D.Y);
        KineticNode loopNode = place(0, 1, 0, KineticBlockType.COGWHEEL, Axis3D.Y);

        KineticNetworkSolver.SolveResult res = solver.solveAll(world);

        assertEquals(NetworkStatus.SPEED_CONFLICT, loopNode.status());
        assertEquals(Rational.ZERO, loopNode.speedRpm());
        assertFalse(res.conflictOrigins().isEmpty());
        assertNotNull(loopNode.conflictReason());
        // Node must still exist in world map (never auto-destroyed!)
        assertTrue(world.containsKey(loopNode.pos()));
    }

    @Test
    void unloadedChunkBoundaryMarksBoundaryWithoutForceLoading() {
        KineticNode wheel = place(15, 0, 0, KineticBlockType.WATER_WHEEL, Axis3D.X); // chunk 0
        wheel.setGeneratorActive(true);
        KineticNode remoteShaft = place(16, 0, 0, KineticBlockType.SHAFT, Axis3D.X); // chunk 1 (unloaded!)

        KineticNetworkSolver.SolveResult res = solver.solveAll(world, pos -> pos.chunkX() == 0);

        assertTrue(wheel.hasUnloadedBoundary());
        assertEquals(Rational.of(8), wheel.speedRpm());
        assertEquals(Rational.ZERO, remoteShaft.speedRpm());
        assertTrue(res.boundaryNodes().contains(wheel.pos()));
    }

    @Test
    void encasedChainDriveAndRotationSpeedControllerPropagateExactRatios() {
        KineticNode steam = place(0, 0, 0, KineticBlockType.STEAM_ENGINE, Axis3D.X);
        steam.setGeneratorActive(true); // 64 RPM, 2048 SU
        place(1, 0, 0, KineticBlockType.ENCASED_CHAIN_DRIVE, Axis3D.X);
        KineticNode chain2 = place(1, 0, 1, KineticBlockType.ENCASED_CHAIN_DRIVE, Axis3D.X);
        KineticNode rsc = place(2, 0, 1, KineticBlockType.ROTATION_SPEED_CONTROLLER, Axis3D.X);
        rsc.setConfiguredRpm(Rational.TWO); // 2x multiplier
        KineticNode topCog = place(2, 1, 1, KineticBlockType.LARGE_COGWHEEL, Axis3D.Y);

        solver.solveAll(world);

        assertEquals(Rational.of(64), chain2.speedRpm());
        assertEquals(Rational.of(128), topCog.speedRpm());
        assertEquals(NetworkStatus.OK, topCog.status());
    }
}
