package com.example.edgeviewer;

import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import android.widget.TextView;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {
    static {
        System.loadLibrary("edgeviewer");
    }
    private native String nativeHello();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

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