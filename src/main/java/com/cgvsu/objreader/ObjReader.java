package com.cgvsu.objreader;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;

public class ObjReader {

    private static final String OBJ_VERTEX_TOKEN = "v";
    private static final String OBJ_TEXTURE_TOKEN = "vt";
    private static final String OBJ_NORMAL_TOKEN = "vn";
    private static final String OBJ_FACE_TOKEN = "f";

    public static Model read(String fileContent) {
        if (fileContent == null) {
            throw new IllegalArgumentException("OBJ file content cannot be null.");
        }

        Model result = new Model();

        int lineInd = 0;
        try (Scanner scanner = new Scanner(fileContent)) {
            while (scanner.hasNextLine()) {
                final String line = scanner.nextLine();
                ++lineInd;

                String trimmedLine = line.trim();

                if (trimmedLine.isEmpty() || trimmedLine.startsWith("#")) {
                    continue;
                }

                int commentIndex = trimmedLine.indexOf('#');
                if (commentIndex >= 0) {
                    trimmedLine = trimmedLine.substring(0, commentIndex).trim();
                }

                if (trimmedLine.isEmpty()) {
                    continue;
                }

                ArrayList<String> wordsInLine =
                        new ArrayList<>(Arrays.asList(trimmedLine.split("\\s+")));

                final String token = wordsInLine.remove(0);

                switch (token) {
                    case OBJ_VERTEX_TOKEN ->
                            result.vertices.add(parseVertex(wordsInLine, lineInd));
                    case OBJ_TEXTURE_TOKEN ->
                            result.textureVertices.add(parseTextureVertex(wordsInLine, lineInd));
                    case OBJ_NORMAL_TOKEN ->
                            result.normals.add(parseNormal(wordsInLine, lineInd));
                    case OBJ_FACE_TOKEN ->
                            result.polygons.add(parseFace(
                                    wordsInLine,
                                    lineInd,
                                    result.vertices.size(),
                                    result.textureVertices.size(),
                                    result.normals.size()
                            ));
                    default -> {
                        // Остальные OBJ-инструкции не используются приложением.
                    }
                }
            }
        }

        return result;
    }

    protected static Vector3f parseVertex(
            final ArrayList<String> wordsInLineWithoutToken,
            int lineInd
    ) {
        if (wordsInLineWithoutToken.size() != 3) {
            throw new ObjReaderException(
                    wordsInLineWithoutToken.size() < 3
                            ? "Too few vertex arguments."
                            : "Too many vertex arguments.",
                    lineInd
            );
        }

        try {
            float x = Float.parseFloat(wordsInLineWithoutToken.get(0));
            float y = Float.parseFloat(wordsInLineWithoutToken.get(1));
            float z = Float.parseFloat(wordsInLineWithoutToken.get(2));

            return new Vector3f(x, y, z);

        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse float value.", lineInd);
        }
    }

    protected static Vector2f parseTextureVertex(
            final ArrayList<String> wordsInLineWithoutToken,
            int lineInd
    ) {
        try {
            float x = Float.parseFloat(wordsInLineWithoutToken.get(0));
            float y = Float.parseFloat(wordsInLineWithoutToken.get(1));

            checkFinite(x, lineInd);
            checkFinite(y, lineInd);

            return new Vector2f(x, y);

        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse float value.", lineInd);
        } catch (IndexOutOfBoundsException e) {
            throw new ObjReaderException("Too few texture vertex arguments.", lineInd);
        }
    }

    protected static Vector3f parseNormal(
            final ArrayList<String> wordsInLineWithoutToken,
            int lineInd
    ) {
        try {
            float x = Float.parseFloat(wordsInLineWithoutToken.get(0));
            float y = Float.parseFloat(wordsInLineWithoutToken.get(1));
            float z = Float.parseFloat(wordsInLineWithoutToken.get(2));

            checkFinite(x, lineInd);
            checkFinite(y, lineInd);
            checkFinite(z, lineInd);

            return new Vector3f(x, y, z);

        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse float value.", lineInd);
        } catch (IndexOutOfBoundsException e) {
            throw new ObjReaderException("Too few normal arguments.", lineInd);
        }
    }

    protected static Polygon parseFace(
            final ArrayList<String> wordsInLineWithoutToken,
            int lineInd
    ) {
        return parseFace(wordsInLineWithoutToken, lineInd, -1, -1, -1);
    }

