package com.grafkom.viewing3d;

import org.joml.Matrix4f;

/**
 * Mengelola matriks proyeksi perspektif 3D.
 */
public class PerspectiveProjection {

    private float fovDegrees;
    private float aspect;
    private float near;
    private float far;

    public PerspectiveProjection(float fovDegrees, float aspect, float near, float far) {
        this.fovDegrees = fovDegrees;
        this.aspect = aspect;
        this.near = near;
        this.far = far;
    }

    public void setAspect(float aspect) {
        this.aspect = Math.max(0.1f, aspect);
    }

    public void setFovDegrees(float fovDegrees) {
        this.fovDegrees = fovDegrees;
    }

    public Matrix4f getProjectionMatrix() {
        return new Matrix4f().perspective((float) Math.toRadians(fovDegrees), aspect, near, far);
    }
}
