package com.cgvsu.objwriter;

import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

import java.util.ArrayList;

public class ObjWriter {

    public static String write(Model model) {
        if (model == null) {
            throw new IllegalArgumentException("Model cannot be null");
        }

        StringBuilder sb = new StringBuilder();

        for (var v : model.vertices) {
            sb.append("v ")
                    .append(v.x).append(' ')
                    .append(v.y).append(' ')
                    .append(v.z).append('\n');
        }

        if (!model.textureVertices.isEmpty()) {
            for (var vt : model.textureVertices) {
                sb.append("vt ")
                        .append(vt.x).append(' ')
                        .append(vt.y).append('\n');
            }
        }

        if (!model.normals.isEmpty()) {
            for (var vn : model.normals) {
                sb.append("vn ")
                        .append(vn.x).append(' ')
                        .append(vn.y).append(' ')
                        .append(vn.z).append('\n');
            }
        }

        for (Polygon p : model.polygons) {
            sb.append("f");

            ArrayList<Integer> vi = p.getVertexIndices();
            ArrayList<Integer> ti = p.getTextureVertexIndices();
            ArrayList<Integer> ni = p.getNormalIndices();

            boolean hasTex = ti != null && !ti.isEmpty();
            boolean hasNorm = ni != null && !ni.isEmpty();

            for (int i = 0; i < vi.size(); i++) {
                int v = vi.get(i) + 1;
                if (hasTex && hasNorm) {
                    sb.append(' ').append(v)
                            .append('/').append(ti.get(i) + 1)
                            .append('/').append(ni.get(i) + 1);
                } else if (hasTex) {
                    sb.append(' ').append(v).append('/').append(ti.get(i) + 1);
                } else if (hasNorm) {
                    sb.append(' ').append(v).append("//").append(ni.get(i) + 1);
                } else {
                    sb.append(' ').append(v);
                }
            }
            sb.append('\n');
        }

        return sb.toString();
    }
}