    private static Polygon parseFace(
            final ArrayList<String> wordsInLineWithoutToken,
            int lineInd,
            int vertexCount,
            int textureCount,
            int normalCount
    ) {
        if (wordsInLineWithoutToken.size() < 3) {
            throw new ObjReaderException("A face must contain at least three vertices.", lineInd);
        }

        ArrayList<Integer> vertexIndices = new ArrayList<>();
        ArrayList<Integer> textureIndices = new ArrayList<>();
        ArrayList<Integer> normalIndices = new ArrayList<>();

        boolean hasTexture = false;
        boolean hasNormal = false;

        for (String word : wordsInLineWithoutToken) {
            String[] parts = word.split("/", -1);

            if (parts.length > 3 || parts[0].isEmpty()) {
                throw new ObjReaderException("Invalid face element.", lineInd);
            }

            try {
                int vertexIndex = parseIndex(parts[0], vertexCount, lineInd);
                vertexIndices.add(vertexIndex);

                if (parts.length >= 2 && !parts[1].isEmpty()) {
                    int textureIndex = parseIndex(parts[1], textureCount, lineInd);
                    textureIndices.add(textureIndex);
                    hasTexture = true;
                } else if (parts.length >= 2) {
                    textureIndices.add(-1);
                }

                if (parts.length == 3 && !parts[2].isEmpty()) {
                    int normalIndex = parseIndex(parts[2], normalCount, lineInd);
                    normalIndices.add(normalIndex);
                    hasNormal = true;
                } else if (parts.length == 3) {
                    normalIndices.add(-1);
                }

            } catch (NumberFormatException e) {
                throw new ObjReaderException("Failed to parse face index.", lineInd);
            }
        }

        if (hasTexture && textureIndices.size() != vertexIndices.size()) {
            throw new ObjReaderException("Invalid texture indices in face.", lineInd);
        }

        if (hasNormal && normalIndices.size() != vertexIndices.size()) {
            throw new ObjReaderException("Invalid normal indices in face.", lineInd);
        }

        if (!hasTexture) {
            textureIndices.clear();
        } else if (textureIndices.contains(-1)) {
            throw new ObjReaderException("Incomplete texture indices in face.", lineInd);
        }

        if (!hasNormal) {
            normalIndices.clear();
        } else if (normalIndices.contains(-1)) {
            throw new ObjReaderException("Incomplete normal indices in face.", lineInd);
        }

        Polygon polygon = new Polygon();
        polygon.setVertexIndices(vertexIndices);
        polygon.setTextureVertexIndices(textureIndices);
        polygon.setNormalIndices(normalIndices);

        return polygon;
    }

    protected static void parseFaceWord(
            String wordInLine,
            ArrayList<Integer> onePolygonVertexIndices,
            ArrayList<Integer> onePolygonTextureVertexIndices,
            ArrayList<Integer> onePolygonNormalIndices,
            int lineInd
    ) {
        String[] parts = wordInLine.split("/", -1);

        if (parts.length > 3 || parts[0].isEmpty()) {
            throw new ObjReaderException("Invalid face element.", lineInd);
        }

        try {
            onePolygonVertexIndices.add(Integer.parseInt(parts[0]) - 1);

            if (parts.length >= 2 && !parts[1].isEmpty()) {
                onePolygonTextureVertexIndices.add(Integer.parseInt(parts[1]) - 1);
            }

            if (parts.length == 3 && !parts[2].isEmpty()) {
                onePolygonNormalIndices.add(Integer.parseInt(parts[2]) - 1);
            }

        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse int value.", lineInd);
        }
    }

    private static int parseIndex(String value, int count, int lineInd) {
        int index = Integer.parseInt(value);

        if (index == 0) {
            throw new ObjReaderException("OBJ indices cannot be zero.", lineInd);
        }

        int result = index > 0 ? index - 1 : count + index;

        if (result < 0 || (count >= 0 && result >= count)) {
            throw new ObjReaderException("Face index is out of range.", lineInd);
        }

        return result;
    }

    private static void checkFinite(float value, int lineInd) {
        if (!Float.isFinite(value)) {
            throw new ObjReaderException("Vertex values must be finite.", lineInd);
        }
    }
}
