package com.grafkom.viewing3d;

import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Mengelola tekstur 2D OpenGL dan mode filtering (Nearest vs Bilinear Mipmap).
 */
public class Texture2D {

    public enum FilterMode {
        NEAREST("Nearest"),
        BILINEAR_MIPMAP("Bilinear Mipmap");

        private final String label;

        FilterMode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final int textureId;
    private FilterMode filterMode = FilterMode.BILINEAR_MIPMAP;

    private Texture2D(int width, int height, ByteBuffer rgbaData) {
        textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);

        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgbaData);
        glGenerateMipmap(GL_TEXTURE_2D);

        applyFilterParameters();
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public static Texture2D createCheckerboard(int size, int cells, int rgbaA, int rgbaB) {
        ByteBuffer buffer = MemoryUtil.memAlloc(size * size * 4);
        float cellSize = (float) size / cells;

        for (int y = 0; y < size; y++) {
            int cy = (int) (y / cellSize);
            for (int x = 0; x < size; x++) {
                int cx = (int) (x / cellSize);
                int color = ((cx + cy) % 2 == 0) ? rgbaA : rgbaB;
                buffer.put((byte) ((color >> 24) & 0xFF));
                buffer.put((byte) ((color >> 16) & 0xFF));
                buffer.put((byte) ((color >> 8) & 0xFF));
                buffer.put((byte) (color & 0xFF));
            }
        }
        buffer.flip();

        Texture2D texture = new Texture2D(size, size, buffer);
        MemoryUtil.memFree(buffer);
        return texture;
    }

    public FilterMode getFilterMode() {
        return filterMode;
    }

    public void setFilterMode(FilterMode mode) {
        this.filterMode = mode;
        glBindTexture(GL_TEXTURE_2D, textureId);
        applyFilterParameters();
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public void toggleFilterMode() {
        setFilterMode(filterMode == FilterMode.NEAREST ? FilterMode.BILINEAR_MIPMAP : FilterMode.NEAREST);
    }

    private void applyFilterParameters() {
        if (filterMode == FilterMode.NEAREST) {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        } else {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        }
    }

    public void bind(int unit) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, textureId);
    }

    public void cleanup() {
        glDeleteTextures(textureId);
    }
}
