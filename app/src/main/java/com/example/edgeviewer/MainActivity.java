package com.example.edgeviewer;

import android.Manifest;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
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

import com.google.common.util.concurrent.ListenableFuture;

import java.nio.ByteBuffer;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    static {
        System.loadLibrary("edgeviewer");
    }
    private native String nativeHello();

    private native int testOpenCV();

    private ImageView edgeView;
    private byte[] outputBuffer;

    private final ActivityResultLauncher<String> permissionLauncher =
    registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
        if (granted) {
            startCamera();
        }
    });

    private native void processFrame(byte[] input, int width, int height, byte[] output);

    private void analyzeFrame(ImageProxy proxy) {
    java.nio.ByteBuffer buffer = proxy.getPlanes()[0].getBuffer();
    int width = proxy.getWidth();
    int height = proxy.getHeight();

    buffer.rewind();
    byte[] nv21 = new byte[buffer.remaining()];
    buffer.get(nv21);

    if (outputBuffer == null || outputBuffer.length < width * height) {
        outputBuffer = new byte[width * height];
    }

    processFrame(nv21, width, height, outputBuffer);

    Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8);
    bmp.copyPixelsFromBuffer(ByteBuffer.wrap(outputBuffer));

    runOnUiThread(() -> edgeView.setImageBitmap(bmp));

    proxy.close();
}


    private void startCamera() {
    ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
            ProcessCameraProvider.getInstance(this);

    cameraProviderFuture.addListener(() -> {
        try {
            ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

            Preview preview = new Preview.Builder().build();
            preview.setSurfaceProvider(((PreviewView) findViewById(R.id.previewView)).getSurfaceProvider());

            ImageAnalysis analysis =
                new ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build();

            analysis.setAnalyzer(Executors.newSingleThreadExecutor(), this::analyzeFrame);

            CameraSelector selector = CameraSelector.DEFAULT_BACK_CAMERA;

            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(
                this,
                selector,
                preview,
                analysis
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
        }, ContextCompat.getMainExecutor(this));
    }

    EdgeGLSurfaceView glView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        glView = new EdgeGLSurfaceView(this);
        ((FrameLayout)findViewById(R.id.glContainer)).addView(glView);
        System.loadLibrary("edgeviewer");
        Log.i("EdgeViewer", nativeHello());
        permissionLauncher.launch(Manifest.permission.CAMERA);
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            int rows = testOpenCV();
            Log.e("EdgeViewer", "OpenCV rows = " + rows);
        } catch (Throwable t) {
            Log.e("EdgeViewer", "testOpenCV() failed", t);
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        permissionLauncher.launch(Manifest.permission.CAMERA);

        edgeView = findViewById(R.id.edgeView);

        TextView tv = findViewById(R.id.message);
        try {
            String msg = nativeHello();
            Log.e("EdgeViewer", "nativeHello() -> " + msg);
            if (tv != null) tv.setText(msg);
        } catch (Throwable t) {
            Log.e("EdgeViewer", "nativeHello() failed", t);
            if (tv != null) tv.setText("(native error)");
        }
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}