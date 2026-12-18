package com.cgvsu.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatrixTest {

    private static final float EPS = 1e-6f;

    @Test
    void zeroMatrix() {
        Matrix4f matrix = new Matrix4f();

        assertMatrix(new float[][]{
                {0, 0, 0, 0},
                {0, 0, 0, 0},
                {0, 0, 0, 0},
                {0, 0, 0, 0}
        }, matrix);
    }

    @Test
    void identityMatrix() {
        Matrix4f matrix = Matrix4f.identity();

        assertMatrix(new float[][]{
                {1, 0, 0, 0},
                {0, 1, 0, 0},
                {0, 0, 1, 0},
                {0, 0, 0, 1}
        }, matrix);
    }

    @Test
    void constructorCopiesArray() {
        float[][] values = {
                {1, 2, 3, 4},
                {5, 6, 7, 8},
                {9, 10, 11, 12},
                {13, 14, 15, 16}
        };

        Matrix4f matrix = new Matrix4f(values);

        assertMatrix(values, matrix);

        values[0][0] = 100;

        assertEquals(1, matrix.get(0, 0), EPS);
    }

    @Test
    void invalidMatrixSize() {
        assertThrows(IllegalArgumentException.class,
                () -> new Matrix4f(new float[3][3]));

        assertThrows(IllegalArgumentException.class,
                () -> new Matrix4f(new float[4][3]));

        assertThrows(IllegalArgumentException.class,
                () -> new Matrix4f(null));
    }

    @Test
    void matrixMultiplication() {
        Matrix4f a = new Matrix4f(new float[][]{
                {1, 2, 3, 4},
                {5, 6, 7, 8},
                {9, 10, 11, 12},
                {13, 14, 15, 16}
        });

        Matrix4f b = new Matrix4f(new float[][]{
                {2, 1, 0, 1},
                {1, 2, 1, 0},
                {0, 1, 2, 1},
                {2, 0, 1, 2}
        });

        Matrix4f result = a.multiply(b);

        assertMatrix(new float[][]{
                {12, 8, 12, 12},
                {32, 24, 28, 28},
                {52, 40, 44, 44},
                {72, 56, 60, 60}
        }, result);

        assertMatrix(new float[][]{
                {1, 2, 3, 4},
                {5, 6, 7, 8},
                {9, 10, 11, 12},
                {13, 14, 15, 16}
        }, a);

        assertMatrix(new float[][]{
                {2, 1, 0, 1},
                {1, 2, 1, 0},
                {0, 1, 2, 1},
                {2, 0, 1, 2}
        }, b);
    }

    @Test
    void multiplyByIdentity() {
        float[][] values = {
                {1, 2, 3, 4},
                {5, 6, 7, 8},
                {9, 10, 11, 12},
                {13, 14, 15, 16}
        };

        Matrix4f a = new Matrix4f(values);
        Matrix4f identity = Matrix4f.identity();

        assertMatrix(values, a.multiply(identity));
        assertMatrix(values, identity.multiply(a));
    }

    @Test
    void matrixVectorMultiplication() {
        Matrix4f matrix = new Matrix4f(new float[][]{
                {1, 2, 3, 4},
                {5, 6, 7, 8},
                {9, 10, 11, 12},
                {13, 14, 15, 16}
        });

        Vector4f vector = new Vector4f(2, 3, 4, 1);

        Vector4f result = matrix.multiply(vector);

        assertVector(24, 64, 104, 144, result);

        assertVector(2, 3, 4, 1, vector);
    }

    @Test
    void transposeMatrix() {
        Matrix4f matrix = new Matrix4f(new float[][]{
                {1, 2, 3, 4},
                {5, 6, 7, 8},
                {9, 10, 11, 12},
                {13, 14, 15, 16}
        });

        Matrix4f result = matrix.transpose();

        assertMatrix(new float[][]{
                {1, 5, 9, 13},
                {2, 6, 10, 14},
                {3, 7, 11, 15},
                {4, 8, 12, 16}
        }, result);

        assertMatrix(new float[][]{
                {1, 2, 3, 4},
                {5, 6, 7, 8},
                {9, 10, 11, 12},
                {13, 14, 15, 16}
        }, matrix);
    }

    @Test
    void translatePoint() {
        Matrix4f matrix = new Matrix4f(new float[][]{
                {1, 0, 0, 5},
                {0, 1, 0, 0},
                {0, 0, 1, 0},
                {0, 0, 0, 1}
        });

        Vector4f point = new Vector4f(2, 3, 4, 1);

        assertVector(7, 3, 4, 1, matrix.multiply(point));
    }

    @Test
    void translateDirection() {
        Matrix4f matrix = new Matrix4f(new float[][]{
                {1, 0, 0, 5},
                {0, 1, 0, 0},
                {0, 0, 1, 0},
                {0, 0, 0, 1}
        });

        Vector4f direction = new Vector4f(2, 3, 4, 0);

        assertVector(2, 3, 4, 0,
                matrix.multiply(direction));
    }

    // Вспомогательные методы

    private void assertMatrix(float[][] expected,
                              Matrix4f actual) {

        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                assertEquals(expected[i][j],
                        actual.get(i, j), EPS);
            }
        }
    }

    private void assertVector(float x, float y, float z,
                              float w, Vector4f actual) {

        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
        assertEquals(z, actual.z, EPS);
        assertEquals(w, actual.w, EPS);
    }
}