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
    void fitsOffsetModelsInWideAndNarrowViews() {
        CameraManager cameras = new CameraManager(camera(10));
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
}
