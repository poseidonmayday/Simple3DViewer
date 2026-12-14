package com.cgvsu.math;

public class Matrix4f {

    private static final int SIZE = 4;
    private final float[][] data;

    public Matrix4f() {
        data = new float[SIZE][SIZE];
    }

    public Matrix4f(float[][] values) {
        this();

        if (values == null || values.length != SIZE) {
            throw new IllegalArgumentException("Matrix must be 4x4");
        }

        for (int i = 0; i < SIZE; i++) {
            if (values[i] == null || values[i].length != SIZE) {
                throw new IllegalArgumentException("Matrix must be 4x4");
            }

            for (int j = 0; j < SIZE; j++) {
                data[i][j] = values[i][j];
            }
        }
    }

    public static Matrix4f identity() {
        Matrix4f result = new Matrix4f();

        for (int i = 0; i < SIZE; i++) {
            result.data[i][i] = 1;
        }

        return result;
    }

    public float get(int row, int col) {
        return data[row][col];
    }

    public Matrix4f multiply(Matrix4f other) {
        Matrix4f result = new Matrix4f();

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                for (int k = 0; k < SIZE; k++) {
                    result.data[i][j] += data[i][k] * other.data[k][j];
                }
            }
        }

        return result;
    }

    public Vector4f multiply(Vector4f vector) {
        float[] v = {vector.x, vector.y, vector.z, vector.w};
        float[] result = new float[SIZE];

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                result[i] += data[i][j] * v[j];
            }
        }

        return new Vector4f(
                result[0],
                result[1],
                result[2],
                result[3]
        );
    }

    public Matrix4f transpose() {
        Matrix4f result = new Matrix4f();

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                result.data[i][j] = data[j][i];
            }
        }

        return result;
    }
}