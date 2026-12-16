package com.cgvsu.render_engine;

import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.objreader.ObjReader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelRenderingTest {

    private static final int WIDTH = 100;
    private static final int HEIGHT = 100;
    private static final int RED = 0xffdd3333;
    private static final float EPS = 1e-5f;

    private final RenderEngine engine = new RenderEngine();

    private final Camera camera = new Camera(
            new Vector3f(0, 0, 4),
            new Vector3f(),
            1, 1, 0.1f, 100
    );

    private final RenderSettings settings =
            new RenderSettings(false, false, false, RED);

    private Model createModel() {
        return ObjReader.read("""
                v -0.5 -0.5 0
                v 0.5 -0.5 0
                v 0.5 0.5 0
                v -0.5 0.5 0
                f 1 2 3 4
                """);
    }

    private void draw(Model mesh) {
        engine.beginFrame(camera, WIDTH, HEIGHT);
        engine.drawMesh(mesh, settings, null);
    }

    private int pixel(int x, int y) {
        return engine.pixels()[y * WIDTH + x];
    }

    @Test
    void preparedMeshPreservesTransformation() {
        Model source = createModel();

        source.getTransform().setTranslation(2, 3, 4);

        Model mesh = MeshProcessor.prepare(source);

        assertSame(
                source.getTransform(),
                mesh.getTransform()
        );

        assertEquals(
                2, mesh.getTransform().getTranslation().x, EPS
        );

        assertEquals(
                3, mesh.getTransform().getTranslation().y, EPS
        );

        assertEquals(
                4, mesh.getTransform().getTranslation().z, EPS
        );
    }

    @Test
    void translationChangesRenderingAndResetRestoresIt() {
        Model source = createModel();
        Model mesh = MeshProcessor.prepare(source);

        draw(mesh);

        int[] original = engine.pixels().clone();

        assertEquals(RED, pixel(50, 50));
        assertEquals(0, pixel(83, 50));

        source.getTransform().setTranslation(1.5f, 0, 0);

        draw(mesh);

        assertEquals(0, pixel(50, 50));
        assertEquals(RED, pixel(83, 50));

        // Original vertex remains unchanged.
        assertEquals(-0.5f, source.vertices.get(0).x, EPS);
        assertEquals(-0.5f, source.vertices.get(0).y, EPS);
        assertEquals(0, source.vertices.get(0).z, EPS);

        source.getTransform().reset();

        draw(mesh);

        assertArrayEquals(original, engine.pixels());
    }

    @Test
    void scalingAndRotationChangeRendering() {
        Model mesh = MeshProcessor.prepare(createModel());

        draw(mesh);

        assertEquals(0, pixel(69, 50));

        mesh.getTransform().setScaling(2, 1, 1);

        draw(mesh);

        assertEquals(RED, pixel(69, 50));
        assertEquals(0, pixel(50, 30));

        mesh.getTransform().setRotation(
                0, 0, (float) Math.PI / 2
        );

        draw(mesh);

        assertEquals(0, pixel(69, 50));
        assertEquals(RED, pixel(50, 30));
    }
}