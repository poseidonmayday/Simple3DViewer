package com.cgvsu.render_engine;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.objreader.ObjReader;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class RenderEngineTest {
    private static final int WIDTH = 100;
    private static final int WHITE = 0xffffffff;
    private static final int RED = 0xffdd3333;
    private static final int BLUE = 0xff2244cc;
    private static final Matrix4f IDENTITY = Matrix4f.identity();
    private final RenderEngine engine = new RenderEngine();
    private final Camera front = camera(0, 4);

    private static Camera camera(float x, float z) {
        return new Camera(new Vector3f(x, 0, z), new Vector3f(), 1, 1, 0.1f, 100);
    }

    private static Model quad(float left, float right, String indices) {
        String obj = "v 1 1 " + left + "\nv -1 1 " + right + "\nv -1 -1 " + right + "\nv 1 -1 " + left
                + "\nvt 0 1\nvt 1 1\nvt 1 0\nvt 0 0\nf " + indices;
        return MeshProcessor.prepare(ObjReader.read(obj));
    }

    private static Model plane(float left, float right) {
        return quad(left, right, "1/1 2/2 3/3 4/4");
    }

    private void draw(Model model, int color) {
        engine.drawMesh(model, IDENTITY, color, null);
    }

    private int pixel(int x, int y) {
        return engine.pixels()[y * WIDTH + x];
    }

    @Test
    void crossingSurfacesShareDepthAcrossModelsAndClearAtNextFrame() {
        Model a = plane(1, -1);
        Model b = plane(-1, 1);
        engine.beginFrame(front, WIDTH, WIDTH);
        draw(a, RED);
        draw(b, BLUE);
        int[] first = engine.pixels().clone();
        assertEquals(RED, pixel(40, 50));
        assertEquals(BLUE, pixel(60, 50));
        engine.beginFrame(front, WIDTH, WIDTH);
        draw(b, BLUE);
        draw(a, RED);
        assertArrayEquals(first, engine.pixels());
        engine.beginFrame(front, 7, 9);
        assertArrayEquals(new int[63], engine.pixels());
    }

    @Test
    void clippedFaceSurvivesButFarAndBehindCameraFacesDisappear() {
        engine.beginFrame(front, WIDTH, WIDTH);
        draw(plane(-120, -120), RED);
        draw(plane(6, 6), BLUE);
        assertArrayEquals(new int[WIDTH * WIDTH], engine.pixels());
        draw(plane(4.5f, 0), RED);
        assertEquals(RED, pixel(50, 50));
        assertEquals(0, pixel(99, 50));
    }

    @Test
    void changingTheDiagonalOfATiltedTexturedQuadLeavesNoSeam() {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, RED);
        image.setRGB(1, 0, BLUE);
        image.setRGB(0, 1, WHITE);
        image.setRGB(1, 1, 0xff33bb55);
        engine.beginFrame(front, WIDTH, WIDTH);
        engine.drawMesh(plane(1, -1), IDENTITY, WHITE, image);
        int[] original = engine.pixels().clone();
        assertEquals(RED, pixel(40, 40));
        assertEquals(BLUE, pixel(60, 40));
        assertEquals(WHITE, pixel(40, 60));
        assertEquals(0xff33bb55, pixel(60, 60));
        engine.beginFrame(front, WIDTH, WIDTH);
        engine.drawMesh(quad(1, -1, "2/2 3/3 4/4 1/1"), IDENTITY, WHITE, image);
        assertArrayEquals(original, engine.pixels());
    }
}
