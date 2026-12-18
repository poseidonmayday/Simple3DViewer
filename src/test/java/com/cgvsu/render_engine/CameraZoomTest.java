package com.cgvsu.render_engine;

import com.cgvsu.math.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CameraZoomTest {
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
    void zoomInAndOutAroundOffsetTarget() {
        Camera camera = camera(new Vector3f(2, 3, 14), new Vector3f(2, 3, 4));
        CameraManager cameras = new CameraManager(camera);
        cameras.zoom(0.5f);
        assertVector(new Vector3f(2, 3, 9), camera.getPosition());
        cameras.zoom(2);
        assertVector(new Vector3f(2, 3, 14), camera.getPosition());
        assertVector(new Vector3f(2, 3, 4), camera.getTarget());
    }

    @Test
    void zoomFollowsViewDirectionAfterOrbit() {
        Camera camera = camera(new Vector3f(2, 3, 14), new Vector3f(2, 3, 4));
        CameraManager cameras = new CameraManager(camera);
        cameras.orbit((float) (Math.PI / 2), 0);
        cameras.zoom(0.5f);
        assertVector(new Vector3f(7, 3, 4), camera.getPosition());
        assertVector(new Vector3f(2, 3, 4), camera.getTarget());
        assertEquals(5, camera.getPosition().sub(camera.getTarget()).length(), EPS);
    }

    @Test
    void zoomChangesOnlyActiveCamera() {
        Camera first = camera(new Vector3f(0, 0, 5), new Vector3f());
        Camera second = camera(new Vector3f(0, 0, 10), new Vector3f());
        CameraManager cameras = new CameraManager(first);
        cameras.add(second);
        cameras.zoom(0.5f);
        assertVector(new Vector3f(0, 0, 5), first.getPosition());
        assertVector(new Vector3f(0, 0, 5), second.getPosition());
        assertSame(second, cameras.active());
    }

    @Test
    void invalidZoomFactorsDoNotChangeCamera() {
        Camera camera = camera(new Vector3f(0, 0, 5), new Vector3f());
        CameraManager cameras = new CameraManager(camera);
        for (float factor : new float[]{0, -1, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> cameras.zoom(factor));
        }
        cameras.zoom(1);
        assertVector(new Vector3f(0, 0, 5), camera.getPosition());
    }

    @Test
    void zoomDoesNotCollapseCameraOntoTargetOrOverflow() {
        Camera camera = camera(new Vector3f(2, 3, 9), new Vector3f(2, 3, 4));
        CameraManager cameras = new CameraManager(camera);
        cameras.zoom(Float.MIN_VALUE);
        cameras.zoom(Float.MAX_VALUE);
        assertVector(new Vector3f(2, 3, 9), camera.getPosition());
        assertDoesNotThrow(() -> camera.getViewMatrix());
    }
}
