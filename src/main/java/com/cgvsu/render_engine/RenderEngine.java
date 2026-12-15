package com.cgvsu.render_engine;

import java.util.ArrayList;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

import javafx.scene.canvas.GraphicsContext;

import static com.cgvsu.render_engine.GraphicConveyor.*;

public class RenderEngine {

    public static void render(
            GraphicsContext graphicsContext,
            Camera camera,
            Model mesh,
            int width,
            int height) {

        Matrix4f modelMatrix = rotateScaleTranslate();
        Matrix4f viewMatrix = camera.getViewMatrix();
        Matrix4f projectionMatrix = camera.getProjectionMatrix();

        Matrix4f modelViewProjectionMatrix = projectionMatrix
                .multiply(viewMatrix)
                .multiply(modelMatrix);

        for (Polygon polygon : mesh.polygons) {

            ArrayList<Vector2f> resultPoints = new ArrayList<>();
            boolean validPolygon = true;

            for (int vertexIndex : polygon.getVertexIndices()) {

                Vector3f vertex = mesh.vertices.get(vertexIndex);

                try {
                    Vector3f transformed = multiplyMatrix4ByVector3(
                            modelViewProjectionMatrix, vertex
                    );

                    Vector2f point = vertexToPoint(
                            transformed, width, height
                    );

                    if (!Float.isFinite(point.x)
                            || !Float.isFinite(point.y)) {
                        validPolygon = false;
                        break;
                    }

                    resultPoints.add(point);

                } catch (ArithmeticException exception) {
                    validPolygon = false;
                    break;
                }
            }

            if (!validPolygon || resultPoints.size() < 2) {
                continue;
            }

            for (int i = 0; i < resultPoints.size(); i++) {

                Vector2f first = resultPoints.get(i);

                Vector2f second = resultPoints.get(
                        (i + 1) % resultPoints.size()
                );

                graphicsContext.strokeLine(
                        first.x,
                        first.y,
                        second.x,
                        second.y
                );
            }
        }
    }
}