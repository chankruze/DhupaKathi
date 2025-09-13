package com.geekofia.dhupakathi;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import rikka.shizuku.Shizuku;
import com.geekofia.dhupakathi.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final String PARENT_PATH = "/storage/emulated/0/Android/data/com.pubg.imobile/files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra";
    private static final String BGMI_PACKAGE = "com.pubg.imobile";
    private static final int PERMISSION_REQUEST_CODE = 1001;

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        try {
            // Check if Shizuku server is alive first
            if (!Shizuku.pingBinder()) {
                binding.tvStatus.setText("Shizuku is not running! Please start the Shizuku app.");
                binding.btnLaunch.setEnabled(false);
                return;
            }

            // Now safely check permission
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                binding.tvStatus.setText("Requesting Shizuku permission...");
                Shizuku.requestPermission(PERMISSION_REQUEST_CODE);
            } else {
                binding.tvStatus.setText("DhupaKathi is ready to be ignited!");
                binding.btnLaunch.setEnabled(true);
            }

        } catch (IllegalStateException e) {
            // Binder not received / Shizuku dead
            binding.tvStatus.setText("Shizuku service not available! Please start the Shizuku app.");
            binding.btnLaunch.setEnabled(false);
            Log.e(TAG, "Shizuku binder not received", e);
        }

        // Permission listener
        Shizuku.addRequestPermissionResultListener((requestCode, grantResult) -> {
            if (requestCode == PERMISSION_REQUEST_CODE) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    binding.tvStatus.setText("DhupaKathi is ready to be ignited!");
                    binding.btnLaunch.setEnabled(true);
                } else {
                    binding.tvStatus.setText("Shizuku permission denied!");
                }
            }
        });

        binding.btnLaunch.setOnClickListener(v -> {
            binding.tvStatus.setText("Processing...");
            Utils.handleContentFoldersAndLaunchWithStatus(
                    this,
                    PARENT_PATH,
                    BGMI_PACKAGE,
                    binding.tvStatus
            );
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Shizuku.removeRequestPermissionResultListener((requestCode, grantResult) -> {});
    }
}
