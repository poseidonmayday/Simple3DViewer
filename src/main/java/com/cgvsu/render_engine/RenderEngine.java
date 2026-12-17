package com.cgvsu.render_engine;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.math.Vector4f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import com.cgvsu.render_engine.TriangleRasterizer.Corner;
import com.cgvsu.render_engine.TriangleRasterizer.Vertex;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.LinearGradient;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class RenderEngine {

    private static final LinearGradient BACKGROUND =
            LinearGradient.valueOf("to bottom, #192c42, #0b1423");

    private final TriangleRasterizer rasterizer =
            new TriangleRasterizer();

    private WritableImage frame;
    private Matrix4f viewProjection;
    private Vector3f light;

    public void render(GraphicsContext gc, Camera camera,
                       List<Model> meshes, int width, int height,
                       RenderSettings settings, BufferedImage texture) {

        if (width <= 0 || height <= 0) return;

        beginFrame(camera, width, height);

        for (Model mesh : meshes) {
            drawMesh(mesh, settings, texture);
        }

        present(gc);
    }

    // Clear depth once for the whole scene,
    // including models with different materials.
    public void beginFrame(Camera camera, int width, int height) {
        rasterizer.beginFrame(width, height);

        viewProjection = camera.getProjectionMatrix()
                .multiply(camera.getViewMatrix());

        light = camera.getPosition().sub(camera.getTarget());
    }

    public void drawMesh(Model mesh, RenderSettings settings,
                         BufferedImage texture) {

        drawMesh(mesh, mesh.getTransform().getMatrix(),
                settings, texture);
    }

    public void drawMesh(Model mesh, Matrix4f model,
                         RenderSettings settings,
                         BufferedImage texture) {

        Matrix4f transform = viewProjection.multiply(model);

        rasterizer.setMaterial(settings, texture, light);

        List<Vector3f> normals = settings.useLighting()
                ? MeshProcessor.worldNormals(mesh.normals, model)
                : null;

        for (Polygon face : mesh.polygons) {
            List<Corner> corners = new ArrayList<>(3);

            for (int i = 0; i < 3; i++) {
                int index = face.getVertexIndices().get(i);

                Vector4f point = transform.multiply(
                        new Vector4f(mesh.vertices.get(index), 1)
                );

                Vector2f uv = face.getTextureVertexIndices().isEmpty()
                        ? null
                        : mesh.textureVertices.get(
                        face.getTextureVertexIndices().get(i)
                );

                corners.add(new Corner(
                        point,
                        uv,
                        normals == null ? null : normals.get(index)
                ));
            }

            List<Corner> clipped =
                    TriangleRasterizer.clipNear(corners);

            if (clipped.size() < 3) continue;

            Vertex a = project(clipped.get(0));
            Vertex b = project(clipped.get(1));

            for (int i = 2; i < clipped.size(); i++) {
                // A clipped triangle may become a quad.
                // Hide its temporary fan diagonal.
                Vertex c = project(clipped.get(i));

                rasterizer.drawTriangle(
                        a, b, c,
                        i == 2,
                        i == clipped.size() - 1
                );

                b = c;
            }
        }
    }

    private Vertex project(Corner corner) {
        return rasterizer.project(
                corner.point(),
                corner.uv(),
                corner.normal()
        );
    }

    int[] pixels() {
        return rasterizer.pixels();
    }

    public void present(GraphicsContext gc) {
        int width = rasterizer.width();
        int height = rasterizer.height();

        if (width == 0 || height == 0) return;

        if (frame == null
                || frame.getWidth() != width
                || frame.getHeight() != height) {

            frame = new WritableImage(width, height);
        }

        frame.getPixelWriter().setPixels(
                0, 0, width, height,
                PixelFormat.getIntArgbInstance(),
                pixels(), 0, width
        );

        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, width, height);
        gc.drawImage(frame, 0, 0);
    }
}