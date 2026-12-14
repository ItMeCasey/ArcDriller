package com.itmecasey.arcdriller.beam;

/** A point or direction for the beam math, free of Minecraft classes. */
public record Vec(double x, double y, double z) {
    public Vec add(Vec o) {
        return new Vec(x + o.x, y + o.y, z + o.z);
    }

    public Vec sub(Vec o) {
        return new Vec(x - o.x, y - o.y, z - o.z);
    }

    public Vec scale(double s) {
        return new Vec(x * s, y * s, z * s);
    }

    public Vec lerp(Vec o, double t) {
        return add(o.sub(this).scale(t));
    }

    public Vec cross(Vec o) {
        return new Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
    }

    public double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** A unit vector the same way; straight up for a zero vector. */
    public Vec normalize() {
        double length = length();
        return length < 1.0e-9 ? new Vec(0, 1, 0) : scale(1.0 / length);
    }
}
