package com.murse2000.musicmatemirror;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Typeface;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Display;
import android.view.Surface;

/**
 * 차량 화면 표면과 휴대전화 화면 캡처(MediaProjection)를 연결하는 상태 보관소.
 * Android Auto 세션({@link MirrorCarService}), 승인 활동, 투영 서비스가 함께 사용한다.
 */
final class MirrorState {
    private static final String TAG = "MusicMateMirror";
    private static final MirrorState INSTANCE = new MirrorState();

    enum Status { IDLE, WAITING, DENIED, RUNNING, ERROR }

    private final Handler main = new Handler(Looper.getMainLooper());

    private Context appContext;
    private Surface surface;
    private int surfaceWidth;
    private int surfaceHeight;
    private int surfaceDpi = 1;
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private Status status = Status.IDLE;
    private boolean consentInFlight;
    private boolean stopping;
    private Runnable statusListener;

    // 스크롤 제스처의 현재 휴대전화 좌표(없으면 null)
    private float[] scrollPoint;
    private float[] scrollContent; // {contentW, contentH, scale, offsetX, offsetY}

    private final MediaProjection.Callback projectionCallback = new MediaProjection.Callback() {
        @Override
        public void onStop() {
            synchronized (MirrorState.this) {
                if (stopping) return;
                cleanupProjectionLocked();
                status = Status.DENIED;
                if (surface != null && appContext != null) {
                    drawMessageLocked(appContext, appContext.getString(R.string.mirror_denied));
                }
            }
            notifyStatus();
        }
    };

    private MirrorState() {
    }

    static MirrorState get() {
        return INSTANCE;
    }

    synchronized void setStatusListener(Runnable listener) {
        statusListener = listener;
    }

    synchronized Status status() {
        return status;
    }

    private void notifyStatus() {
        Runnable listener;
        synchronized (this) {
            listener = statusListener;
        }
        if (listener != null) main.post(listener);
    }

    synchronized void onSurfaceAvailable(Context ctx, Surface newSurface, int width, int height, int dpi) {
        appContext = ctx.getApplicationContext();
        surface = newSurface;
        surfaceWidth = width;
        surfaceHeight = height;
        surfaceDpi = Math.max(dpi, 1);
        scrollPoint = null;
        scrollContent = null;
        if (projection != null) {
            if (ensureVirtualDisplayLocked()) {
                status = Status.RUNNING;
            }
        } else if (status == Status.DENIED || status == Status.ERROR) {
            drawMessageLocked(appContext, messageFor(appContext));
        } else if (!consentInFlight) {
            requestConsentLocked();
        }
        notifyStatus();
    }

    synchronized void onSurfaceDestroyed(Surface destroyed) {
        if (virtualDisplay != null && destroyed == surface) {
            virtualDisplay.setSurface(null);
        }
        if (surface == destroyed) {
            surface = null;
            scrollPoint = null;
            scrollContent = null;
        }
    }

    synchronized void retry(Context ctx) {
        appContext = ctx.getApplicationContext();
        if (projection != null) {
            if (ensureVirtualDisplayLocked()) {
                status = Status.RUNNING;
                notifyStatus();
                return;
            }
        }
        consentInFlight = false;
        status = Status.IDLE;
        if (surface != null && surface.isValid()) {
            requestConsentLocked();
        }
        notifyStatus();
    }

