package com.cgvsu.math;

public class Vector4f {
    public float x, y, z, w;

    public Vector4f(float x, float y, float z, float w) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.w = w;
    }

    public Vector4f() {
        this(0, 0, 0, 0);
    }

    public Vector4f(Vector3f vector, float w) {
        this(vector.x, vector.y, vector.z, w);
    }

    public Vector4f add(Vector4f other) {
        return new Vector4f(
                x + other.x,
                y + other.y,
                z + other.z,
                w + other.w
        );
    }

    public Vector4f sub(Vector4f other) {
        return new Vector4f(
                x - other.x,
                y - other.y,
                z - other.z,
                w - other.w
        );
    }

    public Vector4f scale(float value) {
        return new Vector4f(
                x * value,
                y * value,
                z * value,
                w * value
        );
    }

    public float dot(Vector4f other) {
        return x * other.x
                + y * other.y
                + z * other.z
                + w * other.w;
    }

    public Vector3f toVector3f() {
        if (w == 0) {
            throw new ArithmeticException("Division by zero");
        }

        return new Vector3f(x / w, y / w, z / w);
    }
}