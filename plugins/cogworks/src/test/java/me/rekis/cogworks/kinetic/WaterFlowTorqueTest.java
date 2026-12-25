package me.rekis.cogworks.kinetic;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WaterFlowTorqueTest {

    @Test
    void fallingWaterOnOppositeSidesReversesWheelDirection() {
        // Vertical wheel on Axis X: falling water (fy = -1) on South (+Z) vs North (-Z)
        int southFall = WaterFlowTorque.computeWheelDirection(
                Axis3D.X,
                List.of(new WaterFlowTorque.FlowSample(0, 0, 1, 0, -1, 0))
        );
        int northFall = WaterFlowTorque.computeWheelDirection(
                Axis3D.X,
                List.of(new WaterFlowTorque.FlowSample(0, 0, -1, 0, -1, 0))
        );

        assertEquals(1, southFall);
        assertEquals(-1, northFall);
    }

    @Test
    void horizontalFlowAcrossTopVsBottomReversesWheelDirection() {
        int topSouthFlow = WaterFlowTorque.computeWheelDirection(
                Axis3D.X,
                List.of(new WaterFlowTorque.FlowSample(0, 1, 0, 0, 0, 1))
        );
        int bottomSouthFlow = WaterFlowTorque.computeWheelDirection(
                Axis3D.X,
                List.of(new WaterFlowTorque.FlowSample(0, -1, 0, 0, 0, 1))
        );

        assertEquals(1, topSouthFlow);
        assertEquals(-1, bottomSouthFlow);
    }

    @Test
    void horizontalWheelOnAxisYFollowsEastWestCurrent() {
        int eastFlowSouth = WaterFlowTorque.computeWheelDirection(
                Axis3D.Y,
                List.of(new WaterFlowTorque.FlowSample(0, 0, 1, 1, 0, 0))
        );
        int westFlowSouth = WaterFlowTorque.computeWheelDirection(
                Axis3D.Y,
                List.of(new WaterFlowTorque.FlowSample(0, 0, 1, -1, 0, 0))
        );

        assertEquals(1, eastFlowSouth);
        assertEquals(-1, westFlowSouth);
    }

    @Test
    void symmetricOpposingWaterCancelsToZero() {
        int balanced = WaterFlowTorque.computeWheelDirection(
                Axis3D.X,
                List.of(
                        new WaterFlowTorque.FlowSample(0, 0, 1, 0, -1, 0),
                        new WaterFlowTorque.FlowSample(0, 0, -1, 0, -1, 0)
                )
        );
        assertEquals(0, balanced);
    }

    @Test
    void direct3x1ChannelWithWheelInMiddleSpinsMatchingFlowDirection() {
        // 3x1 water channel along X: water source on -X (height 8), wheel in middle, open/lower on +X (height 0)
        // Collinear r=(-1,0,0) and f=(+1,0,0) gives r x f = 0, so direct-channel fallback drives the wheel
        List<WaterFlowTorque.FlowSample> collinearSample = List.of(
                new WaterFlowTorque.FlowSample(-1, 0, 0, 0.5, 0, 0)
        );

        assertEquals(1, WaterFlowTorque.computeWheelDirection(Axis3D.Z, collinearSample, 8, 0, 0, 0));
        assertEquals(-1, WaterFlowTorque.computeWheelDirection(Axis3D.Z, collinearSample, 0, 8, 0, 0));
        assertEquals(1, WaterFlowTorque.computeWheelDirection(Axis3D.Y, collinearSample, 8, 0, 0, 0));

        // 3x1 channel along Z with X-axis wheel
        assertEquals(-1, WaterFlowTorque.computeWheelDirection(Axis3D.X, List.of(), 0, 0, 8, 0));
        assertEquals(1, WaterFlowTorque.computeWheelDirection(Axis3D.X, List.of(), 0, 0, 0, 8));

        // Still 3x1 pool (equal water height on both sides) must remain 0
        assertEquals(0, WaterFlowTorque.computeWheelDirection(Axis3D.Z, List.of(), 8, 8, 0, 0));
    }
}
