package com.grafkom.viewing3d;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL20.*;

/**
 * Mengelola kompilasi, linking, dan uniform shader GLSL 330 Core.
 */
public class ShaderProgram {

    private final int programId;
    private final Map<String, Integer> uniformLocations = new HashMap<>();

    public ShaderProgram(String vertexResourcePath, String fragmentResourcePath) {
        String vertexSource = loadShaderSource(vertexResourcePath);
        String fragmentSource = loadShaderSource(fragmentResourcePath);

        int vertexId = compileShader(GL_VERTEX_SHADER, vertexSource, vertexResourcePath);
        int fragmentId = compileShader(GL_FRAGMENT_SHADER, fragmentSource, fragmentResourcePath);

        programId = glCreateProgram();
        glAttachShader(programId, vertexId);
        glAttachShader(programId, fragmentId);
        glLinkProgram(programId);

        if (glGetProgrami(programId, GL_LINK_STATUS) == GL_FALSE) {
            String log = glGetProgramInfoLog(programId);
            glDeleteShader(vertexId);
            glDeleteShader(fragmentId);
            glDeleteProgram(programId);
            throw new IllegalStateException("Gagal melakukan link shader program: " + log);
        }

        glDetachShader(programId, vertexId);
        glDetachShader(programId, fragmentId);
        glDeleteShader(vertexId);
        glDeleteShader(fragmentId);
    }

    private static String loadShaderSource(String resourcePath) {
        String normalized = resourcePath.startsWith("/") ? resourcePath : "/" + resourcePath;
        try (InputStream stream = ShaderProgram.class.getResourceAsStream(normalized)) {
            if (stream != null) {
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca resource shader: " + resourcePath, e);
        }

        Path fallback = Path.of("src/main/resources" + normalized);
        if (Files.exists(fallback)) {
            try {
                return Files.readString(fallback, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Gagal membaca file shader: " + fallback, e);
            }
        }

        throw new IllegalStateException("Shader tidak ditemukan: " + resourcePath);
    }

    private static int compileShader(int type, String source, String label) {
        int shaderId = glCreateShader(type);
        glShaderSource(shaderId, source);
        glCompileShader(shaderId);

        if (glGetShaderi(shaderId, GL_COMPILE_STATUS) == GL_FALSE) {
            String log = glGetShaderInfoLog(shaderId);
            glDeleteShader(shaderId);
            throw new IllegalStateException("Gagal kompilasi shader (" + label + "): " + log);
        }
        return shaderId;
    }

    private int getUniformLocation(String name) {
        return uniformLocations.computeIfAbsent(name, n -> glGetUniformLocation(programId, n));
    }

    public void bind() {
        glUseProgram(programId);
    }

    public void unbind() {
        glUseProgram(0);
    }

    public void setInt(String name, int value) {
        glUniform1i(getUniformLocation(name), value);
    }

    public void setFloat(String name, float value) {
        glUniform1f(getUniformLocation(name), value);
    }

    public void setBool(String name, boolean value) {
        glUniform1i(getUniformLocation(name), value ? 1 : 0);
    }

    public void setVec3(String name, Vector3f value) {
        glUniform3f(getUniformLocation(name), value.x, value.y, value.z);
    }

    public void setVec3(String name, float x, float y, float z) {
        glUniform3f(getUniformLocation(name), x, y, z);
    }

    public void setMat3(String name, Matrix3f matrix) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.mallocFloat(9);
            matrix.get(fb);
            glUniformMatrix3fv(getUniformLocation(name), false, fb);
        }
    }

    public void setMat4(String name, Matrix4f matrix) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.mallocFloat(16);
            matrix.get(fb);
            glUniformMatrix4fv(getUniformLocation(name), false, fb);
        }
    }

    public void cleanup() {
        glDeleteProgram(programId);
    }
}
