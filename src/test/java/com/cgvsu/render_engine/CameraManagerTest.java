package com.cgvsu.render_engine;

import org.junit.jupiter.api.Test;

import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;

import static org.junit.jupiter.api.Assertions.*;

class CameraManagerTest {
    private static Camera camera(float z) {
        return new Camera(new Vector3f(0, 0, z), new Vector3f(), 1, 1, 0.01f, 100);
    }

    @Test
    void switchingPreservesCameraPositionTargetAndProjection() {
        Camera first = camera(5);
        Camera second = camera(10);
        CameraManager cameras = new CameraManager(first);
        cameras.add(second);
        assertSame(second, cameras.active());
        cameras.active().movePosition(new Vector3f(2, 0, 0));
        cameras.active().setTarget(new Vector3f(0, 1, 0));
        cameras.active().setAspectRatio(2);
        cameras.select(0);
        assertSame(first, cameras.active());
        assertEquals(0, first.getPosition().x);
        assertEquals(0, first.getTarget().y);
        assertEquals(first.getProjectionMatrix().get(0, 0) / 2, second.getProjectionMatrix().get(0, 0), 1e-6f);
        cameras.select(1);
        assertEquals(2, cameras.active().getPosition().x);
        assertEquals(1, cameras.active().getTarget().y);
    }

    @Test
    void removingAnotherCameraPreservesSelection() {
        CameraManager cameras = new CameraManager(camera(5));
        Camera middle = camera(10);
        cameras.add(middle);
        cameras.add(camera(20));
        cameras.select(1);
        assertTrue(cameras.remove(0));
        assertEquals(0, cameras.activeIndex());
        assertTrue(cameras.remove(1));
        assertSame(middle, cameras.active());
    }

    @Test
    void removingActiveSelectsNeighborAndKeepsLastCamera() {
        Camera first = camera(5);
        Camera last = camera(20);
        CameraManager cameras = new CameraManager(first);
        cameras.add(camera(10));
        cameras.add(last);
        cameras.select(1);
        assertTrue(cameras.remove(1));
        assertSame(last, cameras.active());
        assertTrue(cameras.remove(1));
        assertFalse(cameras.remove(0));
        assertEquals(1, cameras.size());
        assertSame(first, cameras.active());
    }

    @Test
    void invalidActionsDoNotLoseActiveCamera() {
        Camera first = camera(5);
        CameraManager cameras = new CameraManager(first);
        assertThrows(IllegalArgumentException.class, () -> cameras.add(first));
        assertThrows(IndexOutOfBoundsException.class, () -> cameras.select(1));
        assertThrows(IndexOutOfBoundsException.class, () -> cameras.remove(-1));
        assertSame(first, cameras.active());
    }

    @Test
    void fitsOffsetModelsInWideAndNarrowViewsWithoutMovingOtherCamera() {
        Camera first = camera(5);
        CameraManager cameras = new CameraManager(first);
        cameras.add(camera(10));
        for (float scale : new float[]{0.01f, 1, 1000}) {
            Model model = new Model();
            model.vertices.add(new Vector3f(2, -3, 1).scale(scale));
            model.vertices.add(new Vector3f(6, -1, 3).scale(scale));
            for (float aspect : new float[]{0.5f, 2}) {
                cameras.fit(model, aspect);
                Camera fitted = cameras.active();
                assertEquals(4 * scale, fitted.getTarget().x, 1e-5f);
                var matrix = fitted.getProjectionMatrix().multiply(fitted.getViewMatrix());
                for (Vector3f vertex : model.vertices) {
                    Vector3f p = GraphicConveyor.multiplyMatrix4ByVector3(matrix, vertex);
                    assertTrue(Math.abs(p.x) <= 0.821f && Math.abs(p.y) <= 0.821f);
                    assertTrue(Math.abs(p.z) < 1);
                }
            }
        }
        cameras.select(0);
        assertSame(first, cameras.active());
        assertEquals(5, first.getPosition().z);
    }

    @Test
    void movementRespectsSceneScaleAndDoesNotLoseTheViewDirection() {
        CameraManager cameras = new CameraManager(camera(0.5f));
        cameras.move(0, 0, -1);
        assertEquals(0.5f, cameras.active().getPosition().z);
        assertDoesNotThrow(() -> cameras.active().getViewMatrix());
        for (float scale : new float[]{0.01f, 1000}) {
            Model model = new Model();
            model.vertices.add(new Vector3f(-scale, 0, 0));
            model.vertices.add(new Vector3f(scale, 0, 0));
            cameras.fit(model, 1);
            cameras.move(1, 0, 0);
            assertEquals(0.2f * scale, cameras.active().getPosition().x, 1e-5f);
        }
    }

    @Test
    void fitsTransformedModel() {
        CameraManager cameras = new CameraManager(camera(5));

        Model model = new Model();

        model.vertices.add(new Vector3f(-1, -2, 0));
        model.vertices.add(new Vector3f(1, 2, 0));

        model.getTransform().setScaling(2, 3, 1);

        model.getTransform().setRotation(
                0, 0, (float) Math.PI / 2
        );

        model.getTransform().setTranslation(10, -4, 3);

        for (float aspect : new float[]{0.5f, 1, 2}) {
            cameras.fit(model, aspect);

            Camera fitted = cameras.active();

            assertEquals(10, fitted.getTarget().x, 1e-5f);
            assertEquals(-4, fitted.getTarget().y, 1e-5f);
            assertEquals(3, fitted.getTarget().z, 1e-5f);

            var matrix = fitted.getProjectionMatrix()
                    .multiply(fitted.getViewMatrix());

            Vector3f[] worldVertices = {
                    new Vector3f(16, -6, 3),
                    new Vector3f(4, -2, 3)
            };

            for (Vector3f vertex : worldVertices) {
                Vector3f p =
                        GraphicConveyor.multiplyMatrix4ByVector3(
                                matrix, vertex
                        );

                assertTrue(Math.abs(p.x) <= 0.821f);
                assertTrue(Math.abs(p.y) <= 0.821f);
                assertTrue(Math.abs(p.z) < 1);
            }
        }

        // Исходные вершины не должны измениться
        assertEquals(-1, model.vertices.get(0).x, 1e-5f);
        assertEquals(-2, model.vertices.get(0).y, 1e-5f);
        assertEquals(0, model.vertices.get(0).z, 1e-5f);
    }
}
