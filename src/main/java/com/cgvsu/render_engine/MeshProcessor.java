package com.cgvsu.render_engine;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

import java.util.ArrayList;
import java.util.List;

public final class MeshProcessor {
    private MeshProcessor() {
    }

    // The render mesh shares positions and UV values, never the editable polygon lists.
    public static Model triangulate(Model source) {
        Model mesh = new Model(source.getTransform());
        for (Vector3f vertex : source.vertices) {
            if (!Float.isFinite(vertex.x) || !Float.isFinite(vertex.y) || !Float.isFinite(vertex.z)) {
                throw new IllegalArgumentException("Invalid vertex coordinates.");
            }
            mesh.vertices.add(vertex);
        }
        mesh.textureVertices.addAll(source.textureVertices);

        for (Polygon face : source.polygons) {
            List<Integer> vertices = face.getVertexIndices();
            List<Integer> uv = face.getTextureVertexIndices();
            if (vertices.size() < 3 || !validIndices(vertices, mesh.vertices.size())) {
                throw new IllegalArgumentException("Invalid face vertex indices");
            }
            boolean hasUV = uv.size() == vertices.size() && validIndices(uv, mesh.textureVertices.size());

            // A fan from the first corner covers a convex face without changing its winding.
            for (int i = 1; i < vertices.size() - 1; i++) {
                Polygon triangle = new Polygon();
                triangle.getVertexIndices().addAll(List.of(vertices.get(0), vertices.get(i), vertices.get(i + 1)));
                if (hasUV) {
                    triangle.getTextureVertexIndices().addAll(List.of(uv.get(0), uv.get(i), uv.get(i + 1)));
                }
                mesh.polygons.add(triangle);
            }
        }
        return mesh;
    }

    public static Model prepare(Model source) {
        Model mesh = triangulate(source);
        for (int i = 0; i < mesh.vertices.size(); i++) {
            mesh.normals.add(new Vector3f());
        }

        for (Polygon triangle : mesh.polygons) {
            List<Integer> indices = triangle.getVertexIndices();
            triangle.getNormalIndices().addAll(indices);
            Vector3f a = mesh.vertices.get(indices.get(0));
            Vector3f b = mesh.vertices.get(indices.get(1));
            Vector3f c = mesh.vertices.get(indices.get(2));
            Vector3f normal = unitOrZero(b.sub(a).cross(c.sub(a)));
            for (int index : indices) {
                mesh.normals.set(index, mesh.normals.get(index).add(normal));
            }
        }

        // Normalizing the sum gives the same direction as normalizing the average.
        for (int i = 0; i < mesh.normals.size(); i++) {
            mesh.normals.set(i, unitOrZero(mesh.normals.get(i)));
        }
        return mesh;
    }

    static List<Vector3f> worldNormals(List<Vector3f> normals, Matrix4f model) {
        Vector3f x = column(model, 0);
        Vector3f y = column(model, 1);
        Vector3f z = column(model, 2);
        // The cofactor columns give the inverse transpose up to the determinant.
        // Normalization removes its magnitude. Keep its sign for mirrored models.
        Vector3f nx = y.cross(z);
        Vector3f ny = z.cross(x);
        Vector3f nz = x.cross(y);
        float sign = x.dot(nx) < 0 ? -1 : 1;
        List<Vector3f> result = new ArrayList<>(normals.size());
        for (Vector3f n : normals) {
            Vector3f direction = nx.scale(n.x).add(ny.scale(n.y)).add(nz.scale(n.z));
            result.add(unitOrZero(direction).scale(sign));
        }
        return result;
    }

    private static Vector3f column(Matrix4f matrix, int i) {
        return new Vector3f(matrix.get(0, i), matrix.get(1, i), matrix.get(2, i));
    }

    private static Vector3f unitOrZero(Vector3f v) {
        float length = v.length();
        return length > 0 && Float.isFinite(length) ? v.scale(1 / length) : new Vector3f();
    }

    private static boolean validIndices(List<Integer> indices, int size) {
        for (int index : indices) {
            if (index < 0 || index >= size) {
                return false;
            }
        }
        return true;
    }
}
