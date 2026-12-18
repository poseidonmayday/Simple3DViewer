package com.cgvsu.model;

import com.cgvsu.math.Vector3f;
import com.cgvsu.math.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelTransformTest {

    private static final float EPS = 1e-5f;

    @Test
    void defaultTransformation() {
        ModelTransform transform = new ModelTransform();

        Vector4f vertex = new Vector4f(2, 3, 4, 1);
        Vector4f result = transform.getMatrix().multiply(vertex);

        assertVector(2, 3, 4, 1, result);
    }

    @Test
    void combinedTransformation() {
        ModelTransform transform = new ModelTransform();

        transform.setScaling(2, 1, 1);
        transform.setRotation(0, (float) Math.PI / 2, 0);
        transform.setTranslation(5, 0, 0);

        Vector4f vertex = new Vector4f(1, 2, 3, 1);
        Vector4f result = transform.getMatrix().multiply(vertex);

        assertVector(8, 2, -2, 1, result);
    }

    @Test
    void resetTransformation() {
        ModelTransform transform = new ModelTransform();

        transform.setScaling(2, 3, 4);
        transform.setRotation(1, 2, 3);
        transform.setTranslation(5, 6, 7);

        transform.reset();

        Vector4f vertex = new Vector4f(2, 3, 4, 1);
        Vector4f result = transform.getMatrix().multiply(vertex);

        assertVector(2, 3, 4, 1, result);
    }

    @Test
    void independentTransformations() {
        ModelTransform first = new ModelTransform();
        ModelTransform second = new ModelTransform();

        first.setTranslation(5, 0, 0);

        Vector4f vertex = new Vector4f(1, 2, 3, 1);

        assertVector(6, 2, 3, 1,
                first.getMatrix().multiply(vertex));

        assertVector(1, 2, 3, 1,
                second.getMatrix().multiply(vertex));
    }

    @Test
    void gettersReturnCopies() {
        ModelTransform transform = new ModelTransform();

        Vector3f scaling = transform.getScaling();
        Vector3f rotation = transform.getRotation();
        Vector3f translation = transform.getTranslation();

        scaling.x = 100;
        rotation.y = 100;
        translation.z = 100;

        assertEquals(1, transform.getScaling().x, EPS);
        assertEquals(0, transform.getRotation().y, EPS);
        assertEquals(0, transform.getTranslation().z, EPS);
    }

    @Test
    void zeroScaleIsRejected() {
        ModelTransform transform = new ModelTransform();

        assertThrows(IllegalArgumentException.class,
                () -> transform.setScaling(0, 1, 1));

        assertThrows(IllegalArgumentException.class,
                () -> transform.setScaling(1, 0, 1));

        assertThrows(IllegalArgumentException.class,
                () -> transform.setScaling(1, 1, 0));
    }

    @Test
    void invalidParametersAreRejected() {
        ModelTransform transform = new ModelTransform();

        assertThrows(IllegalArgumentException.class,
                () -> transform.setScaling(Float.NaN, 1, 1));

        assertThrows(IllegalArgumentException.class,
                () -> transform.setRotation(
                        0, Float.POSITIVE_INFINITY, 0));

        assertThrows(IllegalArgumentException.class,
                () -> transform.setTranslation(
                        0, 0, Float.NEGATIVE_INFINITY));
    }

    @Test
    void negativeScaleIsAllowed() {
        ModelTransform transform = new ModelTransform();

        transform.setScaling(-1, 1, 1);

        Vector4f vertex = new Vector4f(2, 3, 4, 1);
        Vector4f result = transform.getMatrix().multiply(vertex);

        assertVector(-2, 3, 4, 1, result);
    }

    private void assertVector(
            float x, float y, float z, float w,
            Vector4f actual) {

        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
        assertEquals(z, actual.z, EPS);
        assertEquals(w, actual.w, EPS);
    }

    @Test
    void modelsHaveIndependentTransforms() {
        Model first = new Model();
        Model second = new Model();

        first.getTransform().setTranslation(5, 0, 0);

        assertEquals(5, first.getTransform().getTranslation().x, EPS);
        assertEquals(0, second.getTransform().getTranslation().x, EPS);
    }

    @Test
    void modelsCanShareTransform() {
        Model source = new Model();
        Model mesh = new Model(source.getTransform());

        source.getTransform().setScaling(2, 3, 4);

        assertSame(source.getTransform(), mesh.getTransform());

        assertEquals(2, mesh.getTransform().getScaling().x, EPS);
        assertEquals(3, mesh.getTransform().getScaling().y, EPS);
        assertEquals(4, mesh.getTransform().getScaling().z, EPS);
    }
}