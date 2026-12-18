package com.cgvsu.render_engine;

import com.cgvsu.math.Matrix4f;
import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.math.Vector4f;

public class GraphicConveyor {

    public static Matrix4f rotateScaleTranslate() {
        return Matrix4f.identity();
    }

    public static Matrix4f lookAt(Vector3f eye, Vector3f target) {
        return lookAt(eye, target, new Vector3f(0, 1, 0));
    }

    public static Matrix4f lookAt(
            Vector3f eye,
            Vector3f target,
            Vector3f up) {

        Vector3f resultZ = target.sub(eye).normalize();
        Vector3f resultX = resultZ.cross(up).normalize();
        Vector3f resultY = resultX.cross(resultZ).normalize();

        return new Matrix4f(new float[][]{
                {resultX.x, resultX.y, resultX.z, -resultX.dot(eye)},
                {resultY.x, resultY.y, resultY.z, -resultY.dot(eye)},
                {resultZ.x, resultZ.y, resultZ.z, -resultZ.dot(eye)},
                {0, 0, 0, 1}
        });
    }

    public static Matrix4f perspective(
            float fov,
            float aspectRatio,
            float nearPlane,
            float farPlane) {

        float tangent = (float) (1.0 / Math.tan(fov / 2));

        return new Matrix4f(new float[][]{
                {tangent / aspectRatio, 0, 0, 0},
                {0, tangent, 0, 0},
                {0, 0, (farPlane + nearPlane) / (farPlane - nearPlane), 2 * nearPlane * farPlane / (nearPlane - farPlane)},
                {0, 0, 1, 0}
        });
    }

    public static Vector3f multiplyMatrix4ByVector3(
            Matrix4f matrix,
            Vector3f vertex) {

        Vector4f vector = new Vector4f(vertex, 1);
        Vector4f result = matrix.multiply(vector);

        return result.toVector3f();
    }

    public static Vector2f vertexToPoint(
            Vector3f vertex,
            int width,
            int height) {

        float x = vertex.x * width + width / 2.0f;
        float y = -vertex.y * height + height / 2.0f;

        return new Vector2f(x, y);
    }
}