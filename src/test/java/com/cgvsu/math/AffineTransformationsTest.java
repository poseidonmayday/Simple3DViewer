package com.cgvsu.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AffineTransformationsTest {

    private static final float EPS = 1e-5f;
    private static final float ANGLE_90 = (float) (Math.PI / 2);

    @Test
    void scaling() {
        Matrix4f matrix = AffineTransformations.scale(2, 3, 1);

        Vector4f vertex = new Vector4f(2, 1, 4, 1);
        Vector4f result = matrix.multiply(vertex);

        assertVector(4, 3, 4, 1, result);
    }

    @Test
    void translation() {
        Matrix4f matrix = AffineTransformations.translate(5, -2, 3);

        Vector4f vertex = new Vector4f(2, 1, 4, 1);
        Vector4f result = matrix.multiply(vertex);

        assertVector(7, -1, 7, 1, result);
    }

    @Test
    void rotationX() {
        Matrix4f matrix = AffineTransformations.rotateX(ANGLE_90);

        Vector4f vertex = new Vector4f(2, 3, 4, 1);
        Vector4f result = matrix.multiply(vertex);

        assertVector(2, -4, 3, 1, result);
    }

    @Test
    void rotationY() {
        Matrix4f matrix = AffineTransformations.rotateY(ANGLE_90);

        Vector4f vertex = new Vector4f(2, 3, 4, 1);
        Vector4f result = matrix.multiply(vertex);

        assertVector(4, 3, -2, 1, result);
    }

    @Test
    void rotationZ() {
        Matrix4f matrix = AffineTransformations.rotateZ(ANGLE_90);

        Vector4f vertex = new Vector4f(2, 3, 4, 1);
        Vector4f result = matrix.multiply(vertex);

        assertVector(-3, 2, 4, 1, result);
    }

    @Test
    void translationDoesNotAffectDirection() {
        Matrix4f matrix = AffineTransformations.translate(5, -2, 3);

        Vector4f direction = new Vector4f(2, 1, 4, 0);
        Vector4f result = matrix.multiply(direction);

        assertVector(2, 1, 4, 0, result);
    }

    @Test
    void identityTransformation() {
        Matrix4f matrix = AffineTransformations.compose(
                new Vector3f(1, 1, 1),
                new Vector3f(0, 0, 0),
                new Vector3f(0, 0, 0)
        );

        Vector4f vertex = new Vector4f(2, 3, 4, 1);
        Vector4f result = matrix.multiply(vertex);

        assertVector(2, 3, 4, 1, result);
    }

    @Test
    void combinedTransformation() {
        Matrix4f matrix = AffineTransformations.compose(
                new Vector3f(2, 3, 4),
                new Vector3f(ANGLE_90, ANGLE_90, ANGLE_90),
                new Vector3f(5, -2, 3)
        );

        Vector4f vertex = new Vector4f(1, 2, 3, 1);
        Vector4f result = matrix.multiply(vertex);

        assertVector(17, 4, 1, 1, result);
    }

    private void assertVector(
            float x, float y, float z, float w,
            Vector4f actual) {

        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
        assertEquals(z, actual.z, EPS);
        assertEquals(w, actual.w, EPS);
    }
}