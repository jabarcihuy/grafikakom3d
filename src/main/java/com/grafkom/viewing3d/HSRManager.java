package com.grafkom.viewing3d;

import static org.lwjgl.opengl.GL11.*;

/**
 * Mengatur Hidden Surface Removal (HSR) melalui Z-Buffer dan Back-Face Culling.
 */
public class HSRManager {

    private boolean depthTestEnabled = true;
    private boolean backFaceCullingEnabled = true;

    public boolean isDepthTestEnabled() {
        return depthTestEnabled;
    }

    public void setDepthTestEnabled(boolean depthTestEnabled) {
        this.depthTestEnabled = depthTestEnabled;
    }

    public boolean isBackFaceCullingEnabled() {
        return backFaceCullingEnabled;
    }

    public void setBackFaceCullingEnabled(boolean backFaceCullingEnabled) {
        this.backFaceCullingEnabled = backFaceCullingEnabled;
    }

    public void toggleDepthTest() {
        depthTestEnabled = !depthTestEnabled;
    }

    public void toggleBackFaceCulling() {
        backFaceCullingEnabled = !backFaceCullingEnabled;
    }

    public void apply() {
        if (depthTestEnabled) {
            glEnable(GL_DEPTH_TEST);
            glDepthFunc(GL_LESS);
        } else {
            glDisable(GL_DEPTH_TEST);
        }

        if (backFaceCullingEnabled) {
            glEnable(GL_CULL_FACE);
            glCullFace(GL_BACK);
            glFrontFace(GL_CCW);
        } else {
            glDisable(GL_CULL_FACE);
        }
    }
}
