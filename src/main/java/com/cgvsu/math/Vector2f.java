package com.cgvsu.math;

public class Vector2f {
    public float x, y;

    public Vector2f(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public Vector2f() {
        this(0, 0);
    }

    public Vector2f add(Vector2f other) {
        return new Vector2f(x + other.x, y + other.y);
    }

    public Vector2f sub(Vector2f other) {
        return new Vector2f(x - other.x, y - other.y);
    }

    public Vector2f scale(float value) {
        return new Vector2f(x * value, y * value);
    }

    public float dot(Vector2f other) {
        return x * other.x + y * other.y;
    }

    public float length() {
        return (float) Math.sqrt(dot(this));
    }

    public Vector2f normalize() {
        float len = length();

        if (len == 0) {
            throw new ArithmeticException("Zero vector");
        }

        return scale(1.0f / len);
    }
}