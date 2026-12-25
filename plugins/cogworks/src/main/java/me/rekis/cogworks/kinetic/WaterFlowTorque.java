package me.rekis.cogworks.kinetic;

import java.util.List;

/**
 * Pure-Java 3D torque calculator for Water Wheels and Large Water Wheels.
 * Uses cross product (r x v) projected onto the wheel's rotation axis so the wheel
 * spins in the exact physical direction of adjacent flowing/falling water.
 */
public final class WaterFlowTorque {

    private static final double EPSILON = 1e-4;

    public record FlowSample(int rx, int ry, int rz, double fx, double fy, double fz) {}

    private WaterFlowTorque() {}

    /**
     * Computes torque component (r x f) · axis matching Minecraft's right-hand rotation rule.
     */
    public static double torqueComponent(Axis3D axis, int rx, int ry, int rz, double fx, double fy, double fz) {
        return switch (axis) {
            case X -> ry * fz - rz * fy;
            case Y -> rz * fx - rx * fz;
            case Z -> rx * fy - ry * fx;
        };
    }

    /**
     * Returns +1 for positive rotation, -1 for negative rotation, or 0 if net flow cancels / is still.
     */
    public static int computeWheelDirection(Axis3D axis, List<FlowSample> samples) {
        return computeWheelDirection(axis, samples, 0, 0, 0, 0);
    }

    /**
     * Computes wheel rotation direction using tangential 3D cross-product torque (r x f) · axis first,
     * and falls back to direct-channel head pressure difference across the wheel's in-plane axes
     * (e.g., a 3x1 water channel with the Water Wheel placed directly in the middle).
     */
    public static int computeWheelDirection(
            Axis3D axis,
            List<FlowSample> samples,
            int hNegX,
            int hPosX,
            int hNegZ,
            int hPosZ
    ) {
        if (samples != null && !samples.isEmpty()) {
            double totalTorque = 0.0;
            for (FlowSample s : samples) {
                totalTorque += torqueComponent(axis, s.rx(), s.ry(), s.rz(), s.fx(), s.fy(), s.fz());
            }
            if (totalTorque > EPSILON) return 1;
            if (totalTorque < -EPSILON) return -1;
        }

        // Direct-channel fallback when water pushes straight across the wheel (r || f)
        int diffX = hNegX - hPosX;
        int diffZ = hNegZ - hPosZ;
        return switch (axis) {
            case Z -> Integer.compare(diffX, 0);
            case X -> Integer.compare(0, diffZ);
            case Y -> diffX != 0 ? Integer.compare(diffX, 0) : Integer.compare(0, diffZ);
        };
    }
}
