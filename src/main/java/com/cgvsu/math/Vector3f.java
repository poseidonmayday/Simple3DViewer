package com.cgvsu.math;

public class Vector3f {
    private static final float EPS = 1e-7f;

    public float x, y, z;

    public Vector3f(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vector3f() {
        this(0, 0, 0);
    }

    public Vector3f add(Vector3f other) {
        return new Vector3f(
                x + other.x,
                y + other.y,
                z + other.z
        );
    }

    public Vector3f sub(Vector3f other) {
        return new Vector3f(
                x - other.x,
                y - other.y,
                z - other.z
        );
    }

    public Vector3f scale(float value) {
        return new Vector3f(
                x * value,
                y * value,
                z * value
        );
    }

    public float dot(Vector3f other) {
        return x * other.x
                + y * other.y
                + z * other.z;
    }
    //векторное произведение
    public Vector3f cross(Vector3f other) {
        return new Vector3f(
                y * other.z - z * other.y,
                z * other.x - x * other.z,
                x * other.y - y * other.x
        );
    }

    public float length() {
        return (float) Math.sqrt(dot(this));
    }

    public Vector3f normalize() {
        float len = length();

        if (len == 0) {
            throw new ArithmeticException("Zero vector");
        }

        return scale(1.0f / len);
    }

    public boolean equals(Vector3f other) {
        return other != null
                && Math.abs(x - other.x) < EPS
                && Math.abs(y - other.y) < EPS
                && Math.abs(z - other.z) < EPS;
    }
}