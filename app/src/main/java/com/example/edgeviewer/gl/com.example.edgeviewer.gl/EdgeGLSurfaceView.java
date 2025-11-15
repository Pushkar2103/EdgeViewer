package com.example.edgeviewer.gl;

import android.content.Context;
import android.opengl.GLSurfaceView;

public class EdgeGLSurfaceView extends GLSurfaceView {
    private final EdgeRenderer renderer;
    public EdgeGLSurfaceView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        renderer = new EdgeRenderer();
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }
    public void updateFrame(byte[] data, int w, int h) {
        renderer.updateFrame(data, w, h);
        requestRender();
    }
}
