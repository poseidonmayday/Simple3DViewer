package com.cgvsu.render_engine;

final class TriangleRasterizer {
    record Vertex(float x, float y) {
    }

    private int width;
    private int height;
    private int[] pixels;

    void beginFrame(int width, int height) {
        this.width = width;
        this.height = height;
        pixels = new int[Math.multiplyExact(width, height)];
    }

    int[] pixels() {
        return pixels;
    }

    // Adapted from my Task 2 project RasterizationFXApp, Rasterization.drawTriangle and computeColor.
    // Signed double areas give both the coverage test and the three interpolation weights.
    private static double area(Vertex a, Vertex b, double x, double y) {
        return (b.x - (double) a.x) * (y - a.y) - (b.y - (double) a.y) * (x - a.x);
    }

    void drawTriangle(Vertex a, Vertex b, Vertex c, int color) {
        double s = area(a, b, c.x, c.y);
        if (s == 0 || !Double.isFinite(s)) return;
        int minX = Math.max(0, (int) Math.ceil(Math.min(a.x, Math.min(b.x, c.x))));
        int maxX = Math.min(width - 1, (int) Math.floor(Math.max(a.x, Math.max(b.x, c.x))));
        int minY = Math.max(0, (int) Math.ceil(Math.min(a.y, Math.min(b.y, c.y))));
        int maxY = Math.min(height - 1, (int) Math.floor(Math.max(a.y, Math.max(b.y, c.y))));

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float alpha = (float) (area(b, c, x, y) / s);
                float beta = (float) (area(c, a, x, y) / s);
                float gamma = (float) (area(a, b, x, y) / s);
                if (alpha >= 0 && beta >= 0 && gamma >= 0) {
                    pixels[y * width + x] = color;
                }
            }
        }
    }
}
