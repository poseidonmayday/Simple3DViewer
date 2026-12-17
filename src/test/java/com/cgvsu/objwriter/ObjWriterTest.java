package com.cgvsu.objwriter;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import com.cgvsu.objreader.ObjReader;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

public class ObjWriterTest {

    @Test
    public void testRoundTrip() throws Exception {
        Model original = new Model();
        original.vertices.add(new Vector3f(1.0f, 2.0f, 3.0f));
        original.vertices.add(new Vector3f(4.0f, 5.0f, 6.0f));
        original.vertices.add(new Vector3f(7.0f, 8.0f, 9.0f));

        original.textureVertices.add(new Vector2f(0.1f, 0.2f));
        original.textureVertices.add(new Vector2f(0.3f, 0.4f));
        original.textureVertices.add(new Vector2f(0.5f, 0.6f));

        original.normals.add(new Vector3f(0.0f, 1.0f, 0.0f));
        original.normals.add(new Vector3f(0.0f, 1.0f, 0.0f));
        original.normals.add(new Vector3f(0.0f, 1.0f, 0.0f));

        Polygon p = new Polygon();
        p.setVertexIndices(new ArrayList<>(Arrays.asList(0, 1, 2)));
        p.setTextureVertexIndices(new ArrayList<>(Arrays.asList(0, 1, 2)));
        p.setNormalIndices(new ArrayList<>(Arrays.asList(0, 1, 2)));
        original.polygons.add(p);

        String written = ObjWriter.write(original);
        Model loaded = ObjReader.read(written);

        Assertions.assertEquals(original.vertices.size(), loaded.vertices.size());
        Assertions.assertEquals(original.textureVertices.size(), loaded.textureVertices.size());
        Assertions.assertEquals(original.normals.size(), loaded.normals.size());
        Assertions.assertEquals(original.polygons.size(), loaded.polygons.size());

        Assertions.assertEquals(original.vertices.get(0).x, loaded.vertices.get(0).x, 1e-6f);
        Assertions.assertEquals(original.vertices.get(0).y, loaded.vertices.get(0).y, 1e-6f);
        Assertions.assertEquals(original.vertices.get(0).z, loaded.vertices.get(0).z, 1e-6f);
    }

    @Test
    public void testWriteFormat() {
        Model model = new Model();
        model.vertices.add(new Vector3f(1.0f, 2.0f, 3.0f));
        model.vertices.add(new Vector3f(4.0f, 5.0f, 6.0f));
        model.vertices.add(new Vector3f(7.0f, 8.0f, 9.0f));

        Polygon p = new Polygon();
        p.setVertexIndices(new ArrayList<>(Arrays.asList(0, 1, 2)));
        model.polygons.add(p);

        String result = ObjWriter.write(model);
        Assertions.assertTrue(result.contains("v 1.0 2.0 3.0"));
        Assertions.assertTrue(result.contains("f 1 2 3"));
    }
}