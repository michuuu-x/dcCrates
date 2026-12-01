package pl.dcplugins.crates.model;

import java.util.Objects;

public class CrateLocation {

    private final String world;
    private final int x;
    private final int y;
    private final int z;
    private final String crateId;

    public CrateLocation(String world, int x, int y, int z, String crateId) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.crateId = crateId;
    }

    public String getWorld() {
        return world;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public String getCrateId() {
        return crateId;
    }

    public String key() {
        return world + ":" + x + ":" + y + ":" + z;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CrateLocation that)) return false;
        return x == that.x && y == that.y && z == that.z && Objects.equals(world, that.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(world, x, y, z);
    }
}
