package com.cgvsu.render_engine;

import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;

public final class CameraManager {
    private Camera camera;
    private float moveStep = 0.5f;

    public CameraManager(Camera camera) {
        this.camera = camera;
    }

    public void fit(Model mesh, float aspect) {
        if (mesh.vertices.isEmpty() || !(aspect > 0)) return;
        Vector3f first = mesh.vertices.get(0);
        float left = first.x, right = first.x, bottom = first.y, top = first.y;
        float back = first.z, front = first.z;
        for (Vector3f v : mesh.vertices) {
            left = Math.min(left, v.x);
            right = Math.max(right, v.x);
            bottom = Math.min(bottom, v.y);
            top = Math.max(top, v.y);
            back = Math.min(back, v.z);
            front = Math.max(front, v.z);
        }
        Vector3f center = new Vector3f((left + right) / 2, (bottom + top) / 2, (back + front) / 2);
        float size = Math.max(front - back, Math.max(right - left, top - bottom));
        if (size == 0) size = 1;
        moveStep = size / 10;
        float fov = 1;
        float slope = (float) Math.tan(fov / 2) * 0.82f;
        float eyeZ = front + size * 0.1f;
        // Keep every projected vertex inside the central 82% of the viewport.
        for (Vector3f v : mesh.vertices) {
            float halfHeight = Math.max(Math.abs(v.y - center.y), Math.abs(v.x - center.x) / aspect);
            eyeZ = Math.max(eyeZ, v.z + halfHeight / slope);
        }
        Vector3f eye = new Vector3f(center.x, center.y, eyeZ);
        camera = new Camera(eye, center, fov, aspect, size * 0.001f, eyeZ - back + 100 * size);
    }

    public void move(float x, float y, float z) {
        Vector3f delta = new Vector3f(x, y, z).scale(moveStep);
        Vector3f offset = camera.getPosition().add(delta).sub(camera.getTarget());
        // A zero direction or one parallel to the up axis cannot form a camera basis.
        if (offset.x == 0 && Math.abs(offset.z) < moveStep / 2) return;
        camera.movePosition(delta);
    }

    public Camera active() {
        return camera;
    }
}
