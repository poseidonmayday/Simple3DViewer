package com.cgvsu.model;

import com.cgvsu.math.AffineTransformations;
import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector3f;

public class ModelTransform {

    private Vector3f scaling = new Vector3f(1, 1, 1);
    private Vector3f rotation = new Vector3f(0, 0, 0);
    private Vector3f translation = new Vector3f(0, 0, 0);

    public void setScaling(float x, float y, float z) {
        requireFinite(x, y, z);

        if (x == 0 || y == 0 || z == 0) {
            throw new IllegalArgumentException(
                    "Scale cannot be zero"
            );
        }

        scaling = new Vector3f(x, y, z);
    }

    public void setRotation(float x, float y, float z) {
        requireFinite(x, y, z);
        rotation = new Vector3f(x, y, z);
    }

    public void setTranslation(float x, float y, float z) {
        requireFinite(x, y, z);
        translation = new Vector3f(x, y, z);
    }

    public Vector3f getScaling() {
        return new Vector3f(scaling.x, scaling.y, scaling.z);
    }

    public Vector3f getRotation() {
        return new Vector3f(rotation.x, rotation.y, rotation.z);
    }

    public Vector3f getTranslation() {
        return new Vector3f(
                translation.x, translation.y, translation.z
        );
    }

    public Matrix4f getMatrix() {
        return AffineTransformations.compose(
                scaling, rotation, translation
        );
    }

    public void reset() {
        scaling = new Vector3f(1, 1, 1);
        rotation = new Vector3f(0, 0, 0);
        translation = new Vector3f(0, 0, 0);
    }

    private static void requireFinite(float x, float y, float z) {
        if (!Float.isFinite(x)
                || !Float.isFinite(y)
                || !Float.isFinite(z)) {

            throw new IllegalArgumentException(
                    "Invalid transformation parameters"
            );
        }
    }
}