package com.murse2000.musicmatemirror;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;

/**
 * 시스템 화면 공유 승인창을 띄우고 결과를 {@link MirrorProjectionService}로 넘긴다.
 * 승인 여부는 휴대전화에서 사용자가 직접 선택해야 한다.
 */
public final class MirrorProjectionActivity extends Activity {
    private static final int REQUEST_CAPTURE = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) return;
        MediaProjectionManager manager =
                (MediaProjectionManager) getSystemService(MediaProjectionManager.class);
        Intent captureIntent = Build.VERSION.SDK_INT >= 34
                ? manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
                : manager.createScreenCaptureIntent();
        startActivityForResult(captureIntent, REQUEST_CAPTURE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CAPTURE) return;
        if (resultCode != RESULT_OK || data == null) {
            MirrorState.get().onConsentDenied();
        } else {
            Intent service = new Intent(this, MirrorProjectionService.class)
                    .putExtra("code", resultCode)
                    .putExtra("data", data);
            startForegroundService(service);
        }
        finish();
    }
}
