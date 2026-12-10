package com.murse2000.musicmatemirror;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

/**
 * 차량 화면 터치를 휴대전화로 전달하기 위한 접근성 서비스.
 * 화면 내용은 읽지 않으며(canRetrieveWindowContent=false), 제스처만 수행한다.
 * 활성화돼 있지 않으면 인스턴스가 없어 터치는 전달되지 않는다.
 */
public final class MirrorAccessibilityService extends AccessibilityService {
    private static volatile MirrorAccessibilityService instance;

    static MirrorAccessibilityService instance() {
        return instance;
    }

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        if (instance == this) instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 화면 내용은 읽지 않는다.
    }

    @Override
    public void onInterrupt() {
    }

    boolean tap(float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 60))
                .build();
        return dispatchGesture(gesture, null, null);
    }

    boolean swipe(float x1, float y1, float x2, float y2, long durationMs) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, durationMs))
                .build();
        return dispatchGesture(gesture, null, null);
    }
}
