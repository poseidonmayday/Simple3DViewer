package com.cgvsu.render_engine;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.math.Vector4f;
import com.cgvsu.render_engine.TriangleRasterizer.Corner;
import com.cgvsu.render_engine.TriangleRasterizer.Vertex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TriangleRasterizerTest {
    private static final int RED = 0xffff0000;
    private static final int BLUE = 0xff0000ff;
    private final TriangleRasterizer rasterizer = new TriangleRasterizer();

    @BeforeEach
    void startFrame() {
        rasterizer.beginFrame(5, 3);
        rasterizer.setMaterial(RED);
    }

    private void pixel(int x, int y, float depth, int color) {
        rasterizer.setMaterial(color);
        Vertex v = new Vertex(x, y, depth, 1, null, null);
        rasterizer.drawPixel(x, y, v, v, v, 1, 0, 0);
    }

    @Test
    void mapsNdcCornersAndCenterToPixels() {
        assertEquals(new Vertex(0, 0, -1, 0.5f, null, null), rasterizer.project(new Vector4f(-2, 2, -2, 2), null, null));
        assertEquals(new Vertex(4, 2, 1, 1, null, null), rasterizer.project(new Vector4f(1, -1, 1, 1), null, null));
        assertEquals(new Vertex(2, 1, 0, 1, null, null), rasterizer.project(new Vector4f(0, 0, 0, 1), null, null));
        assertThrows(IllegalArgumentException.class, () -> rasterizer.project(new Vector4f(), null, null));
    }

    @Test
    void nearerSurfaceWinsInEitherOrderAndEqualDepthKeepsFirst() {
        pixel(1, 0, -0.5f, RED);
        pixel(1, 0, 0.5f, BLUE);
        pixel(2, 0, 0.5f, BLUE);
        pixel(2, 0, -0.5f, RED);
        pixel(2, 0, -0.5f, BLUE);
        assertEquals(RED, rasterizer.pixels()[1]);
        assertEquals(RED, rasterizer.pixels()[2]);
    }

    @Test
    void interpolatesDividedDepthWithoutSecondPerspectiveCorrection() {
        Vertex a = new Vertex(0, 0, -1, 1, null, null);
        Vertex b = new Vertex(4, 0, 1, 0.1f, null, null);
        Vertex c = new Vertex(0, 2, 1, 0.1f, null, null);
        rasterizer.drawPixel(1, 1, a, b, c, 0.25f, 0.25f, 0.5f);
        pixel(1, 1, 0.6f, BLUE);
        assertEquals(RED, rasterizer.pixels()[6]);
        pixel(1, 1, 0.4f, BLUE);
        assertEquals(BLUE, rasterizer.pixels()[6]);
    }

    @Test
    void clearsDepthAndColorAndHandlesResize() {
        pixel(4, 2, -1, RED);
        int[] original = rasterizer.pixels();
        rasterizer.beginFrame(5, 3);
        assertSame(original, rasterizer.pixels());
        assertEquals(0, original[14]);
        pixel(4, 2, 1, BLUE);
        assertEquals(BLUE, original[14]);
        rasterizer.beginFrame(2, 4);
        pixel(1, 3, 0, RED);
        assertEquals(8, rasterizer.pixels().length);
        assertEquals(RED, rasterizer.pixels()[7]);
        rasterizer.beginFrame(0, 0);
        pixel(0, 0, 0, RED);
        assertEquals(0, rasterizer.pixels().length);
    }

    @Test
    void rejectsInvalidDepthAndOutsidePixels() {
        pixel(-1, 1, 0, RED);
        pixel(5, 0, 0, RED);
        pixel(0, 3, 0, RED);
        pixel(0, 0, Float.NaN, RED);
        pixel(0, 0, -1.01f, RED);
        pixel(0, 0, 1.01f, RED);
        assertArrayEquals(new int[15], rasterizer.pixels());
    }

    @Test
    void clippingInterpolatesCrossingsBeforePerspectiveDivision() {
        Corner a = new Corner(new Vector4f(0, 0, -2, 1), new Vector2f(), new Vector3f(1, 0, 0));
        Corner b = new Corner(new Vector4f(1, 0, 0, 1), new Vector2f(1, 0), new Vector3f(0, 1, 0));
        Corner c = new Corner(new Vector4f(0, 1, 0, 1), new Vector2f(0, 1), new Vector3f(0, 0, 1));
        List<Corner> clipped = TriangleRasterizer.clipNear(List.of(a, b, c));
        assertEquals(4, clipped.size());
        assertSame(b, clipped.get(2));
        assertSame(c, clipped.get(3));
        Corner hit = clipped.get(1);
        assertEquals(-hit.point().w, hit.point().z);
        assertEquals(0.5f, hit.uv().x);
        assertEquals(0.5f, hit.normal().y);
        assertEquals(-2, a.point().z);
    }

    @Test
    void clippingRejectsHiddenFacesAndDoesNotDuplicateBoundary() {
        Corner behind = new Corner(new Vector4f(0, 0, -3, -1), null, null);
        Corner edge = new Corner(new Vector4f(0, 1, -1, 1), null, null);
        Corner front = new Corner(new Vector4f(1, 0, 0, 1), null, null);
        assertTrue(TriangleRasterizer.clipNear(List.of(behind, behind, behind)).isEmpty());
        List<Corner> clipped = TriangleRasterizer.clipNear(List.of(behind, edge, front));
        assertEquals(3, clipped.size());
        assertSame(edge, clipped.get(1));
        assertNull(clipped.get(0).uv());
    }

    @Test
    void allSixOrdersCoverTheSamePixels() {
        Vertex a = new Vertex(0, 0, 0, 1, null, null);
        Vertex b = new Vertex(4, 0, 0, 1, null, null);
        Vertex c = new Vertex(0, 2, 0, 1, null, null);
        for (Vertex[] v : new Vertex[][]{{a, b, c}, {a, c, b}, {b, a, c}, {b, c, a}, {c, a, b}, {c, b, a}}) {
            rasterizer.beginFrame(5, 3);
            rasterizer.drawTriangle(v[0], v[1], v[2]);
            assertArrayEquals(new int[]{RED, RED, RED, RED, RED, RED, RED, RED, 0, 0, RED, 0, 0, 0, 0}, rasterizer.pixels());
        }
    }

    @Test
    void clippedPairHasNoCracksAndDegenerateFaceIsSkipped() {
        Vertex a = new Vertex(-1, -1, 0, 1, null, null);
        Vertex b = new Vertex(5, -1, 0, 1, null, null);
        Vertex c = new Vertex(5, 3, 0, 1, null, null);
        Vertex d = new Vertex(-1, 3, 0, 1, null, null);
        rasterizer.drawTriangle(a, a, c);
        assertArrayEquals(new int[15], rasterizer.pixels());
        rasterizer.drawTriangle(a, b, c);
        rasterizer.drawTriangle(c, d, a);
        for (int pixel : rasterizer.pixels()) assertEquals(RED, pixel);
    }

    @Test
    void thinTriangleKeepsCoveredPixels() {
        Vertex a = new Vertex(0, 0.9f, 0, 1, null, null);
        Vertex b = new Vertex(4, 1, 0, 1, null, null);
        Vertex c = new Vertex(0, 1.1f, 0, 1, null, null);
        rasterizer.drawTriangle(a, b, c);
        for (int i = 0; i < 15; i++) {
            assertEquals(i >= 5 && i < 10 ? RED : 0, rasterizer.pixels()[i]);
        }
    }
}
