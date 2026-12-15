package com.grafkom.viewing3d;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Kamera orbital 3D yang mengelilingi titik target menggunakan koordinat sferis.
 */
public class Camera3D {

    private final Vector3f target = new Vector3f(0.0f, 0.0f, 0.0f);
    private float yawDegrees;
    private float pitchDegrees;
    private float distance;

    private final float defaultYaw;
    private final float defaultPitch;
    private final float defaultDistance;

    public Camera3D(float yawDegrees, float pitchDegrees, float distance) {
        this.yawDegrees = yawDegrees;
        this.pitchDegrees = pitchDegrees;
        this.distance = distance;
        this.defaultYaw = yawDegrees;
        this.defaultPitch = pitchDegrees;
        this.defaultDistance = distance;
    }

    public void setTarget(float x, float y, float z) {
        target.set(x, y, z);
    }

    public void setSpherical(float yawDegrees, float pitchDegrees, float distance) {
        this.yawDegrees = yawDegrees;
        this.pitchDegrees = Math.max(-85.0f, Math.min(85.0f, pitchDegrees));
        this.distance = Math.max(1.2f, Math.min(30.0f, distance));
    }

    public void orbit(float deltaYaw, float deltaPitch) {
        yawDegrees += deltaYaw;
        pitchDegrees = Math.max(-85.0f, Math.min(85.0f, pitchDegrees + deltaPitch));
    }

    public void zoom(float delta) {
        distance = Math.max(1.2f, Math.min(30.0f, distance - delta));
    }

    public void reset() {
        yawDegrees = defaultYaw;
        pitchDegrees = defaultPitch;
        distance = defaultDistance;
    }

    public Vector3f getPosition() {
        double yawRad = Math.toRadians(yawDegrees);
        double pitchRad = Math.toRadians(pitchDegrees);
        float cosPitch = (float) Math.cos(pitchRad);

        float x = target.x + distance * cosPitch * (float) Math.sin(yawRad);
        float y = target.y + distance * (float) Math.sin(pitchRad);
        float z = target.z + distance * cosPitch * (float) Math.cos(yawRad);
        return new Vector3f(x, y, z);
    }

    public Matrix4f getViewMatrix() {
        Vector3f pos = getPosition();
        return new Matrix4f().lookAt(pos, target, new Vector3f(0.0f, 1.0f, 0.0f));
    }
}
