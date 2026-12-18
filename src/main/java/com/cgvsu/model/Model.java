package com.cgvsu.model;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;

import java.util.ArrayList;
import java.util.Objects;

public class Model {

    public ArrayList<Vector3f> vertices = new ArrayList<>();
    public ArrayList<Vector2f> textureVertices = new ArrayList<>();
    public ArrayList<Vector3f> normals = new ArrayList<>();
    public ArrayList<Polygon> polygons = new ArrayList<>();

    private final ModelTransform transform;

    public Model() {
        this(new ModelTransform());
    }

    public Model(ModelTransform transform) {
        this.transform = Objects.requireNonNull(transform);
    }

    public ModelTransform getTransform() {
        return transform;
    }
}