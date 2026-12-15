package com.grafkom.viewing3d;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Aplikasi pengujian Minggu 11 untuk membandingkan model pencahayaan
 * Phong vs Blinn-Phong serta mode Flat vs Smooth Shading.
 */
public class Week11ShadingApp {

    private static final int WIDTH = 1024;
    private static final int HEIGHT = 720;

    private boolean useBlinnPhong = true;
    private boolean useFlatShading = false;
    private boolean dragging = false;
    private double lastMouseX;
    private double lastMouseY;

    public static void main(String[] args) {
        new Week11ShadingApp().run();
    }

    public void run() {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Gagal inisialisasi GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_SAMPLES, 4);

        long window = glfwCreateWindow(WIDTH, HEIGHT, "Week 11 - Phong/Blinn-Phong & Flat/Smooth Shading", NULL, NULL);
        if (window == NULL) {
            glfwTerminate();
            throw new IllegalStateException("Gagal membuat jendela GLFW");
        }

        Camera3D camera = new Camera3D(24.0f, 18.0f, 3.6f);
        PerspectiveProjection projection = new PerspectiveProjection(45.0f, (float) WIDTH / HEIGHT, 0.1f, 50.0f);

        glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (action != GLFW_PRESS) {
                return;
            }
            if (key == GLFW_KEY_ESCAPE) {
                glfwSetWindowShouldClose(win, true);
            } else if (key == GLFW_KEY_B) {
                useBlinnPhong = !useBlinnPhong;
                updateTitle(win);
            } else if (key == GLFW_KEY_F) {
                useFlatShading = !useFlatShading;
                updateTitle(win);
            } else if (key == GLFW_KEY_R) {
                camera.reset();
            }
        });

        glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
            if (button == GLFW_MOUSE_BUTTON_LEFT) {
                dragging = (action == GLFW_PRESS);
            }
        });

        glfwSetCursorPosCallback(window, (win, xpos, ypos) -> {
            if (dragging) {
                double dx = xpos - lastMouseX;
                double dy = ypos - lastMouseY;
                camera.orbit((float) (-dx * 0.4), (float) (dy * 0.4));
            }
            lastMouseX = xpos;
            lastMouseY = ypos;
        });

        glfwSetScrollCallback(window, (win, xoffset, yoffset) -> camera.zoom((float) (yoffset * 0.3)));

        glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
            if (w > 0 && h > 0) {
                glViewport(0, 0, w, h);
                projection.setAspect((float) w / h);
            }
        });

        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        GL.createCapabilities();
        updateTitle(window);

        HSRManager hsr = new HSRManager();
        hsr.apply();

        ShaderProgram shader = new ShaderProgram("/shaders/visual_realism.vert", "/shaders/visual_realism.frag");
        Mesh3D sphere = Mesh3D.createUvSphere(1.0f, 20, 28);
        Texture2D dummyTexture = Texture2D.createCheckerboard(64, 4, 0xFFFFFFFF, 0xFFCCCCCC);

        Vector3f lightPos = new Vector3f(2.6f, 3.0f, 3.2f);
        Matrix4f model = new Matrix4f();
        Matrix3f normalMatrix = new Matrix3f();
        Matrix4f identityLightSpace = new Matrix4f();

        while (!glfwWindowShouldClose(window)) {
            glClearColor(0.11f, 0.13f, 0.18f, 1.0f);
            glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

            shader.bind();
            shader.setMat4("uModel", model);
            shader.setMat4("uView", camera.getViewMatrix());
            shader.setMat4("uProjection", projection.getProjectionMatrix());
            model.normal(normalMatrix);
            shader.setMat3("uNormalMatrix", normalMatrix);
            shader.setMat4("uLightSpaceMatrix", identityLightSpace);

            shader.setVec3("uLightPos", lightPos);
            shader.setVec3("uViewPos", camera.getPosition());
            shader.setVec3("uLightColor", 1.0f, 1.0f, 1.0f);
            shader.setVec3("uObjectColor", 0.18f, 0.48f, 0.82f);

            shader.setBool("uUseBlinnPhong", useBlinnPhong);
            shader.setBool("uUseFlatShading", useFlatShading);
            shader.setBool("uUseTexture", false);
            shader.setBool("uUseShadow", false);
            shader.setFloat("uShininess", 24.0f);

            dummyTexture.bind(0);
            shader.setInt("uTexture", 0);
            sphere.render();
            shader.unbind();

            glfwSwapBuffers(window);
            glfwPollEvents();
        }

        dummyTexture.cleanup();
        sphere.cleanup();
        shader.cleanup();
        glfwDestroyWindow(window);
        glfwTerminate();
    }

    private void updateTitle(long window) {
        String modelName = useBlinnPhong ? "Blinn-Phong" : "Phong";
        String shadingName = useFlatShading ? "Flat Shading" : "Smooth Shading";
        glfwSetWindowTitle(window, "Week 11 Shading | " + modelName + " | " + shadingName);
    }
}
