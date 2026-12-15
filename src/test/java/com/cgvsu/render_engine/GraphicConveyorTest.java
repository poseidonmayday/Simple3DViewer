package com.cgvsu.render_engine;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GraphicConveyorTest {

    private static final float EPS = 1e-5f;

    @Test
    void identityModelMatrix() {
        Matrix4f matrix = GraphicConveyor.rotateScaleTranslate();
        Vector3f vertex = new Vector3f(2, 3, 4);

        Vector3f result = GraphicConveyor
                .multiplyMatrix4ByVector3(matrix, vertex);

        assertVector(2, 3, 4, result);
    }

    @Test
    void lookAtEye() {
        Vector3f eye = new Vector3f(0, 0, 10);
        Vector3f target = new Vector3f(0, 0, 0);

        Matrix4f matrix = GraphicConveyor.lookAt(eye, target);

        Vector3f result = GraphicConveyor
                .multiplyMatrix4ByVector3(matrix, eye);

        assertVector(0, 0, 0, result);
    }

    @Test
    void lookAtTarget() {
        Vector3f eye = new Vector3f(3, 0, 4);
        Vector3f target = new Vector3f(0, 0, 0);

        Matrix4f matrix = GraphicConveyor.lookAt(eye, target);

        Vector3f result = GraphicConveyor
                .multiplyMatrix4ByVector3(matrix, target);

        assertVector(0, 0, 5, result);
    }

    @Test
    void perspectiveDepth() {
        Matrix4f matrix = GraphicConveyor.perspective(
                (float) (Math.PI / 2), 1, 1, 9
        );

        Vector3f near = GraphicConveyor.multiplyMatrix4ByVector3(
                matrix, new Vector3f(0, 0, 1)
        );

        Vector3f far = GraphicConveyor.multiplyMatrix4ByVector3(
                matrix, new Vector3f(0, 0, 9)
        );

        assertVector(0, 0, -1, near);
        assertVector(0, 0, 1, far);
    }

    @Test
    void perspectiveDivision() {
        Matrix4f matrix = GraphicConveyor.perspective(
                (float) (Math.PI / 2), 2, 1, 9
        );

        Vector3f vertex = new Vector3f(2, 1, 4);

        Vector3f result = GraphicConveyor
                .multiplyMatrix4ByVector3(matrix, vertex);

        assertVector(0.25f, 0.25f, 0.6875f, result);
    }

    @Test
    void vertexToScreenCenter() {
        Vector3f vertex = new Vector3f(0, 0, 0);

        Vector2f result = GraphicConveyor.vertexToPoint(
                vertex, 800, 600
        );

        assertEquals(400, result.x, EPS);
        assertEquals(300, result.y, EPS);
    }

    @Test
    void vertexToScreenPoint() {
        Vector3f vertex = new Vector3f(0.25f, 0.25f, 0);

        Vector2f result = GraphicConveyor.vertexToPoint(
                vertex, 800, 600
        );

        assertEquals(600, result.x, EPS);
        assertEquals(150, result.y, EPS);
    }

    @Test
    void transformationOrder() {
        Matrix4f model = new Matrix4f(new float[][]{
                {1, 0, 0, 1},
                {0, 1, 0, 0},
                {0, 0, 1, 0},
                {0, 0, 0, 1}
        });

        Matrix4f view = GraphicConveyor.lookAt(
                new Vector3f(0, 0, 10),
                new Vector3f(0, 0, 0)
        );

        Matrix4f projection = GraphicConveyor.perspective(
                (float) (Math.PI / 2), 2, 1, 9
        );

        Matrix4f mvp = projection.multiply(view).multiply(model);

        Vector3f result = GraphicConveyor.multiplyMatrix4ByVector3(
                mvp, new Vector3f(1, 1, 6)
        );

        assertVector(-0.25f, 0.25f, 0.6875f, result);
    }

    private void assertVector(float x, float y, float z,
                              Vector3f actual) {

        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
        assertEquals(z, actual.z, EPS);
    }
}