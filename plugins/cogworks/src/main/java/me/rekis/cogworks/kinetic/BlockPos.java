package me.rekis.cogworks.kinetic;

/**
 * Immutable 3D block coordinate key with chunk coordinate helpers.
 */
public record BlockPos(int x, int y, int z) {

    public int chunkX() {
        return x >> 4;
    }

    public int chunkZ() {
        return z >> 4;
    }

    public BlockPos offset(int dx, int dy, int dz) {
        return new BlockPos(x + dx, y + dy, z + dz);
    }

    public BlockPos offset(Direction3D dir) {
        return new BlockPos(x + dir.dx(), y + dir.dy(), z + dir.dz());
    }

    public BlockPos offset(Axis3D axis, int amount) {
        return new BlockPos(x + axis.dx() * amount, y + axis.dy() * amount, z + axis.dz() * amount);
    }

    public String toKey() {
        return x + "," + y + "," + z;
    }

    public static BlockPos fromKey(String key) {
        String[] parts = key.split(",");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid BlockPos key: " + key);
        }
        return new BlockPos(
                Integer.parseInt(parts[0].trim()),
                Integer.parseInt(parts[1].trim()),
                Integer.parseInt(parts[2].trim())
        );
    }
}
