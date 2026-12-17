package com.cgvsu.model;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.objreader.ObjReader;
import com.cgvsu.objwriter.ObjWriter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelExportTest {
    private static final float EPS = 1e-5f;

    private static Model quad() {
        Model model = new Model();
        model.vertices.addAll(List.of(new Vector3f(1, 2, 3), new Vector3f(2, 2, 3),
                new Vector3f(2, 3, 3), new Vector3f(1, 3, 3)));
        model.textureVertices.addAll(List.of(new Vector2f(0, 0), new Vector2f(1, 0),
                new Vector2f(1, 1), new Vector2f(0, 1)));
        model.normals.add(new Vector3f(0, 0, 1));
        Polygon polygon = new Polygon();
        polygon.getVertexIndices().addAll(List.of(0, 1, 2, 3));
        polygon.getTextureVertexIndices().addAll(List.of(0, 1, 2, 3));
        polygon.getNormalIndices().addAll(List.of(0, 0, 0, 0));
        model.polygons.add(polygon);
        return model;
    }

    private static void assertVector(Vector3f v, float x, float y, float z) {
        assertEquals(x, v.x, EPS);
        assertEquals(y, v.y, EPS);
        assertEquals(z, v.z, EPS);
    }

    @Test
    void originalExportIgnoresTransformAndMakesIndependentCopy() {
        Model source = quad();
        source.getTransform().setTranslation(10, 20, 30);
        Model copy = ModelExport.forSaving(source, false);
        assertVector(copy.vertices.get(0), 1, 2, 3);
        assertEquals(ObjWriter.write(source), ObjWriter.write(copy));
        assertNotSame(source.getTransform(), copy.getTransform());
        assertVector(copy.getTransform().getTranslation(), 0, 0, 0);
        copy.vertices.get(0).x = 100;
        copy.textureVertices.get(0).x = 100;
        copy.normals.get(0).z = 100;
        copy.polygons.get(0).getVertexIndices().set(0, 1);
        assertVector(source.vertices.get(0), 1, 2, 3);
        assertEquals(0, source.textureVertices.get(0).x, EPS);
        assertVector(source.normals.get(0), 0, 0, 1);
        assertEquals(List.of(0, 1, 2, 3), source.polygons.get(0).getVertexIndices());
    }

    @Test
    void transformedExportAppliesScaleRotationAndTranslationOnce() {
        Model source = quad();
        source.getTransform().setScaling(2, 3, 1);
        source.getTransform().setRotation(0, 0, (float) (Math.PI / 2));
        source.getTransform().setTranslation(10, -4, 5);
        Model copy = ModelExport.forSaving(source, true);
        assertVector(copy.vertices.get(0), 4, -2, 8);
        assertVector(source.vertices.get(0), 1, 2, 3);
        assertVector(source.getTransform().getTranslation(), 10, -4, 5);
        assertVector(copy.getTransform().getScaling(), 1, 1, 1);
        assertVector(copy.getTransform().getRotation(), 0, 0, 0);
        assertVector(copy.getTransform().getTranslation(), 0, 0, 0);
        assertEquals(4, copy.polygons.get(0).getVertexIndices().size());
    }

    @Test
    void normalsUseInverseTransposeAndIgnoreTranslation() {
        Model source = quad();
        source.normals.set(0, new Vector3f(1, 1, 0));
        source.getTransform().setScaling(2, 1, 1);
        source.getTransform().setRotation(0, 0, (float) (Math.PI / 2));
        source.getTransform().setTranslation(10, -4, 5);
        Vector3f normal = ModelExport.forSaving(source, true).normals.get(0);
        assertVector(normal, (float) (-2 / Math.sqrt(5)), (float) (1 / Math.sqrt(5)), 0);
        assertEquals(1, normal.length(), EPS);
        assertVector(source.normals.get(0), 1, 1, 0);
    }

    @Test
    void reflectionReversesAllFaceIndicesTogether() {
        Model source = quad();
        source.getTransform().setScaling(-1, 1, 1);
        Model copy = ModelExport.forSaving(source, true);
        Polygon polygon = copy.polygons.get(0);
        assertVector(copy.vertices.get(0), -1, 2, 3);
        assertEquals(List.of(3, 2, 1, 0), polygon.getVertexIndices());
        assertEquals(List.of(3, 2, 1, 0), polygon.getTextureVertexIndices());
        assertEquals(List.of(0, 0, 0, 0), polygon.getNormalIndices());
        Vector3f a = copy.vertices.get(3), b = copy.vertices.get(2), c = copy.vertices.get(1);
        assertVector(b.sub(a).cross(c.sub(a)).normalize(), 0, 0, 1);
        assertVector(copy.normals.get(0), 0, 0, 1);
        assertEquals(List.of(0, 1, 2, 3), source.polygons.get(0).getVertexIndices());
    }

    @Test
    void transformedObjRoundTripPreservesGeometryAndFaceIndices() {
        Model source = quad();
        source.getTransform().setTranslation(10, 20, 30);
        Model copy = ModelExport.forSaving(source, true);
        Model loaded = ObjReader.read(ObjWriter.write(copy));
        assertEquals(4, loaded.vertices.size());
        assertVector(loaded.vertices.get(0), 11, 22, 33);
        assertEquals(4, loaded.textureVertices.size());
        assertEquals(1, loaded.normals.size());
        assertVector(loaded.normals.get(0), 0, 0, 1);
        assertEquals(1, loaded.polygons.size());
        assertEquals(copy.polygons.get(0).getVertexIndices(), loaded.polygons.get(0).getVertexIndices());
        assertEquals(copy.polygons.get(0).getTextureVertexIndices(), loaded.polygons.get(0).getTextureVertexIndices());
        assertEquals(copy.polygons.get(0).getNormalIndices(), loaded.polygons.get(0).getNormalIndices());
    }

    @Test
    void missingAndZeroNormalsAreSupported() {
        Model source = new Model();
        source.vertices.add(new Vector3f());
        assertTrue(ModelExport.forSaving(source, true).normals.isEmpty());
        source.normals.add(new Vector3f());
        assertVector(ModelExport.forSaving(source, true).normals.get(0), 0, 0, 0);
    }
}