    private void requestConsentLocked() {
        consentInFlight = true;
        status = Status.WAITING;
        Intent intent = new Intent(appContext, MirrorProjectionActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try {
            appContext.startActivity(intent);
        } catch (RuntimeException e) {
            consentInFlight = false;
            status = Status.ERROR;
            if (surface != null) drawMessageLocked(appContext, appContext.getString(R.string.mirror_error));
        }
        if (surface != null && surface.isValid()) {
            drawMessageLocked(appContext, appContext.getString(R.string.mirror_waiting));
        }
    }

    synchronized void onConsentDenied() {
        consentInFlight = false;
        if (projection == null) {
            status = Status.DENIED;
            if (surface != null && appContext != null) {
                drawMessageLocked(appContext, appContext.getString(R.string.mirror_denied));
            }
            notifyStatus();
        }
    }

    synchronized void onProjectionGranted(MediaProjection newProjection) {
        if (projection != null && projection != newProjection) {
            try {
                projection.stop();
            } catch (RuntimeException ignored) {
            }
            cleanupProjectionLocked();
        }
        projection = newProjection;
        consentInFlight = false;
        projection.registerCallback(projectionCallback, main);
        if (ensureVirtualDisplayLocked()) {
            status = Status.RUNNING;
        }
        notifyStatus();
    }

    synchronized void onProjectionFailed() {
        consentInFlight = false;
        status = Status.ERROR;
        if (surface != null && appContext != null) {
            drawMessageLocked(appContext, appContext.getString(R.string.mirror_error));
        }
        notifyStatus();
    }

    synchronized void onProjectionServiceDestroyed() {
        if (stopping || projection == null) return;
        cleanupProjectionLocked();
        status = Status.DENIED;
        if (surface != null && appContext != null) {
            drawMessageLocked(appContext, appContext.getString(R.string.mirror_denied));
        }
        notifyStatus();
    }

    synchronized void stopAll(Context ctx) {
        stopping = true;
        cleanupProjectionLocked();
        status = Status.IDLE;
        consentInFlight = false;
        stopping = false;
        try {
            ctx.stopService(new Intent(ctx, MirrorProjectionService.class));
        } catch (RuntimeException ignored) {
        }
        notifyStatus();
    }

    private void cleanupProjectionLocked() {
        if (virtualDisplay != null) {
            try {
                virtualDisplay.release();
            } catch (RuntimeException ignored) {
            }
            virtualDisplay = null;
        }
        if (projection != null) {
            try {
                projection.unregisterCallback(projectionCallback);
            } catch (RuntimeException ignored) {
            }
            try {
                projection.stop();
            } catch (RuntimeException ignored) {
            }
            projection = null;
        }
    }

    private boolean ensureVirtualDisplayLocked() {
        if (projection == null || surface == null || !surface.isValid()
                || surfaceWidth <= 0 || surfaceHeight <= 0) {
            return false;
        }
        try {
            if (virtualDisplay == null) {
                virtualDisplay = projection.createVirtualDisplay(
                        TAG, surfaceWidth, surfaceHeight, surfaceDpi,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY,
                        surface, null, null);
            } else {
                virtualDisplay.resize(surfaceWidth, surfaceHeight, surfaceDpi);
                virtualDisplay.setSurface(surface);
            }
            return virtualDisplay != null;
        } catch (RuntimeException e) {
            virtualDisplay = null;
            return false;
        }
    }

    private String messageFor(Context ctx) {
        return status == Status.ERROR
                ? ctx.getString(R.string.mirror_error)
                : ctx.getString(R.string.mirror_denied);
    }

    private void drawMessageLocked(Context ctx, String message) {
        if (surface == null || !surface.isValid() || surfaceWidth <= 0 || surfaceHeight <= 0) return;
        Canvas canvas = null;
        try {
            canvas = surface.lockCanvas(null);
            if (canvas == null) return;
            canvas.drawColor(Color.BLACK);
            TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Color.WHITE);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(surfaceHeight / 12f);
            StaticLayout layout = StaticLayout.Builder.obtain(message, 0, message.length(), paint, surfaceWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setMaxLines(5)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setIncludePad(true)
                    .build();
            canvas.translate(surfaceWidth / 2f, surfaceHeight / 2f - layout.getHeight() / 2f);
            layout.draw(canvas);
        } catch (RuntimeException ignored) {
        } finally {
            if (canvas != null) {
                try {
                    surface.unlockCanvasAndPost(canvas);
                } catch (RuntimeException ignored) {
                }
            }
        }
    }

    // ===== 터치 전달 (접근성 서비스가 켜져 있을 때만 동작) =====

    boolean dispatchTap(Context ctx, float carX, float carY) {
        MirrorAccessibilityService service = MirrorAccessibilityService.instance();
        if (service == null) return false;
        float[] point = mapToPhone(ctx, carX, carY);
        if (point == null) return false;
        scrollPoint = null;
        return service.tap(point[0], point[1]);
    }

    boolean dispatchScroll(Context ctx, float distanceX, float distanceY) {
        MirrorAccessibilityService service = MirrorAccessibilityService.instance();
        if (service == null) return false;
        float[] content = contentMetrics(ctx);
        if (content == null) return false;
        if (scrollPoint == null || scrollContent == null || scrollContent[0] != content[0]
                || scrollContent[1] != content[1] || scrollContent[2] != content[2]) {
            scrollPoint = new float[]{content[0] / 2f, content[1] / 2f};
            scrollContent = content;
        }
        float scale = content[2];
        float targetX = clamp(scrollPoint[0] - distanceX / scale, 0, content[0] - 1);
        float targetY = clamp(scrollPoint[1] - distanceY / scale, 0, content[1] - 1);
        boolean sent = service.swipe(scrollPoint[0], scrollPoint[1], targetX, targetY, 160);
        if (sent) {
            scrollPoint[0] = targetX;
            scrollPoint[1] = targetY;
        }
        return sent;
    }

    boolean dispatchGlobalAction(int action) {
        MirrorAccessibilityService service = MirrorAccessibilityService.instance();
        return service != null && service.performGlobalAction(action);
    }

    /**
     * 차량 표면 좌표를 휴대전화 실제 화면 좌표로 바꾼다.
     * 미러 화면은 휴대전화 화면을 종횡비를 유지해 가운데 맞춘(letterbox) 것으로 가정한다.
     * @return {phoneX, phoneY} 또는 화면 밖이면 null
     */
    private float[] mapToPhone(Context ctx, float carX, float carY) {
        float[] content = contentMetrics(ctx);
        if (content == null) return null;
        float phoneX = (carX - content[3]) / content[2];
        float phoneY = (carY - content[4]) / content[2];
        if (phoneX < 0 || phoneY < 0 || phoneX >= content[0] || phoneY >= content[1]) return null;
        return new float[]{phoneX, phoneY};
    }

    /** @return {contentW, contentH, scale(car per phone px), offsetX, offsetY} */
    private float[] contentMetrics(Context ctx) {
        synchronized (this) {
            if (surfaceWidth <= 0 || surfaceHeight <= 0) return null;
        }
        DisplayManager manager = (DisplayManager) ctx.getSystemService(Context.DISPLAY_SERVICE);
        if (manager == null) return null;
        Display display = manager.getDisplay(Display.DEFAULT_DISPLAY);
        if (display == null) return null;
        Point real = new Point();
        display.getRealSize(real);
        float contentW = real.x;
        float contentH = real.y;
        int rotation = display.getRotation();
        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            float tmp = contentW;
            contentW = contentH;
            contentH = tmp;
        }
        if (contentW <= 0 || contentH <= 0) return null;
        final int sw = surfaceWidth;
        final int sh = surfaceHeight;
        float scale = Math.min(sw / contentW, sh / contentH);
        float offsetX = (sw - contentW * scale) / 2f;
        float offsetY = (sh - contentH * scale) / 2f;
        return new float[]{contentW, contentH, scale, offsetX, offsetY};
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
