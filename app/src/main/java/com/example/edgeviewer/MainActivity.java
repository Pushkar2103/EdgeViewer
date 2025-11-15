package com.example.edgeviewer;

import android.Manifest;
import android.graphics.ImageFormat;
import android.os.Bundle;
import android.util.Log;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.edgeviewer.gl.EdgeGLSurfaceView;
import com.google.common.util.concurrent.ListenableFuture;

import java.nio.ByteBuffer;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    static {
        System.loadLibrary("edgeviewer");
    }
    private native String nativeHello();
    private native int testOpenCV();
    private native void processFrame(byte[] input, int width, int height, byte[] output);

    private EdgeGLSurfaceView glView;
    private byte[] outputBuffer;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sysBars.left, sysBars.top, sysBars.right, sysBars.bottom);
            return insets;
        });

        glView = new EdgeGLSurfaceView(this);
        FrameLayout glContainer = findViewById(R.id.glContainer);
        glContainer.addView(glView);

        try {
            int rows = testOpenCV();
            Log.i("EdgeViewer", "OpenCV test rows = " + rows);
        } catch (Throwable t) {
            Log.e("EdgeViewer", "testOpenCV failed", t);
        }

        TextView tv = findViewById(R.id.message);
        try {
            String msg = nativeHello();
            tv.setText(msg);
            Log.i("EdgeViewer", "nativeHello() -> " + msg);
        } catch (Throwable t) {
            tv.setText("(native error)");
            Log.e("EdgeViewer", "nativeHello failed", t);
        }

        permissionLauncher.launch(Manifest.permission.CAMERA);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                PreviewView previewView = findViewById(R.id.previewView);
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis analysis =
                    new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                analysis.setAnalyzer(
                        Executors.newSingleThreadExecutor(),
                        this::analyzeFrame
                );

                CameraSelector selector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, selector, preview, analysis);

            } catch (Exception e) {
                Log.e("EdgeViewer", "startCamera failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }
    private void analyzeFrame(ImageProxy proxy) {
        if (proxy.getFormat() != ImageFormat.NV21) {
            proxy.close();
            return;
        }

        ByteBuffer buffer = proxy.getPlanes()[0].getBuffer();
        int width = proxy.getWidth();
        int height = proxy.getHeight();

        buffer.rewind();
        byte[] nv21 = new byte[buffer.remaining()];
        buffer.get(nv21);

        if (outputBuffer == null || outputBuffer.length != width * height) {
            outputBuffer = new byte[width * height];
        }

        processFrame(nv21, width, height, outputBuffer);

        runOnUiThread(() -> glView.updateFrame(outputBuffer, width, height));

        proxy.close();
    }
}
