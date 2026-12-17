package com.cgvsu.render_engine;

import com.cgvsu.math.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CameraOrbitTest {
    private static final float EPS = 1e-4f;

    private static Camera camera(Vector3f position, Vector3f target) {
        return new Camera(position, target, 1, 1, 0.01f, 100);
    }

    private static void assertVector(Vector3f expected, Vector3f actual) {
        assertEquals(expected.x, actual.x, EPS);
        assertEquals(expected.y, actual.y, EPS);
        assertEquals(expected.z, actual.z, EPS);
    }

    @Test
    void horizontalOrbitAroundOffsetTarget() {
        Vector3f target = new Vector3f(2, 3, 4);
        Camera camera = camera(new Vector3f(2, 3, 9), target);
        CameraManager cameras = new CameraManager(camera);

        cameras.orbit((float) (Math.PI / 2), 0);

        assertVector(new Vector3f(7, 3, 4), camera.getPosition());
        assertVector(new Vector3f(2, 3, 4), camera.getTarget());
        assertEquals(5, camera.getPosition().sub(camera.getTarget()).length(), EPS);
    }

    @Test
    void verticalOrbitPreservesRadius() {
        Camera camera = camera(new Vector3f(0, 0, 5), new Vector3f());
        CameraManager cameras = new CameraManager(camera);
        cameras.orbit(0, (float) (Math.PI / 6));

        assertVector(new Vector3f(0, 2.5f, (float) (5 * Math.sqrt(3) / 2)), camera.getPosition());
        assertEquals(5, camera.getPosition().length(), EPS);
    }

    @Test
    void repeatedOrbitPreservesRadiusAndTarget() {
        Vector3f target = new Vector3f(2, -3, 4);
        Camera camera = camera(new Vector3f(2, -3, 9), target);
        CameraManager cameras = new CameraManager(camera);
        for (int i = 0; i < 100; i++) {
            cameras.orbit(0.07f, 0.01f);
        }
        assertEquals(5, camera.getPosition().sub(camera.getTarget()).length(), EPS);
        assertVector(new Vector3f(2, -3, 4), camera.getTarget());
    }

    @Test
    void pitchIsLimitedAtBothPoles() {
        Camera camera = camera(new Vector3f(0, 0, 5), new Vector3f());
        CameraManager cameras = new CameraManager(camera);
        cameras.orbit(0, 10);
        assertEquals(5 * Math.sin(Math.toRadians(89)), camera.getPosition().y, EPS);
        assertDoesNotThrow(() -> camera.getViewMatrix());
        cameras.orbit(0, -10);
        assertEquals(-5 * Math.sin(Math.toRadians(89)), camera.getPosition().y, EPS);
        assertDoesNotThrow(() -> camera.getViewMatrix());
    }

    @Test
    void orbitChangesOnlyActiveCamera() {
        Camera first = camera(new Vector3f(0, 0, 5), new Vector3f());
        Camera second = camera(new Vector3f(0, 0, 10), new Vector3f());
        CameraManager cameras = new CameraManager(first);
        cameras.add(second);
        cameras.orbit((float) (Math.PI / 2), 0);
        assertVector(new Vector3f(10, 0, 0), second.getPosition());
        assertVector(new Vector3f(0, 0, 5), first.getPosition());
        assertSame(second, cameras.active());
    }

    @Test
    void invalidAnglesDoNotChangeCamera() {
        Camera camera = camera(new Vector3f(0, 0, 5), new Vector3f());
        CameraManager cameras = new CameraManager(camera);
        assertThrows(IllegalArgumentException.class, () -> cameras.orbit(Float.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> cameras.orbit(0, Float.POSITIVE_INFINITY));
        cameras.orbit(0, 0);
        assertVector(new Vector3f(0, 0, 5), camera.getPosition());
    }
}
