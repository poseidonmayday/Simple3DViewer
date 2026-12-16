package com.cgvsu.render_engine;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CameraManager {

    private final List<Camera> cameras = new ArrayList<>();
    private int activeIndex;
    private float moveStep = 0.5f;

    public CameraManager(Camera first) {
        add(first);
    }

    public void add(Camera camera) {
        Objects.requireNonNull(camera);

        if (cameras.contains(camera)) {
            throw new IllegalArgumentException("Camera already in scene");
        }

        cameras.add(camera);
        activeIndex = cameras.size() - 1;
    }

    public void fit(Model mesh, float aspect) {
        if (mesh.vertices.isEmpty() || !(aspect > 0)) return;

        // Получаем матрицу преобразования модели
        Matrix4f matrix = mesh.getTransform().getMatrix();

        // Переводим вершины из локальных координат в мировые
        List<Vector3f> worldVertices = new ArrayList<>();

        for (Vector3f vertex : mesh.vertices) {
            worldVertices.add(
                    GraphicConveyor.multiplyMatrix4ByVector3(matrix, vertex)
            );
        }

        Vector3f first = worldVertices.get(0);

        float left = first.x, right = first.x;
        float bottom = first.y, top = first.y;
        float back = first.z, front = first.z;

        for (Vector3f v : worldVertices) {
            left = Math.min(left, v.x);
            right = Math.max(right, v.x);
            bottom = Math.min(bottom, v.y);
            top = Math.max(top, v.y);
            back = Math.min(back, v.z);
            front = Math.max(front, v.z);
        }

        Vector3f center = new Vector3f(
                (left + right) / 2,
                (bottom + top) / 2,
                (back + front) / 2
        );

        float size = Math.max(
                front - back,
                Math.max(right - left, top - bottom)
        );

        if (size == 0) size = 1;

        moveStep = size / 10;

        float fov = 1;
        float slope = (float) Math.tan(fov / 2) * 0.82f;
        float eyeZ = front + size * 0.1f;

        // Подбираем расстояние до преобразованной модели
        for (Vector3f v : worldVertices) {
            float halfHeight = Math.max(
                    Math.abs(v.y - center.y),
                    Math.abs(v.x - center.x) / aspect
            );

            eyeZ = Math.max(eyeZ, v.z + halfHeight / slope);
        }

        Vector3f eye = new Vector3f(center.x, center.y, eyeZ);

        cameras.set(activeIndex, new Camera(
                eye,
                center,
                fov,
                aspect,
                size * 0.001f,
                eyeZ - back + 100 * size
        ));
    }

    public void move(float x, float y, float z) {
        Camera camera = active();

        Vector3f delta = new Vector3f(x, y, z).scale(moveStep);

        Vector3f offset = camera.getPosition()
                .add(delta)
                .sub(camera.getTarget());

        // A zero direction or one parallel to the up axis
        // cannot form a camera basis.
        if (offset.x == 0 && Math.abs(offset.z) < moveStep / 2) return;

        camera.movePosition(delta);
    }

    public Camera active() {
        return cameras.get(activeIndex);
    }

    public int activeIndex() {
        return activeIndex;
    }

    public int size() {
        return cameras.size();
    }

    public void select(int index) {
        activeIndex = Objects.checkIndex(index, cameras.size());
    }

    public boolean remove(int index) {
        Objects.checkIndex(index, cameras.size());

        if (cameras.size() == 1) {
            return false;
        }

        cameras.remove(index);

        // Keep the current camera, or select its next neighbor.
        if (index < activeIndex || activeIndex == cameras.size()) {
            activeIndex--;
        }

        return true;
    }
}