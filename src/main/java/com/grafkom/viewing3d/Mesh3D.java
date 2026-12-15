package com.grafkom.viewing3d;

import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Representasi objek geometri 3D berbasis VAO, VBO, dan EBO
 * dengan atribut posisi (3), normal (3), dan koordinat UV (2).
 */
public class Mesh3D {

    private static final int STRIDE_FLOATS = 8;

    private final int vaoId;
    private final int vboId;
    private final int eboId;
    private final int indexCount;

    public Mesh3D(float[] vertices, int[] indices) {
        this.indexCount = indices.length;

        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        FloatBuffer vertexBuffer = MemoryUtil.memAllocFloat(vertices.length);
        vertexBuffer.put(vertices).flip();
        vboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferData(GL_ARRAY_BUFFER, vertexBuffer, GL_STATIC_DRAW);
        MemoryUtil.memFree(vertexBuffer);

        IntBuffer indexBuffer = MemoryUtil.memAllocInt(indices.length);
        indexBuffer.put(indices).flip();
        eboId = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indexBuffer, GL_STATIC_DRAW);
        MemoryUtil.memFree(indexBuffer);

        int strideBytes = STRIDE_FLOATS * Float.BYTES;
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, strideBytes, 0L);

        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 3, GL_FLOAT, false, strideBytes, 3L * Float.BYTES);

        glEnableVertexAttribArray(2);
        glVertexAttribPointer(2, 2, GL_FLOAT, false, strideBytes, 6L * Float.BYTES);

        glBindVertexArray(0);
    }

    public void render() {
        glBindVertexArray(vaoId);
        glDrawElements(GL_TRIANGLES, indexCount, GL_UNSIGNED_INT, 0L);
        glBindVertexArray(0);
    }

    public void cleanup() {
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);
        glDeleteVertexArrays(vaoId);
    }

    public static Mesh3D createUvSphere(float radius, int stacks, int sectors) {
        List<Float> verts = new ArrayList<>();
        List<Integer> inds = new ArrayList<>();

        for (int i = 0; i <= stacks; i++) {
            double phi = Math.PI / 2.0 - i * Math.PI / stacks;
            float cosPhi = (float) Math.cos(phi);
            float sinPhi = (float) Math.sin(phi);

            for (int j = 0; j <= sectors; j++) {
                double theta = j * 2.0 * Math.PI / sectors;
                float sinTheta = (float) Math.sin(theta);
                float cosTheta = (float) Math.cos(theta);

                float nx = cosPhi * sinTheta;
                float ny = sinPhi;
                float nz = cosPhi * cosTheta;

                float x = radius * nx;
                float y = radius * ny;
                float z = radius * nz;

                float u = (float) j / sectors;
                float v = (float) i / stacks;

                verts.add(x);
                verts.add(y);
                verts.add(z);
                verts.add(nx);
                verts.add(ny);
                verts.add(nz);
                verts.add(u);
                verts.add(v);
            }
        }

        for (int i = 0; i < stacks; i++) {
            int k1 = i * (sectors + 1);
            int k2 = k1 + sectors + 1;

            for (int j = 0; j < sectors; j++, k1++, k2++) {
                if (i != 0) {
                    inds.add(k1);
                    inds.add(k2);
                    inds.add(k1 + 1);
                }
                if (i != stacks - 1) {
                    inds.add(k1 + 1);
                    inds.add(k2);
                    inds.add(k2 + 1);
                }
            }
        }

        return new Mesh3D(toFloatArray(verts), toIntArray(inds));
    }

    public static Mesh3D createCube(float size) {
        float h = size * 0.5f;
        float[] vertices = {
            // Depan (+Z)
            -h, -h,  h,  0f,  0f,  1f, 0f, 0f,
             h, -h,  h,  0f,  0f,  1f, 1f, 0f,
             h,  h,  h,  0f,  0f,  1f, 1f, 1f,
            -h,  h,  h,  0f,  0f,  1f, 0f, 1f,
            // Belakang (-Z)
             h, -h, -h,  0f,  0f, -1f, 0f, 0f,
            -h, -h, -h,  0f,  0f, -1f, 1f, 0f,
            -h,  h, -h,  0f,  0f, -1f, 1f, 1f,
             h,  h, -h,  0f,  0f, -1f, 0f, 1f,
            // Kiri (-X)
            -h, -h, -h, -1f,  0f,  0f, 0f, 0f,
            -h, -h,  h, -1f,  0f,  0f, 1f, 0f,
            -h,  h,  h, -1f,  0f,  0f, 1f, 1f,
            -h,  h, -h, -1f,  0f,  0f, 0f, 1f,
            // Kanan (+X)
             h, -h,  h,  1f,  0f,  0f, 0f, 0f,
             h, -h, -h,  1f,  0f,  0f, 1f, 0f,
             h,  h, -h,  1f,  0f,  0f, 1f, 1f,
             h,  h,  h,  1f,  0f,  0f, 0f, 1f,
            // Atas (+Y)
            -h,  h,  h,  0f,  1f,  0f, 0f, 0f,
             h,  h,  h,  0f,  1f,  0f, 1f, 0f,
             h,  h, -h,  0f,  1f,  0f, 1f, 1f,
            -h,  h, -h,  0f,  1f,  0f, 0f, 1f,
            // Bawah (-Y)
            -h, -h, -h,  0f, -1f,  0f, 0f, 0f,
             h, -h, -h,  0f, -1f,  0f, 1f, 0f,
             h, -h,  h,  0f, -1f,  0f, 1f, 1f,
            -h, -h,  h,  0f, -1f,  0f, 0f, 1f
        };

        int[] indices = new int[36];
        for (int face = 0; face < 6; face++) {
            int vBase = face * 4;
            int iBase = face * 6;
            indices[iBase] = vBase;
            indices[iBase + 1] = vBase + 1;
            indices[iBase + 2] = vBase + 2;
            indices[iBase + 3] = vBase;
            indices[iBase + 4] = vBase + 2;
            indices[iBase + 5] = vBase + 3;
        }
        return new Mesh3D(vertices, indices);
    }

    public static Mesh3D createPlane(float size, float uvRepeat) {
        float h = size * 0.5f;
        float[] vertices = {
            -h, 0f,  h, 0f, 1f, 0f, 0f,       0f,
             h, 0f,  h, 0f, 1f, 0f, uvRepeat, 0f,
             h, 0f, -h, 0f, 1f, 0f, uvRepeat, uvRepeat,
            -h, 0f, -h, 0f, 1f, 0f, 0f,       uvRepeat
        };
        int[] indices = {0, 1, 2, 0, 2, 3};
        return new Mesh3D(vertices, indices);
    }

    private static float[] toFloatArray(List<Float> list) {
        float[] arr = new float[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] arr = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }
}
