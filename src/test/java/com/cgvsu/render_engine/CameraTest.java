package com.cgvsu.render_engine;

import com.cgvsu.math.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CameraTest {

    private static final float EPS = 1e-6f;

    @Test
    void movePosition() {
        Camera camera = createCamera();

        camera.movePosition(new Vector3f(2, 3, 4));

        assertVector(2, 3, 14, camera.getPosition());
        assertVector(0, 0, 0, camera.getTarget());
    }

    @Test
    void moveTarget() {
        Camera camera = createCamera();

        camera.moveTarget(new Vector3f(5, 2, 1));

        assertVector(5, 2, 1, camera.getTarget());
        assertVector(0, 0, 10, camera.getPosition());
    }

    private Camera createCamera() {
        return new Camera(
                new Vector3f(0, 0, 10),
                new Vector3f(0, 0, 0),
                1.0f,
                1.0f,
                0.01f,
                1000.0f
        );
    }

    private void assertVector(float x, float y, float z,
                              Vector3f actual) {

        assertEquals(x, actual.x, EPS);
        assertEquals(y, actual.y, EPS);
        assertEquals(z, actual.z, EPS);
    }
}