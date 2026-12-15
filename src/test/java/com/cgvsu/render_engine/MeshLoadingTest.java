package com.cgvsu.render_engine;

import com.cgvsu.model.Model;
import com.cgvsu.objreader.ObjReader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MeshLoadingTest {
    private static final String TRIANGLE = """
            v 0 0 0
            v 1 0 0
            v 0 1 0
            vt 0 0
            vt 1 0
            vt 0 1
            vn 0 0 -1
            """;

    @Test
    void acceptsAllFourObjFaceFormatsAndRecomputesNormals() {
        for (String face : List.of("1 2 3", "1/1 2/2 3/3", "1//1 2//1 3//1", "1/1/1 2/2/1 3/3/1")) {
            Model model = MeshProcessor.prepare(ObjReader.read(TRIANGLE + "f " + face));
            assertEquals(1, model.polygons.size());
            var triangle = model.polygons.get(0);
            assertEquals(face.startsWith("1/1") ? List.of(0, 1, 2) : List.of(),
                    triangle.getTextureVertexIndices(), face);
            assertEquals(List.of(0, 1, 2), triangle.getNormalIndices());
            for (var normal : model.normals) assertEquals(1, normal.z, face);
        }
    }

    @Test
    void loadsPositionsAlone() {
        Model model = MeshProcessor.prepare(ObjReader.read("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 3"));
        assertTrue(model.textureVertices.isEmpty());
        assertEquals(3, model.normals.size());
        assertEquals(1, model.normals.get(0).z);
    }

    @Test
    void rejectsPartiallyIndexedFacesAndNonFinitePositions() {
        assertThrows(IllegalArgumentException.class, () -> ObjReader.read(TRIANGLE + "f 1/1 2/2 3"));
        assertThrows(IllegalArgumentException.class, () -> ObjReader.read(TRIANGLE + "f 1//1 2//1 3"));
        Model invalid = ObjReader.read(TRIANGLE + "v NaN 0 0\nf 1 2 4");
        assertThrows(IllegalArgumentException.class, () -> MeshProcessor.prepare(invalid));
    }

    @Test
    void preparesObjWithIndependentUVAndWrongNormalsForRendering() {
        Model source = ObjReader.read("""
                v 0 0 0
                v 1 0 0
                v 1 1 0
                v 0 1 0
                vt 1 1
                vt 0 1
                vt 0 0
                vt 1 0
                vn 0 0 -1
                f 1/3/1 2/4/1 3/1/1 4/2/1
                """);
        Model mesh = MeshProcessor.prepare(source);

        assertEquals(1, source.polygons.size());
        assertEquals(-1, source.normals.get(0).z);
        assertEquals(2, mesh.polygons.size());
        assertEquals(List.of(2, 3, 0), mesh.polygons.get(0).getTextureVertexIndices());
        assertEquals(List.of(2, 0, 1), mesh.polygons.get(1).getTextureVertexIndices());
        assertEquals(List.of(0, 2, 3), mesh.polygons.get(1).getNormalIndices());
        assertEquals(4, mesh.normals.size());
        assertEquals(1, mesh.normals.get(0).z);
    }
}
