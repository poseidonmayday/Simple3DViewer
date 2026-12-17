package com.cgvsu.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VectorTest {

    private static final float EPS = 1e-6f;

    // Vector2f

    @Test
    void vector2Arithmetic() {
        Vector2f a = new Vector2f(2, 3);
        Vector2f b = new Vector2f(4, 5);

        assertVector2(6, 8, a.add(b));
        assertVector2(-2, -2, a.sub(b));
        assertVector2(4, 6, a.scale(2));

        assertVector2(2, 3, a);
        assertVector2(4, 5, b);
    }

    @Test
    void vector2Dot() {
        Vector2f a = new Vector2f(2, 3);
        Vector2f b = new Vector2f(4, 5);

        assertEquals(23, a.dot(b), EPS);
    }

    @Test
    void vector2Length() {
        Vector2f a = new Vector2f(3, 4);

        assertEquals(5, a.length(), EPS);
    }

    @Test
    void vector2Normalize() {
        Vector2f a = new Vector2f(3, 4);
        Vector2f result = a.normalize();

        assertVector2(0.6f, 0.8f, result);
        assertEquals(1, result.length(), EPS);
    }

    @Test
    void vector2ZeroNormalize() {
        assertThrows(ArithmeticException.class,
                () -> new Vector2f().normalize());
    }

    // Vector3f

    @Test
    void vector3Arithmetic() {
        Vector3f a = new Vector3f(1, 2, 3);
        Vector3f b = new Vector3f(4, 5, 6);

        assertVector3(5, 7, 9, a.add(b));
        assertVector3(-3, -3, -3, a.sub(b));
        assertVector3(2, 4, 6, a.scale(2));

        assertVector3(1, 2, 3, a);
        assertVector3(4, 5, 6, b);
    }

    @Test
    void vector3Dot() {
        Vector3f a = new Vector3f(1, 2, 3);
        Vector3f b = new Vector3f(4, 5, 6);

        assertEquals(32, a.dot(b), EPS);
    }

    @Test
    void vector3Cross() {
        Vector3f a = new Vector3f(1, 2, 3);
        Vector3f b = new Vector3f(4, 5, 6);

        Vector3f result = a.cross(b);

        assertVector3(-3, 6, -3, result);

        assertEquals(0, result.dot(a), EPS);
        assertEquals(0, result.dot(b), EPS);
    }

    @Test
    void vector3Length() {
        Vector3f a = new Vector3f(2, 3, 6);

        assertEquals(7, a.length(), EPS);
    }

    @Test
    void vector3Normalize() {
        Vector3f a = new Vector3f(0, 3, 4);
        Vector3f result = a.normalize();

        assertVector3(0, 0.6f, 0.8f, result);
        assertEquals(1, result.length(), EPS);
    }

    @Test
    void vector3ZeroNormalize() {
        assertThrows(ArithmeticException.class,
                () -> new Vector3f().normalize());
    }

    @Test
    void vector3Equals() {
        Vector3f a = new Vector3f(1, 2, 3);
        Vector3f b = new Vector3f(1, 2, 3);
        Vector3f c = new Vector3f(1, 2, 4);

        assertTrue(a.equals(b));
        assertFalse(a.equals(c));
        assertFalse(a.equals(null));
    }

    // Vector4f

    @Test
    void vector4Arithmetic() {
        Vector4f a = new Vector4f(1, 2, 3, 4);
        Vector4f b = new Vector4f(4, 3, 2, 1);

        assertVector4(5, 5, 5, 5, a.add(b));
        assertVector4(-3, -1, 1, 3, a.sub(b));
        assertVector4(2, 4, 6, 8, a.scale(2));

        assertVector4(1, 2, 3, 4, a);
        assertVector4(4, 3, 2, 1, b);
    }

    @Test
    void vector4Dot() {
        Vector4f a = new Vector4f(1, 2, 3, 4);
        Vector4f b = new Vector4f(4, 3, 2, 1);

        assertEquals(20, a.dot(b), EPS);
    }

    @Test
    void vector4ToVector3() {
        Vector4f a = new Vector4f(4, 6, 8, 2);

        assertVector3(2, 3, 4, a.toVector3f());

        Vector3f b = new Vector3f(2, 3, 4);

        assertVector4(2, 3, 4, 1, new Vector4f(b, 1));
    }

    @Test
    void vector4DivisionByZero() {
        Vector4f a = new Vector4f(1, 2, 3, 0);

        assertThrows(ArithmeticException.class,
                a::toVector3f);
    }

    // Вспомогательные методы проверки координат

    private void assertVector2(float x, float y,
                               Vector2f actual) {
        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
    }

    private void assertVector3(float x, float y, float z,
                               Vector3f actual) {
        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
        assertEquals(z, actual.z, EPS);
    }

    private void assertVector4(float x, float y, float z,
                               float w, Vector4f actual) {
        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
        assertEquals(z, actual.z, EPS);
        assertEquals(w, actual.w, EPS);
    }
}