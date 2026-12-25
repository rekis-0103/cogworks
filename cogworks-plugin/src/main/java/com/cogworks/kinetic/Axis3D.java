package com.cogworks.kinetic;

/**
 * 3D principal axis matching Minecraft's X, Y, Z axes.
 */
public enum Axis3D {
    X(1, 0, 0),
    Y(0, 1, 0),
    Z(0, 0, 1);

    private final int dx;
    private final int dy;
    private final int dz;

    Axis3D(int dx, int dy, int dz) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    public int dz() {
        return dz;
    }

    public Direction3D positiveDirection() {
        return switch (this) {
            case X -> Direction3D.EAST;
            case Y -> Direction3D.UP;
            case Z -> Direction3D.SOUTH;
        };
    }

    public Direction3D negativeDirection() {
        return switch (this) {
            case X -> Direction3D.WEST;
            case Y -> Direction3D.DOWN;
            case Z -> Direction3D.NORTH;
        };
    }

    public int component(int x, int y, int z) {
        return switch (this) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
    }
}
