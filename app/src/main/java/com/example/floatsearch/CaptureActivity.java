package com.example.floatsearch;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;

public class CaptureActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state == null) {
            MediaProjectionManager manager = getSystemService(MediaProjectionManager.class);
            startActivityForResult(manager.createScreenCaptureIntent(), 1);
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (result == RESULT_OK && data != null) {
            boolean mic = getIntent().getBooleanExtra("mic", false)
                    && checkSelfPermission("android.permission.RECORD_AUDIO")
                    == PackageManager.PERMISSION_GRANTED;
            startForegroundService(new Intent(this, RecordService.class)
                    .putExtra("code", result).putExtra("data", data).putExtra("mic", mic));
        }
        finish();
    }
}
