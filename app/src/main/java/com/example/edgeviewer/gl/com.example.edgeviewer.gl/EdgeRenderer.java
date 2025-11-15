package com.example.edgeviewer.gl;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.concurrent.atomic.AtomicReference;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class EdgeRenderer implements GLSurfaceView.Renderer {
    private static final float[] VERT = {
            -1f,-1f, 0f,0f,
             1f,-1f, 1f,0f,
            -1f, 1f, 0f,1f,
             1f, 1f, 1f,1f
    };
    private FloatBuffer vb;
    private int prog, aPos, aTex, uTex;
    private int[] tex = new int[1];
    private int frameW = 0, frameH = 0;
    private final AtomicReference<byte[]> latest = new AtomicReference<>(null);
    private ByteBuffer texBuf;

    private static int loadShader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        return s;
    }

    private static final String VERT_SRC =
            "attribute vec2 aPos;" +
            "attribute vec2 aTex;" +
            "varying vec2 vTex;" +
            "void main(){ vTex=aTex; gl_Position=vec4(aPos,0.0,1.0);}";

    private static final String FRAG_SRC =
            "precision mediump float;" +
            "varying vec2 vTex;" +
            "uniform sampler2D uTex;" +
            "void main(){ float g=texture2D(uTex, vTex).r; gl_FragColor=vec4(g,g,g,1.0);}";

    public EdgeRenderer() {
        vb = ByteBuffer.allocateDirect(VERT.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        vb.put(VERT).position(0);
    }

    public void updateFrame(byte[] data, int w, int h) {
        if (w != frameW || h != frameH) {
            frameW = w; frameH = h;
            texBuf = ByteBuffer.allocateDirect(w*h);
        }
        latest.set(data);
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        int vs = loadShader(GLES20.GL_VERTEX_SHADER, VERT_SRC);
        int fs = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAG_SRC);
        prog = GLES20.glCreateProgram();
        GLES20.glAttachShader(prog, vs);
        GLES20.glAttachShader(prog, fs);
        GLES20.glLinkProgram(prog);
        aPos = GLES20.glGetAttribLocation(prog, "aPos");
        aTex = GLES20.glGetAttribLocation(prog, "aTex");
        uTex = GLES20.glGetUniformLocation(prog, "uTex");
        GLES20.glGenTextures(1, tex, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
        GLES20.glClearColor(0f,0f,0f,1f);
    }

    @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
        GLES20.glViewport(0,0,w,h);
    }

    @Override public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        if (frameW<=0 || frameH<=0) return;
        byte[] data = latest.getAndSet(null);
        if (data != null && data.length >= frameW*frameH) {
            texBuf.position(0);
            texBuf.put(data, 0, frameW*frameH);
            texBuf.position(0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0]);
            if (!initialized) {
                GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, frameW, frameH, 0,
                        GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, texBuf);
                initialized = true;
            } else {
                GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, frameW, frameH,
                        GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, texBuf);
            }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
        }
        GLES20.glUseProgram(prog);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0]);
        GLES20.glUniform1i(uTex, 0);
        vb.position(0);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 4*4, vb);
        vb.position(2);
        GLES20.glEnableVertexAttribArray(aTex);
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 4*4, vb);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES20.glDisableVertexAttribArray(aPos);
        GLES20.glDisableVertexAttribArray(aTex);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
    }

    private boolean initialized = false;
}