package com.cgvsu.render_engine;

import com.cgvsu.render_engine.TriangleRasterizer.Vertex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TriangleRasterizerTest {
    private static final int RED = 0xffff0000;
    private final TriangleRasterizer rasterizer = new TriangleRasterizer();

    @BeforeEach
    void startFrame() {
        rasterizer.beginFrame(5, 3);
    }

    @Test
    void allSixOrdersCoverTheSamePixels() {
        Vertex a = new Vertex(0, 0);
        Vertex b = new Vertex(4, 0);
        Vertex c = new Vertex(0, 2);
        for (Vertex[] v : new Vertex[][]{{a, b, c}, {a, c, b}, {b, a, c}, {b, c, a}, {c, a, b}, {c, b, a}}) {
            rasterizer.beginFrame(5, 3);
            rasterizer.drawTriangle(v[0], v[1], v[2], RED);
            assertArrayEquals(new int[]{RED, RED, RED, RED, RED, RED, RED, RED, 0, 0, RED, 0, 0, 0, 0}, rasterizer.pixels());
        }
    }

    @Test
    void clippedPairHasNoCracksAndDegenerateFaceIsSkipped() {
        Vertex a = new Vertex(-1, -1);
        Vertex b = new Vertex(5, -1);
        Vertex c = new Vertex(5, 3);
        Vertex d = new Vertex(-1, 3);
        rasterizer.drawTriangle(a, a, c, RED);
        assertArrayEquals(new int[15], rasterizer.pixels());
        rasterizer.drawTriangle(a, b, c, RED);
        rasterizer.drawTriangle(c, d, a, RED);
        for (int pixel : rasterizer.pixels()) assertEquals(RED, pixel);
    }

    @Test
    void thinTriangleKeepsCoveredPixels() {
        Vertex a = new Vertex(0, 0.9f);
        Vertex b = new Vertex(4, 1);
        Vertex c = new Vertex(0, 1.1f);
        rasterizer.drawTriangle(a, b, c, RED);
        for (int i = 0; i < 15; i++) {
            assertEquals(i >= 5 && i < 10 ? RED : 0, rasterizer.pixels()[i]);
        }
    }
}
