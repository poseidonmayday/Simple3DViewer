package com.cgvsu.model;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.math.Vector4f;

import java.util.Collections;
import java.util.Objects;

public final class ModelExport {
    private ModelExport() {
    }

    // Копия для записи в OBJ. Исходная модель не изменяется.
    public static Model forSaving(Model source, boolean applyTransform) {
        Objects.requireNonNull(source);
        Model result = new Model();
        Matrix4f matrix = applyTransform ? source.getTransform().getMatrix() : null;
        Vector3f scale = source.getTransform().getScaling();
        boolean reflected = applyTransform && ((scale.x < 0) ^ (scale.y < 0) ^ (scale.z < 0));

        for (Vector3f vertex : source.vertices) {
            Vector3f point = applyTransform
                    ? matrix.multiply(new Vector4f(vertex, 1)).toVector3f()
                    : new Vector3f(vertex.x, vertex.y, vertex.z);
            if (!Float.isFinite(point.x) || !Float.isFinite(point.y) || !Float.isFinite(point.z)) {
                throw new IllegalArgumentException("Invalid vertex coordinates for export");
            }
            result.vertices.add(point);
        }

        for (Vector2f uv : source.textureVertices) {
            result.textureVertices.add(new Vector2f(uv.x, uv.y));
        }

        for (Vector3f normal : source.normals) {
            result.normals.add(applyTransform
                    ? transformNormal(normal, matrix, scale)
                    : new Vector3f(normal.x, normal.y, normal.z));
        }

        for (Polygon polygon : source.polygons) {
            Polygon copy = new Polygon();
            copy.getVertexIndices().addAll(polygon.getVertexIndices());
            copy.getTextureVertexIndices().addAll(polygon.getTextureVertexIndices());
            copy.getNormalIndices().addAll(polygon.getNormalIndices());

            // При отражении сохраняем ориентацию поверхности и соответствие индексов.
            if (reflected) {
                Collections.reverse(copy.getVertexIndices());
                Collections.reverse(copy.getTextureVertexIndices());
                Collections.reverse(copy.getNormalIndices());
            }
            result.polygons.add(copy);
        }
        return result;
    }

    private static Vector3f transformNormal(Vector3f normal, Matrix4f matrix, Vector3f scale) {
        // A = R * S, поэтому A^(-T) = A * S^(-2).
        // Перенос не влияет на направление нормали.
        double x = normal.x / ((double) scale.x * scale.x);
        double y = normal.y / ((double) scale.y * scale.y);
        double z = normal.z / ((double) scale.z * scale.z);

        double nx = matrix.get(0, 0) * x + matrix.get(0, 1) * y + matrix.get(0, 2) * z;
        double ny = matrix.get(1, 0) * x + matrix.get(1, 1) * y + matrix.get(1, 2) * z;
        double nz = matrix.get(2, 0) * x + matrix.get(2, 1) * y + matrix.get(2, 2) * z;
        double length = Math.hypot(Math.hypot(nx, ny), nz);

        if (!Double.isFinite(length)) {
            throw new IllegalArgumentException("Invalid normal for export");
        }
        if (length == 0) return new Vector3f();
        return new Vector3f((float) (nx / length), (float) (ny / length), (float) (nz / length));
    }
}
