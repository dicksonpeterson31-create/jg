package com.venice.poolaim;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public final class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        findViewById(R.id.btnOverlay).setOnClickListener(view -> {
            Intent settings = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(settings);
        });
        View notifications = findViewById(R.id.btnNotif);
        if (Build.VERSION.SDK_INT >= 33) {
            notifications.setOnClickListener(view -> requestPermissions(
                    new String[] { android.Manifest.permission.POST_NOTIFICATIONS }, 1));
        } else {
            notifications.setVisibility(View.GONE);
        }
        findViewById(R.id.btnStart).setOnClickListener(view -> {
            if (Settings.canDrawOverlays(this)) {
                startForegroundService(new Intent(this, OverlayService.class));
            } else {
                updatePermissionState();
            }
        });
        Button stop = findViewById(R.id.btnStop);
        stop.setOnClickListener(view -> stopService(new Intent(this, OverlayService.class)));
    }

    @Override protected void onResume() {
        super.onResume();
        updatePermissionState();
    }

    private void updatePermissionState() {
        boolean granted = Settings.canDrawOverlays(this);
        findViewById(R.id.btnStart).setEnabled(granted);
        TextView hint = findViewById(R.id.hint);
        hint.setText(granted ? "Overlay permission granted." : "Allow Pool Aim to display over other apps.");
    }
}
