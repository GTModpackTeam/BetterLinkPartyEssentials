package com.github.gtexpert.blpe.teleport;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

/**
 * Immutable teleport destination: dimension, coordinates and view angles.
 */
public final class TeleportPoint {

    public static final int MAX_HORIZONTAL_COORDINATE = 30_000_000;

    private final int dimension;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;

    public TeleportPoint(int dimension, double x, double y, double z, float yaw, float pitch) {
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static TeleportPoint fromPlayer(EntityPlayerMP player) {
        int dimension = player.dimension;
        return new TeleportPoint(dimension, player.posX, player.posY, player.posZ,
                player.rotationYaw, player.rotationPitch);
    }

    public int getDimension() {
        return dimension;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public boolean isValid() {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) &&
                Float.isFinite(yaw) && Float.isFinite(pitch) &&
                Math.abs(x) <= MAX_HORIZONTAL_COORDINATE &&
                Math.abs(z) <= MAX_HORIZONTAL_COORDINATE;
    }

    public TeleportPoint withCoordinates(double newX, double newY, double newZ) {
        return new TeleportPoint(dimension, newX, newY, newZ, yaw, pitch);
    }

    public TeleportPoint withCenterHorizontal() {
        return new TeleportPoint(dimension, Math.floor(x) + 0.5D, y, Math.floor(z) + 0.5D, yaw, pitch);
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Dim", dimension);
        tag.setDouble("X", x);
        tag.setDouble("Y", y);
        tag.setDouble("Z", z);
        tag.setFloat("Yaw", yaw);
        tag.setFloat("Pitch", pitch);
        return tag;
    }

    @Nullable
    public static TeleportPoint readFromNBT(NBTTagCompound tag) {
        if (tag == null) return null;
        if (!tag.hasKey("Dim", Constants.NBT.TAG_ANY_NUMERIC) ||
                !tag.hasKey("X", Constants.NBT.TAG_ANY_NUMERIC) ||
                !tag.hasKey("Y", Constants.NBT.TAG_ANY_NUMERIC) ||
                !tag.hasKey("Z", Constants.NBT.TAG_ANY_NUMERIC)) {
            return null;
        }
        int dimension = tag.getInteger("Dim");
        double x = tag.getDouble("X");
        double y = tag.getDouble("Y");
        double z = tag.getDouble("Z");
        float yaw = tag.hasKey("Yaw", Constants.NBT.TAG_ANY_NUMERIC) ? tag.getFloat("Yaw") : 0.0F;
        float pitch = tag.hasKey("Pitch", Constants.NBT.TAG_ANY_NUMERIC) ? tag.getFloat("Pitch") : 0.0F;
        TeleportPoint point = new TeleportPoint(dimension, x, y, z, yaw, pitch);
        return point.isValid() ? point : null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TeleportPoint)) return false;
        TeleportPoint that = (TeleportPoint) o;
        return dimension == that.dimension &&
                Double.compare(that.x, x) == 0 &&
                Double.compare(that.y, y) == 0 &&
                Double.compare(that.z, z) == 0 &&
                Float.compare(that.yaw, yaw) == 0 &&
                Float.compare(that.pitch, pitch) == 0;
    }

    @Override
    public int hashCode() {
        int result = dimension;
        result = 31 * result + Double.hashCode(x);
        result = 31 * result + Double.hashCode(y);
        result = 31 * result + Double.hashCode(z);
        result = 31 * result + Float.hashCode(yaw);
        result = 31 * result + Float.hashCode(pitch);
        return result;
    }

    @Override
    public String toString() {
        return "TeleportPoint{dim=" + dimension + ", x=" + x + ", y=" + y + ", z=" + z +
                ", yaw=" + yaw + ", pitch=" + pitch + '}';
    }
}
