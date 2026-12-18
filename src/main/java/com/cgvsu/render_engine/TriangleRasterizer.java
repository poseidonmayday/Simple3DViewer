package com.cgvsu.render_engine;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.math.Vector4f;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class TriangleRasterizer {
    record Corner(Vector4f point, Vector2f uv, Vector3f normal) {
        Corner interpolate(Corner other, float t) {
            Vector4f p = point.add(other.point.sub(point).scale(t));
            Vector2f tex = uv == null || other.uv == null ? null : uv.add(other.uv.sub(uv).scale(t));
            Vector3f n = normal == null || other.normal == null ? null : normal.add(other.normal.sub(normal).scale(t));
            return new Corner(p, tex, n);
        }
    }

    record Vertex(float x, float y, float z, float invW, Vector2f uv, Vector3f normal) {
    }

    private static final int MESH_COLOR = 0xff17334b;
    private static final float AMBIENT = 0.2f;
    private boolean drawMesh;
    private int baseColor;
    private BufferedImage texture;
    private int[] texels;
    private Vector3f light;
    private int width;
    private int height;
    private float[] depth = new float[0];
    private int[] pixels = new int[0];

    void beginFrame(int width, int height) {
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("Negative frame size");
        }
        int size = Math.multiplyExact(width, height);
        if (size != pixels.length) {
            pixels = new int[size];
            depth = new float[size];
        }
        this.width = width;
        this.height = height;
        Arrays.fill(pixels, 0);
        Arrays.fill(depth, Float.POSITIVE_INFINITY);
    }

    // Configure once per model. Normals and the direction towards the light share one space.
    void setMaterial(RenderSettings settings, BufferedImage image, Vector3f direction) {
        drawMesh = settings.drawMesh();
        baseColor = settings.baseColor();
        // Loaded textures are immutable. Decode once instead of allocating in getRGB per pixel.
        BufferedImage selected = settings.useTexture() ? image : null;
        if (texture != selected) {
            texture = selected;
            texels = texture == null ? null : texture.getRGB(0, 0, texture.getWidth(), texture.getHeight(),
                    null, 0, texture.getWidth());
        }
        light = null;
        if (settings.useLighting() && direction != null && direction.length() > 0) {
            light = direction.normalize();
        }
    }

    int width() { return width; }
    int height() { return height; }

    int[] pixels() {
        return pixels;
    }

    // With NDC depth in [-1, 1], the near plane in clip space is z + w = 0.
    static List<Corner> clipNear(List<Corner> polygon) {
        List<Corner> result = new ArrayList<>(polygon.size() + 1);
        if (polygon.isEmpty()) {
            return result;
        }
        Corner previous = polygon.get(polygon.size() - 1);
        float start = previous.point.z + previous.point.w;
        for (Corner current : polygon) {
            float end = current.point.z + current.point.w;
            if ((start < 0 && end > 0) || (start > 0 && end < 0)) {
                Corner hit = previous.interpolate(current, start / (start - end));
                // Keep the boundary exact despite floating-point rounding.
                hit.point.z = -hit.point.w;
                result.add(hit);
            }
            if (end >= 0) {
                result.add(current);
            }
            previous = current;
            start = end;
        }
        return result;
    }

    // Clip before calling this method. Preserve 1/w for perspective-correct attributes.
    Vertex project(Vector4f point, Vector2f uv, Vector3f normal) {
        if (!(point.w > 0) || !Float.isFinite(point.w)) {
            throw new IllegalArgumentException("Invalid projection");
        }
        float invW = 1 / point.w;
        float x = (point.x * invW + 1) * (width - 1) / 2;
        float y = (1 - point.y * invW) * (height - 1) / 2;
        return new Vertex(x, y, point.z * invW, invW, uv, normal);
    }

    // Adapted from my Task 2 project RasterizationFXApp, Rasterization.drawTriangle and computeColor.
    // Signed double areas give both the coverage test and the three interpolation weights.
    private static double area(Vertex a, Vertex b, double x, double y) {
        return (b.x - (double) a.x) * (y - a.y) - (b.y - (double) a.y) * (x - a.x);
    }

    void drawTriangle(Vertex a, Vertex b, Vertex c, boolean showAB, boolean showCA) {
        double s = area(a, b, c.x, c.y);
        if (s == 0 || !Double.isFinite(s)) return;
        int minX = Math.max(0, (int) Math.ceil(Math.min(a.x, Math.min(b.x, c.x))));
        int maxX = Math.min(width - 1, (int) Math.floor(Math.max(a.x, Math.max(b.x, c.x))));
        int minY = Math.max(0, (int) Math.ceil(Math.min(a.y, Math.min(b.y, c.y))));
        int maxY = Math.min(height - 1, (int) Math.floor(Math.max(a.y, Math.max(b.y, c.y))));

        // For a pixel on the triangle, distance to BC = alpha * |s| / length(BC).
        double limitBC = drawMesh ? edgeLimit(b, c, s) : -1;
        double limitCA = drawMesh && showCA ? edgeLimit(c, a, s) : -1;
        double limitAB = drawMesh && showAB ? edgeLimit(a, b, s) : -1;

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float alpha = (float) (area(b, c, x, y) / s);
                float beta = (float) (area(c, a, x, y) / s);
                float gamma = (float) (area(a, b, x, y) / s);
                if (alpha >= 0 && beta >= 0 && gamma >= 0) {
                    boolean edge = alpha < limitBC || beta < limitCA || gamma < limitAB;
                    drawPixel(x, y, a, b, c, alpha, beta, gamma, edge);
                }
            }
        }
    }

    private static double edgeLimit(Vertex a, Vertex b, double twiceArea) {
        return Math.hypot(a.x - b.x, a.y - b.y) / Math.abs(twiceArea);
    }

    // The triangle traversal supplies screen-space barycentric weights for a covered pixel.
    void drawPixel(int x, int y, Vertex a, Vertex b, Vertex c,
                   float alpha, float beta, float gamma, boolean edge) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return;
        }
        int index = y * width + x;
        // NDC depth is already divided by w and varies linearly across the screen.
        float z = a.z + beta * (b.z - a.z) + gamma * (c.z - a.z);
        if (!Float.isFinite(z) || z < -1 || z > 1 || z >= depth[index]) {
            return;
        }
        depth[index] = z;
        pixels[index] = edge ? MESH_COLOR : shade(a, b, c, alpha, beta, gamma);
    }

    private int shade(Vertex a, Vertex b, Vertex c, float alpha, float beta, float gamma) {
        int color = baseColor;
        boolean textured = texture != null && a.uv != null && b.uv != null && c.uv != null;
        boolean lit = light != null && a.normal != null && b.normal != null && c.normal != null;
        if (textured || lit) {
            float wa = alpha * a.invW;
            float wb = beta * b.invW;
            float wc = gamma * c.invW;
            float sum = wa + wb + wc;
            if (!(sum > 0) || !Float.isFinite(sum)) {
                return baseColor;
            }
            if (textured) {
                float u = (wa * a.uv.x + wb * b.uv.x + wc * c.uv.x) / sum;
                float v = (wa * a.uv.y + wb * b.uv.y + wc * c.uv.y) / sum;
                if (Float.isFinite(u) && Float.isFinite(v)) {
                    color = sample(u, v);
                }
            }
            if (lit) {
                // The common denominator cancels when we normalize the interpolated normal.
                float nx = wa * a.normal.x + wb * b.normal.x + wc * c.normal.x;
                float ny = wa * a.normal.y + wb * b.normal.y + wc * c.normal.y;
                float nz = wa * a.normal.z + wb * b.normal.z + wc * c.normal.z;
                color = illuminate(color, nx, ny, nz);
            }
        }
        return color;
    }

    private static float repeat(float value) {
        return value >= 0 && value <= 1 ? value : value - (float) Math.floor(value);
    }

    private int sample(float u, float v) {
        // OBJ starts at the lower left, image rows at the upper left.
        int tx = Math.round(repeat(u) * (texture.getWidth() - 1));
        int ty = Math.round((1 - repeat(v)) * (texture.getHeight() - 1));
        return texels[ty * texture.getWidth() + tx];
    }

    private int illuminate(int color, float nx, float ny, float nz) {
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float diffuse = 0;
        if (length > 0 && Float.isFinite(length)) {
            float dot = (nx * light.x + ny * light.y + nz * light.z) / length;
            diffuse = Math.max(0, Math.min(1, dot));
        }
        float brightness = AMBIENT + (1 - AMBIENT) * diffuse;
        int r = Math.round(((color >> 16) & 255) * brightness);
        int g = Math.round(((color >> 8) & 255) * brightness);
        int b = Math.round((color & 255) * brightness);
        return (color & 0xff000000) | (r << 16) | (g << 8) | b;
    }
}
