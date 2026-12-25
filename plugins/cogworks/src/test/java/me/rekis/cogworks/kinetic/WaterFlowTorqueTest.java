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
}
