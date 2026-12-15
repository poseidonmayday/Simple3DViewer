package com.cgvsu.render_engine;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MeshProcessorTest {
    private static Model square() {
        Model model = new Model();
        model.vertices.addAll(List.of(new Vector3f(0, 0, 0), new Vector3f(1, 0, 0),
                new Vector3f(1, 1, 0), new Vector3f(0, 1, 0)));
        addFace(model, 0, 1, 2, 3);
        return model;
    }

    private static Polygon addFace(Model model, Integer... indices) {
        Polygon face = new Polygon();
        face.getVertexIndices().addAll(List.of(indices));
        model.polygons.add(face);
        return face;
    }

    @Test
    void quadPreservesWindingAndPerCornerUV() {
        Model source = square();
        for (int i = 0; i < 5; i++) {
            source.textureVertices.add(new Vector2f());
        }
        source.polygons.get(0).getTextureVertexIndices().addAll(List.of(3, 1, 4, 0));
        addFace(source, 0, 3, 2).getTextureVertexIndices().addAll(List.of(2, 1, 0));

        Model mesh = MeshProcessor.triangulate(source);
        assertEquals(3, mesh.polygons.size());
        assertEquals(List.of(0, 1, 2), mesh.polygons.get(0).getVertexIndices());
        assertEquals(List.of(0, 2, 3), mesh.polygons.get(1).getVertexIndices());
        assertEquals(List.of(3, 1, 4), mesh.polygons.get(0).getTextureVertexIndices());
        assertEquals(List.of(3, 4, 0), mesh.polygons.get(1).getTextureVertexIndices());
        assertEquals(List.of(2, 1, 0), mesh.polygons.get(2).getTextureVertexIndices());
        mesh.polygons.get(2).getVertexIndices().clear();
        assertEquals(List.of(0, 3, 2), source.polygons.get(1).getVertexIndices());
        assertEquals(4, source.polygons.get(0).getVertexIndices().size());
    }

    @Test
    void pentagonWithoutUVProducesThreeTriangles() {
        Model source = square();
        source.vertices.add(new Vector3f(-1, 0.5f, 0));
        source.polygons.get(0).getVertexIndices().add(4);
        Model mesh = MeshProcessor.triangulate(source);
        assertEquals(3, mesh.polygons.size());
        assertEquals(List.of(0, 3, 4), mesh.polygons.get(2).getVertexIndices());
        assertTrue(mesh.polygons.get(0).getTextureVertexIndices().isEmpty());
    }

    @Test
    void incompleteOrInvalidUVFallsBackToPlainColor() {
        Model source = square();
        source.textureVertices.add(new Vector2f());
        List<Integer> uv = source.polygons.get(0).getTextureVertexIndices();
        uv.addAll(List.of(0, 0, 0));
        assertTrue(MeshProcessor.triangulate(source).polygons.get(0).getTextureVertexIndices().isEmpty());
        uv.add(1);
        assertTrue(MeshProcessor.triangulate(source).polygons.get(0).getTextureVertexIndices().isEmpty());
    }

    @Test
    void rejectsBrokenGeometryBeforeDrawing() {
        Model source = square();
        addFace(source, 1, 2);
        assertThrows(IllegalArgumentException.class, () -> MeshProcessor.triangulate(source));
        source.polygons.get(1).getVertexIndices().add(4);
        assertThrows(IllegalArgumentException.class, () -> MeshProcessor.triangulate(source));
    }

    @Test
    void replacesUntrustedNormalsWithoutChangingSource() {
        Model source = square();
        source.normals.add(new Vector3f(0, 0, -1));
        source.polygons.get(0).getNormalIndices().addAll(List.of(0, 0, 0, 0));
        Model mesh = MeshProcessor.prepare(source);
        assertEquals(1, source.normals.size());
        assertEquals(-1, source.normals.get(0).z);
        assertEquals(4, mesh.normals.size());
        for (Vector3f normal : mesh.normals) {
            assertTrue(normal.equals(new Vector3f(0, 0, 1)));
        }
        assertEquals(List.of(0, 2, 3), mesh.polygons.get(1).getNormalIndices());
    }

    @Test
    void averagesUnitFaceNormalsEvenWhenAreasDiffer() {
        Model source = square();
        source.polygons.clear();
        source.vertices.add(new Vector3f(0, 0, 10));
        addFace(source, 0, 1, 2);
        addFace(source, 0, 4, 1);
        Vector3f shared = MeshProcessor.prepare(source).normals.get(0);
        assertEquals(1, shared.length(), 1e-6);
        assertEquals(0, shared.x, 1e-6);
        assertEquals(Math.sqrt(0.5), shared.y, 1e-6);
        assertEquals(shared.y, shared.z, 1e-6);
    }

    @Test
    void reversedWindingAndEditedGeometryAreRecomputed() {
        Model source = square();
        Model before = MeshProcessor.prepare(source);
        source.polygons.clear();
        addFace(source, 0, 2, 1);
        Model after = MeshProcessor.prepare(source);
        assertEquals(1, before.normals.get(0).z);
        assertEquals(-1, after.normals.get(0).z);
        assertEquals(0, after.normals.get(3).length());
        assertEquals(1, after.polygons.size());
    }

    @Test
    void degenerateAndOppositeFacesDoNotProduceNaN() {
        Model source = square();
        source.polygons.clear();
        addFace(source, 0, 0, 1);
        addFace(source, 0, 1, 2);
        addFace(source, 2, 1, 0);
        for (Vector3f normal : MeshProcessor.prepare(source).normals) {
            assertEquals(0, normal.length());
        }
    }
}
