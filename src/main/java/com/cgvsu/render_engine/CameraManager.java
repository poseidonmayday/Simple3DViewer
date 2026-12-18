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

        Matrix4f matrix = mesh.getTransform().getMatrix();
        List<Vector3f> worldVertices = new ArrayList<>();
        for (Vector3f vertex : mesh.vertices) {
            worldVertices.add(GraphicConveyor.multiplyMatrix4ByVector3(matrix, vertex));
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
        float size = Math.max(front - back, Math.max(right - left, top - bottom));
        if (size == 0) size = 1;
        moveStep = size / 10;
        float fov = 1;
        float slope = (float) Math.tan(fov / 2) * 0.82f;
        float eyeZ = front + size * 0.1f;
        for (Vector3f v : worldVertices) {
            float halfHeight = Math.max(Math.abs(v.y - center.y), Math.abs(v.x - center.x) / aspect);
            eyeZ = Math.max(eyeZ, v.z + halfHeight / slope);
        }
        Vector3f eye = new Vector3f(center.x, center.y, eyeZ);
        cameras.set(activeIndex, new Camera(eye, center, fov, aspect, size * 0.001f, eyeZ - back + 100 * size));
    }

    public void move(float x, float y, float z) {
        Camera camera = active();
        Vector3f delta = new Vector3f(x, y, z).scale(moveStep);
        Vector3f offset = camera.getPosition().add(delta).sub(camera.getTarget());
        if (offset.x == 0 && Math.abs(offset.z) < moveStep / 2) return;
        camera.movePosition(delta);
    }

    // Вращение активной камеры вокруг target. Углы задаются в радианах.
    public void orbit(float deltaYaw, float deltaPitch) {
        if (!Float.isFinite(deltaYaw) || !Float.isFinite(deltaPitch)) {
            throw new IllegalArgumentException("Orbit angles must be finite");
        }
        if (deltaYaw == 0 && deltaPitch == 0) return;

        Camera camera = active();
        Vector3f target = camera.getTarget();
        Vector3f offset = camera.getPosition().sub(target);
        double radius = Math.hypot(Math.hypot(offset.x, offset.z), offset.y);
        if (!(radius > 0) || !Double.isFinite(radius)) return;

        double yaw = Math.atan2(offset.x, offset.z) + deltaYaw;
        double pitch = Math.atan2(offset.y, Math.hypot(offset.x, offset.z)) + deltaPitch;
        // Не допускаем совпадения направления камеры с вертикальной осью.
        double limit = Math.toRadians(89);
        pitch = Math.max(-limit, Math.min(limit, pitch));

        double horizontal = radius * Math.cos(pitch);
        Vector3f position = new Vector3f(
                (float) (target.x + horizontal * Math.sin(yaw)),
                (float) (target.y + radius * Math.sin(pitch)),
                (float) (target.z + horizontal * Math.cos(yaw))
        );
        camera.setPosition(position);
    }

    // Изменяем расстояние до target, не меняя направление взгляда.
    public void zoom(float factor) {
        if (!Float.isFinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("Zoom factor must be positive and finite");
        }
        if (factor == 1) return;

        Camera camera = active();
        Vector3f target = camera.getTarget();
        Vector3f offset = camera.getPosition().sub(target);
        Vector3f position = target.add(offset.scale(factor));
        Vector3f newOffset = position.sub(target);

        // Не позволяем камере совпасть с target или потерять базис.
        float distance = newOffset.length();
        if (!(distance > 0) || !Float.isFinite(distance)) return;
        if (newOffset.x == 0 && newOffset.z == 0) return;

        camera.setPosition(position);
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
        if (index < activeIndex || activeIndex == cameras.size()) {
            activeIndex--;
        }
        return true;
    }
}
