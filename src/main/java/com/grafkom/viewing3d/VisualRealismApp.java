package com.grafkom.viewing3d;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Aplikasi utama ThreeDViewing yang menggabungkan Phong/Blinn-Phong,
 * Flat/Smooth Shading, Z-Buffer, Back-Face Culling, Texture Mapping/Filtering,
 * serta Two-Pass Shadow Mapping secara real-time.
 */
public class VisualRealismApp {

    private static final int WINDOW_WIDTH = 1280;
    private static final int WINDOW_HEIGHT = 720;
    private static final int SHADOW_RES = 2048;

    private boolean useBlinnPhong = true;
    private boolean useFlatShading = false;
    private boolean useTexture = true;
    private boolean useShadow = true;
    private boolean dragging = false;
    private double lastMouseX;
    private double lastMouseY;

    private int currentWidth = WINDOW_WIDTH;
    private int currentHeight = WINDOW_HEIGHT;

    public static void main(String[] args) {
        if (args.length >= 2 && "--capture".equals(args[0])) {
            new VisualRealismApp().captureAllScreenshots(Path.of(args[1]));
            return;
        }
        new VisualRealismApp().runInteractive();
    }

    private void runInteractive() {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Gagal inisialisasi GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_SAMPLES, 4);

        long window = glfwCreateWindow(WINDOW_WIDTH, WINDOW_HEIGHT, "ThreeDViewing - Visual Realism (Abdul Jabar Al Ma'sum)", NULL, NULL);
        if (window == NULL) {
            glfwTerminate();
            throw new IllegalStateException("Gagal membuat jendela GLFW");
        }

        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        GL.createCapabilities();

        SceneResources res = createSceneResources();
        Camera3D camera = new Camera3D(24.0f, 22.0f, 5.2f);
        camera.setTarget(0.0f, 0.7f, 0.0f);
        PerspectiveProjection projection = new PerspectiveProjection(45.0f, (float) WINDOW_WIDTH / WINDOW_HEIGHT, 0.1f, 60.0f);

        glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (action != GLFW_PRESS) {
                return;
            }
            switch (key) {
                case GLFW_KEY_ESCAPE -> glfwSetWindowShouldClose(win, true);
                case GLFW_KEY_B -> useBlinnPhong = !useBlinnPhong;
                case GLFW_KEY_F -> useFlatShading = !useFlatShading;
                case GLFW_KEY_Z -> res.hsr.toggleDepthTest();
                case GLFW_KEY_C -> res.hsr.toggleBackFaceCulling();
                case GLFW_KEY_T -> useTexture = !useTexture;
                case GLFW_KEY_M -> {
                    res.sphereTexture.toggleFilterMode();
                    res.floorTexture.setFilterMode(res.sphereTexture.getFilterMode());
                }
                case GLFW_KEY_H -> useShadow = !useShadow;
                case GLFW_KEY_R -> camera.reset();
                default -> {
                    return;
                }
            }
            updateWindowTitle(win, res);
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

        glfwSetScrollCallback(window, (win, xoffset, yoffset) -> camera.zoom((float) (yoffset * 0.35)));

        glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
            if (w > 0 && h > 0) {
                currentWidth = w;
                currentHeight = h;
                glViewport(0, 0, w, h);
                projection.setAspect((float) w / h);
            }
        });

        updateWindowTitle(window, res);
        Vector3f lightPos = new Vector3f(-4.5f, 6.2f, 3.8f);

        while (!glfwWindowShouldClose(window)) {
            renderFullScene(res, camera, projection, lightPos, 0, currentWidth, currentHeight);
            glfwSwapBuffers(window);
            glfwPollEvents();
        }

        res.cleanup();
        glfwDestroyWindow(window);
        glfwTerminate();
    }

    private void captureAllScreenshots(Path outputDir) {
        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membuat direktori screenshots: " + outputDir, e);
        }

        GLFWErrorCallback.createPrint(System.err).set();
        glfwInitHint(GLFW_PLATFORM, GLFW_PLATFORM_NULL);
        if (!glfwInit()) {
            throw new IllegalStateException("Gagal inisialisasi GLFW mode headless");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_EGL_CONTEXT_API);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);

        long window = glfwCreateWindow(WINDOW_WIDTH, WINDOW_HEIGHT, "Headless Capture", NULL, NULL);
        if (window == NULL) {
            glfwTerminate();
            throw new IllegalStateException("Gagal membuat konteks OpenGL headless EGL");
        }

        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        captureWithCurrentContext(outputDir);

        glfwDestroyWindow(window);
        glfwTerminate();
    }

    /**
     * Merender seluruh tangkapan layar perbandingan menggunakan konteks OpenGL 3.3+ yang sedang aktif.
     */
    public static void captureWithCurrentContext(Path outputDir) {
        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membuat direktori screenshots: " + outputDir, e);
        }

        try {
            GL.getCapabilities();
        } catch (IllegalStateException ignored) {
            GL.createCapabilities();
        }

        VisualRealismApp app = new VisualRealismApp();
        int offscreenFbo = glGenFramebuffers();
        int colorTex = glGenTextures();
        int depthRbo = glGenRenderbuffers();

        glBindTexture(GL_TEXTURE_2D, colorTex);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, WINDOW_WIDTH, WINDOW_HEIGHT, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0L);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);

        glBindRenderbuffer(GL_RENDERBUFFER, depthRbo);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, WINDOW_WIDTH, WINDOW_HEIGHT);

        glBindFramebuffer(GL_FRAMEBUFFER, offscreenFbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colorTex, 0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, depthRbo);

        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Offscreen FBO gagal dibuat");
        }

        SceneResources res = app.createSceneResources();

        app.capturePhongVsBlinnPhong(res, offscreenFbo, outputDir.resolve("01_phong_vs_blinn_phong.png"));
        app.captureFlatVsSmooth(res, offscreenFbo, outputDir.resolve("02_flat_vs_smooth.png"));
        app.captureZBufferAndCulling(res, offscreenFbo, outputDir.resolve("03_zbuffer_backface_culling.png"));
        app.captureTextureFiltering(res, offscreenFbo, outputDir.resolve("04_texture_filtering.png"));
        app.captureShadowMapping(res, offscreenFbo, outputDir.resolve("05_shadow_mapping.png"));

        res.cleanup();
        glDeleteRenderbuffers(depthRbo);
        glDeleteTextures(colorTex);
        glDeleteFramebuffers(offscreenFbo);
    }

    private void capturePhongVsBlinnPhong(SceneResources res, int targetFbo, Path outFile) {
        int halfW = WINDOW_WIDTH / 2;
        Camera3D cam = new Camera3D(18.0f, 16.0f, 3.1f);
        cam.setTarget(0.0f, 0.0f, 0.0f);
        PerspectiveProjection proj = new PerspectiveProjection(45.0f, (float) halfW / WINDOW_HEIGHT, 0.1f, 50.0f);
        Vector3f lightPos = new Vector3f(1.8f, 2.5f, 3.0f);
        Matrix4f model = new Matrix4f();

        clearTarget(targetFbo, 0.11f, 0.13f, 0.18f);
        res.hsr.setDepthTestEnabled(true);
        res.hsr.setBackFaceCullingEnabled(true);
        res.hsr.apply();

        for (int side = 0; side < 2; side++) {
            boolean blinn = (side == 1);
            glViewport(side * halfW, 0, halfW, WINDOW_HEIGHT);
            renderSingleObject(
                res, res.sphereSmooth, model, cam, proj, lightPos,
                new Vector3f(0.18f, 0.49f, 0.84f),
                blinn, false, false, false, 18.0f, null
            );
        }

        drawCenterDivider(targetFbo);
        saveFramebufferPng(targetFbo, WINDOW_WIDTH, WINDOW_HEIGHT, outFile);
    }

    private void captureFlatVsSmooth(SceneResources res, int targetFbo, Path outFile) {
        int halfW = WINDOW_WIDTH / 2;
        Camera3D cam = new Camera3D(20.0f, 16.0f, 3.1f);
        cam.setTarget(0.0f, 0.0f, 0.0f);
        PerspectiveProjection proj = new PerspectiveProjection(45.0f, (float) halfW / WINDOW_HEIGHT, 0.1f, 50.0f);
        Vector3f lightPos = new Vector3f(2.2f, 2.8f, 3.0f);
        Matrix4f model = new Matrix4f();

        clearTarget(targetFbo, 0.11f, 0.13f, 0.18f);
        res.hsr.setDepthTestEnabled(true);
        res.hsr.setBackFaceCullingEnabled(true);
        res.hsr.apply();
        res.sphereTexture.setFilterMode(Texture2D.FilterMode.BILINEAR_MIPMAP);

        for (int side = 0; side < 2; side++) {
            boolean flat = (side == 0);
            glViewport(side * halfW, 0, halfW, WINDOW_HEIGHT);
            renderSingleObject(
                res, res.sphereFaceted, model, cam, proj, lightPos,
                new Vector3f(0.86f, 0.42f, 0.24f),
                true, flat, true, false, 32.0f, res.sphereTexture
            );
        }

        drawCenterDivider(targetFbo);
        saveFramebufferPng(targetFbo, WINDOW_WIDTH, WINDOW_HEIGHT, outFile);
    }

    private void captureZBufferAndCulling(SceneResources res, int targetFbo, Path outFile) {
        int halfW = WINDOW_WIDTH / 2;
        Camera3D cam = new Camera3D(14.0f, 18.0f, 4.4f);
        cam.setTarget(0.0f, 0.65f, 0.0f);
        PerspectiveProjection proj = new PerspectiveProjection(45.0f, (float) halfW / WINDOW_HEIGHT, 0.1f, 50.0f);
        Vector3f lightPos = new Vector3f(-3.0f, 4.5f, 4.0f);

        Matrix4f frontSphereModel = new Matrix4f().translate(-0.22f, 0.72f, 0.90f);
        Matrix4f backCubeModel = new Matrix4f().translate(0.55f, 0.65f, -0.45f).rotateY((float) Math.toRadians(28));
        Matrix4f floorModel = new Matrix4f().translate(0.0f, 0.0f, 0.0f);

        clearTarget(targetFbo, 0.11f, 0.13f, 0.18f);
        res.sphereTexture.setFilterMode(Texture2D.FilterMode.BILINEAR_MIPMAP);
        res.floorTexture.setFilterMode(Texture2D.FilterMode.BILINEAR_MIPMAP);

        for (int side = 0; side < 2; side++) {
            boolean hsrEnabled = (side == 1);
            glViewport(side * halfW, 0, halfW, WINDOW_HEIGHT);
            res.hsr.setDepthTestEnabled(hsrEnabled);
            res.hsr.setBackFaceCullingEnabled(hsrEnabled);
            res.hsr.apply();

            // Lantai digambar terlebih dahulu, lalu bola depan, lalu kubus belakang
            // sehingga saat Z-Buffer OFF kubus belakang menimpa bola depan secara keliru.
            renderSingleObject(
                res, res.floor, floorModel, cam, proj, lightPos,
                new Vector3f(0.20f, 0.22f, 0.27f),
                true, false, true, false, 16.0f, res.floorTexture
            );
            renderSingleObject(
                res, res.sphereSmooth, frontSphereModel, cam, proj, lightPos,
                new Vector3f(1.0f, 1.0f, 1.0f),
                true, false, true, false, 32.0f, res.sphereTexture
            );
            renderSingleObject(
                res, res.cube, backCubeModel, cam, proj, lightPos,
                new Vector3f(0.86f, 0.36f, 0.22f),
                true, false, false, false, 24.0f, null
            );
        }

        drawCenterDivider(targetFbo);
        saveFramebufferPng(targetFbo, WINDOW_WIDTH, WINDOW_HEIGHT, outFile);
    }

    private void captureTextureFiltering(SceneResources res, int targetFbo, Path outFile) {
        int halfW = WINDOW_WIDTH / 2;
        Camera3D cam = new Camera3D(16.0f, 9.5f, 4.6f);
        cam.setTarget(0.0f, 0.45f, -1.5f);
        PerspectiveProjection proj = new PerspectiveProjection(48.0f, (float) halfW / WINDOW_HEIGHT, 0.1f, 60.0f);
        Vector3f lightPos = new Vector3f(-3.5f, 6.0f, 4.0f);

        Matrix4f floorModel = new Matrix4f().translate(0.0f, 0.0f, -4.0f);
        Matrix4f sphereModel = new Matrix4f().translate(0.0f, 0.85f, -1.2f);

        clearTarget(targetFbo, 0.11f, 0.13f, 0.18f);
        res.hsr.setDepthTestEnabled(true);
        res.hsr.setBackFaceCullingEnabled(true);
        res.hsr.apply();

        for (int side = 0; side < 2; side++) {
            Texture2D.FilterMode mode = (side == 0)
                ? Texture2D.FilterMode.NEAREST
                : Texture2D.FilterMode.BILINEAR_MIPMAP;
            res.denseFloorTexture.setFilterMode(mode);
            res.sphereTexture.setFilterMode(mode);

            glViewport(side * halfW, 0, halfW, WINDOW_HEIGHT);
            renderSingleObject(
                res, res.largeFloor, floorModel, cam, proj, lightPos,
                new Vector3f(1.0f, 1.0f, 1.0f),
                true, false, true, false, 16.0f, res.denseFloorTexture
            );
            renderSingleObject(
                res, res.sphereSmooth, sphereModel, cam, proj, lightPos,
                new Vector3f(1.0f, 1.0f, 1.0f),
                true, false, true, false, 32.0f, res.sphereTexture
            );
        }

        drawCenterDivider(targetFbo);
        saveFramebufferPng(targetFbo, WINDOW_WIDTH, WINDOW_HEIGHT, outFile);
    }

    private void captureShadowMapping(SceneResources res, int targetFbo, Path outFile) {
        Camera3D cam = new Camera3D(24.0f, 22.0f, 5.2f);
        cam.setTarget(0.0f, 0.7f, 0.0f);
        PerspectiveProjection proj = new PerspectiveProjection(45.0f, (float) WINDOW_WIDTH / WINDOW_HEIGHT, 0.1f, 60.0f);
        Vector3f lightPos = new Vector3f(-4.5f, 6.2f, 3.8f);

        useBlinnPhong = true;
        useFlatShading = false;
        useTexture = true;
        useShadow = true;
        res.hsr.setDepthTestEnabled(true);
        res.hsr.setBackFaceCullingEnabled(true);
        res.sphereTexture.setFilterMode(Texture2D.FilterMode.BILINEAR_MIPMAP);
        res.floorTexture.setFilterMode(Texture2D.FilterMode.BILINEAR_MIPMAP);

        renderFullScene(res, cam, proj, lightPos, targetFbo, WINDOW_WIDTH, WINDOW_HEIGHT);
        saveFramebufferPng(targetFbo, WINDOW_WIDTH, WINDOW_HEIGHT, outFile);
    }

    private void renderFullScene(
        SceneResources res,
        Camera3D camera,
        PerspectiveProjection projection,
        Vector3f lightPos,
        int targetFbo,
        int width,
        int height
    ) {
        Matrix4f lightProj = new Matrix4f().ortho(-6.0f, 6.0f, -6.0f, 6.0f, 1.0f, 20.0f);
        Matrix4f lightView = new Matrix4f().lookAt(lightPos, new Vector3f(0.0f, 0.4f, 0.0f), new Vector3f(0.0f, 1.0f, 0.0f));
        Matrix4f lightSpaceMatrix = lightProj.mul(lightView, new Matrix4f());

        Matrix4f floorModel = new Matrix4f().translate(0.0f, 0.0f, 0.0f);
        Matrix4f sphereModel = new Matrix4f().translate(-0.55f, 0.88f, 0.15f);
        Matrix4f cubeModel = new Matrix4f().translate(1.15f, 0.60f, -0.35f).rotateY((float) Math.toRadians(28));

        // Pass 1: Render kedalaman dari sudut pandang cahaya ke ShadowMapFBO
        res.hsr.apply();
        if (useShadow) {
            res.shadowMapFBO.bindForWriting();
            glClear(GL_DEPTH_BUFFER_BIT);
            res.depthShader.bind();
            res.depthShader.setMat4("uLightSpaceMatrix", lightSpaceMatrix);

            res.depthShader.setMat4("uModel", floorModel);
            res.floor.render();

            res.depthShader.setMat4("uModel", sphereModel);
            res.sphereSmooth.render();

            res.depthShader.setMat4("uModel", cubeModel);
            res.cube.render();

            res.depthShader.unbind();
            res.shadowMapFBO.unbind(targetFbo, width, height);
        } else {
            glBindFramebuffer(GL_FRAMEBUFFER, targetFbo);
            glViewport(0, 0, width, height);
        }

        // Pass 2: Render scene utama dengan shadow map, pencahayaan, dan tekstur
        glClearColor(0.11f, 0.13f, 0.18f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        res.mainShader.bind();
        res.mainShader.setMat4("uView", camera.getViewMatrix());
        res.mainShader.setMat4("uProjection", projection.getProjectionMatrix());
        res.mainShader.setMat4("uLightSpaceMatrix", lightSpaceMatrix);
        res.mainShader.setVec3("uLightPos", lightPos);
        res.mainShader.setVec3("uViewPos", camera.getPosition());
        res.mainShader.setVec3("uLightColor", 1.0f, 1.0f, 1.0f);
        res.mainShader.setBool("uUseBlinnPhong", useBlinnPhong);
        res.mainShader.setBool("uUseFlatShading", useFlatShading);
        res.mainShader.setBool("uUseShadow", useShadow);

        res.shadowMapFBO.bindDepthTexture(1);
        res.mainShader.setInt("uShadowMap", 1);
        res.mainShader.setInt("uTexture", 0);

        // Lantai
        res.floorTexture.bind(0);
        drawMesh(res.mainShader, res.floor, floorModel, new Vector3f(0.24f, 0.27f, 0.32f), useTexture, 16.0f);

        // Bola utama
        res.sphereTexture.bind(0);
        drawMesh(res.mainShader, res.sphereSmooth, sphereModel, new Vector3f(0.18f, 0.50f, 0.84f), useTexture, 32.0f);

        // Kubus pendamping
        drawMesh(res.mainShader, res.cube, cubeModel, new Vector3f(0.84f, 0.38f, 0.22f), false, 24.0f);

        res.mainShader.unbind();
    }

    private void renderSingleObject(
        SceneResources res,
        Mesh3D mesh,
        Matrix4f model,
        Camera3D cam,
        PerspectiveProjection proj,
        Vector3f lightPos,
        Vector3f objectColor,
        boolean useBlinn,
        boolean useFlat,
        boolean useTex,
        boolean shadowEnabled,
        float shininess,
        Texture2D texture
    ) {
        res.mainShader.bind();
        res.mainShader.setMat4("uView", cam.getViewMatrix());
        res.mainShader.setMat4("uProjection", proj.getProjectionMatrix());
        res.mainShader.setMat4("uLightSpaceMatrix", new Matrix4f());
        res.mainShader.setVec3("uLightPos", lightPos);
        res.mainShader.setVec3("uViewPos", cam.getPosition());
        res.mainShader.setVec3("uLightColor", 1.0f, 1.0f, 1.0f);
        res.mainShader.setBool("uUseBlinnPhong", useBlinn);
        res.mainShader.setBool("uUseFlatShading", useFlat);
        res.mainShader.setBool("uUseShadow", shadowEnabled);
        res.mainShader.setInt("uTexture", 0);
        res.shadowMapFBO.bindDepthTexture(1);
        res.mainShader.setInt("uShadowMap", 1);

        if (texture != null) {
            texture.bind(0);
        } else {
            res.sphereTexture.bind(0);
        }

        drawMesh(res.mainShader, mesh, model, objectColor, useTex, shininess);
        res.mainShader.unbind();
    }

    private static void drawMesh(
        ShaderProgram shader,
        Mesh3D mesh,
        Matrix4f model,
        Vector3f objectColor,
        boolean useTex,
        float shininess
    ) {
        Matrix3f normalMatrix = model.normal(new Matrix3f());
        shader.setMat4("uModel", model);
        shader.setMat3("uNormalMatrix", normalMatrix);
        shader.setVec3("uObjectColor", objectColor);
        shader.setBool("uUseTexture", useTex);
        shader.setFloat("uShininess", shininess);
        mesh.render();
    }

    private static void clearTarget(int targetFbo, float r, float g, float b) {
        glBindFramebuffer(GL_FRAMEBUFFER, targetFbo);
        glDisable(GL_SCISSOR_TEST);
        glViewport(0, 0, WINDOW_WIDTH, WINDOW_HEIGHT);
        glClearColor(r, g, b, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    private static void drawCenterDivider(int targetFbo) {
        glBindFramebuffer(GL_FRAMEBUFFER, targetFbo);
        glEnable(GL_SCISSOR_TEST);
        glScissor(WINDOW_WIDTH / 2 - 1, 0, 2, WINDOW_HEIGHT);
        glClearColor(0.32f, 0.37f, 0.46f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT);
        glDisable(GL_SCISSOR_TEST);
    }

    private static void saveFramebufferPng(int targetFbo, int width, int height, Path outFile) {
        glBindFramebuffer(GL_FRAMEBUFFER, targetFbo);
        glPixelStorei(GL_PACK_ALIGNMENT, 1);

        int rowBytes = width * 4;
        ByteBuffer raw = MemoryUtil.memAlloc(rowBytes * height);
        ByteBuffer flipped = MemoryUtil.memAlloc(rowBytes * height);
        glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, raw);

        byte[] row = new byte[rowBytes];
        for (int y = 0; y < height; y++) {
            raw.position((height - 1 - y) * rowBytes);
            raw.get(row);
            flipped.put(row);
        }
        flipped.flip();

        boolean ok = STBImageWrite.stbi_write_png(outFile.toAbsolutePath().toString(), width, height, 4, flipped, rowBytes);
        MemoryUtil.memFree(raw);
        MemoryUtil.memFree(flipped);

        if (!ok) {
            throw new IllegalStateException("Gagal menulis PNG: " + outFile);
        }
    }

    private SceneResources createSceneResources() {
        ShaderProgram mainShader = new ShaderProgram("/shaders/visual_realism.vert", "/shaders/visual_realism.frag");
        ShaderProgram depthShader = new ShaderProgram("/shaders/shadow_depth.vert", "/shaders/shadow_depth.frag");

        Mesh3D sphereSmooth = Mesh3D.createUvSphere(0.88f, 40, 56);
        Mesh3D sphereFaceted = Mesh3D.createUvSphere(0.88f, 14, 22);
        Mesh3D cube = Mesh3D.createCube(1.20f);
        Mesh3D floor = Mesh3D.createPlane(10.0f, 8.0f);
        Mesh3D largeFloor = Mesh3D.createPlane(28.0f, 36.0f);

        Texture2D sphereTexture = Texture2D.createCheckerboard(512, 8, 0x164E8CFF, 0xF3F6FAFF);
        Texture2D floorTexture = Texture2D.createCheckerboard(512, 2, 0x262B34FF, 0x3A414EFF);
        Texture2D denseFloorTexture = Texture2D.createCheckerboard(512, 4, 0x1E2530FF, 0xDCE3EEFF);

        ShadowMapFBO shadowMapFBO = new ShadowMapFBO(SHADOW_RES, SHADOW_RES);
        HSRManager hsr = new HSRManager();

        return new SceneResources(
            mainShader, depthShader,
            sphereSmooth, sphereFaceted, cube, floor, largeFloor,
            sphereTexture, floorTexture, denseFloorTexture,
            shadowMapFBO, hsr
        );
    }

    private void updateWindowTitle(long window, SceneResources res) {
        String title = String.format(
            "ThreeDViewing | %s | %s | Z-Buffer:%s | Cull:%s | Tex:%s (%s) | Shadow:%s",
            useBlinnPhong ? "Blinn-Phong" : "Phong",
            useFlatShading ? "Flat" : "Smooth",
            res.hsr.isDepthTestEnabled() ? "ON" : "OFF",
            res.hsr.isBackFaceCullingEnabled() ? "ON" : "OFF",
            useTexture ? "ON" : "OFF",
            res.sphereTexture.getFilterMode().getLabel(),
            useShadow ? "ON" : "OFF"
        );
        glfwSetWindowTitle(window, title);
    }

    private static final class SceneResources {
        final ShaderProgram mainShader;
        final ShaderProgram depthShader;
        final Mesh3D sphereSmooth;
        final Mesh3D sphereFaceted;
        final Mesh3D cube;
        final Mesh3D floor;
        final Mesh3D largeFloor;
        final Texture2D sphereTexture;
        final Texture2D floorTexture;
        final Texture2D denseFloorTexture;
        final ShadowMapFBO shadowMapFBO;
        final HSRManager hsr;

        SceneResources(
            ShaderProgram mainShader,
            ShaderProgram depthShader,
            Mesh3D sphereSmooth,
            Mesh3D sphereFaceted,
            Mesh3D cube,
            Mesh3D floor,
            Mesh3D largeFloor,
            Texture2D sphereTexture,
            Texture2D floorTexture,
            Texture2D denseFloorTexture,
            ShadowMapFBO shadowMapFBO,
            HSRManager hsr
        ) {
            this.mainShader = mainShader;
            this.depthShader = depthShader;
            this.sphereSmooth = sphereSmooth;
            this.sphereFaceted = sphereFaceted;
            this.cube = cube;
            this.floor = floor;
            this.largeFloor = largeFloor;
            this.sphereTexture = sphereTexture;
            this.floorTexture = floorTexture;
            this.denseFloorTexture = denseFloorTexture;
            this.shadowMapFBO = shadowMapFBO;
            this.hsr = hsr;
        }

        void cleanup() {
            mainShader.cleanup();
            depthShader.cleanup();
            sphereSmooth.cleanup();
            sphereFaceted.cleanup();
            cube.cleanup();
            floor.cleanup();
            largeFloor.cleanup();
            sphereTexture.cleanup();
            floorTexture.cleanup();
            denseFloorTexture.cleanup();
            shadowMapFBO.cleanup();
        }
    }
}
