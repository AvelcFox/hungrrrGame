package com.avelc.cgc.shared.models;

import java.io.Serializable;
import java.util.Objects;

public class Vector3d implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final Vector3d ZERO = new Vector3d(0, 0, 0);

    private final double x;
    private final double y;
    private final double z;

    public Vector3d(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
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

    public Vector3d add(double dx, double dy, double dz) {
        return new Vector3d(x + dx, y + dy, z + dz);
    }

    public Vector3d add(Vector3d other) {
        return add(other.x, other.y, other.z);
    }

    public Vector3d subtract(Vector3d other) {
        return new Vector3d(x - other.x, y - other.y, z - other.z);
    }

    public Vector3d multiply(double factor) {
        return new Vector3d(x * factor, y * factor, z * factor);
    }

    public double distance(Vector3d other) {
        return Math.sqrt(distanceSquared(other));
    }

    public double distanceSquared(Vector3d other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double dz = this.z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    public Vector3d normalize() {
        double len = length();
        if (len == 0) return ZERO;
        return new Vector3d(x / len, y / len, z / len);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Vector3d vector3d = (Vector3d) o;
        return Double.compare(vector3d.x, x) == 0 &&
                Double.compare(vector3d.y, y) == 0 &&
                Double.compare(vector3d.z, z) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z);
    }

    @Override
    public String toString() {
        return "Vector3d{" + "x=" + x + ", y=" + y + ", z=" + z + '}';
    }
}
