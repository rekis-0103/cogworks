package com.cogworks.kinetic;

/**
 * Cardinal 3D directions aligned with Minecraft block faces.
 */
public enum Direction3D {
    NORTH(0, 0, -1, Axis3D.Z, -1),
    SOUTH(0, 0, 1, Axis3D.Z, 1),
    EAST(1, 0, 0, Axis3D.X, 1),
    WEST(-1, 0, 0, Axis3D.X, -1),
    UP(0, 1, 0, Axis3D.Y, 1),
    DOWN(0, -1, 0, Axis3D.Y, -1);

    private final int dx;
    private final int dy;
    private final int dz;
    private final Axis3D axis;
    private final int sign;

    Direction3D(int dx, int dy, int dz, Axis3D axis, int sign) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.axis = axis;
        this.sign = sign;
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

    public Axis3D axis() {
        return axis;
    }

    public int sign() {
        return sign;
    }

    public Direction3D opposite() {
        return switch (this) {
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case EAST -> WEST;
            case WEST -> EAST;
            case UP -> DOWN;
            case DOWN -> UP;
        };
    }
}
