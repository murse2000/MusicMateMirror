package com.murse2000.musicmatemirror;

import android.content.Intent;
import android.accessibilityservice.AccessibilityService;

import androidx.annotation.NonNull;
import androidx.car.app.AppManager;
import androidx.car.app.CarAppService;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.Session;
import androidx.car.app.SessionInfo;
import androidx.car.app.SurfaceCallback;
import androidx.car.app.SurfaceContainer;
import androidx.car.app.model.Action;
import androidx.car.app.model.ActionStrip;
import androidx.car.app.model.Template;
import androidx.car.app.navigation.model.NavigationTemplate;
import androidx.car.app.validation.HostValidator;

/**
 * Android Auto에서 휴대전화 화면을 차량 화면에 표시하는 서비스.
 * 내비게이션 템플릿의 표면을 미러 화면으로 사용한다(Fermata Mirror와 같은 공개 API 경로).
 */
public final class MirrorCarService extends CarAppService {
    @NonNull
    @Override
    public Session onCreateSession(@NonNull SessionInfo sessionInfo) {
        return new Session() {
            @NonNull
            @Override
            public Screen onCreateScreen(@NonNull Intent intent) {
                return new MirrorScreen(getCarContext());
            }
        };
    }

    @NonNull
    @Override
    public HostValidator createHostValidator() {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR;
    }

    @Override
    public void onDestroy() {
        MirrorState.get().stopAll(getApplicationContext());
        super.onDestroy();
    }

    private final class MirrorScreen extends Screen implements SurfaceCallback {
        MirrorScreen(@NonNull CarContext carContext) {
            super(carContext);
            carContext.getCarService(AppManager.class).setSurfaceCallback(this);
            MirrorState.get().setStatusListener(this::invalidate);
        }

        @Override
        public void onSurfaceAvailable(@NonNull SurfaceContainer container) {
            if (container.getSurface() == null) return;
            MirrorState.get().onSurfaceAvailable(
                    getCarContext().getApplicationContext(),
                    container.getSurface(), container.getWidth(), container.getHeight(), container.getDpi());
        }

        @Override
        public void onSurfaceDestroyed(@NonNull SurfaceContainer container) {
            MirrorState.get().onSurfaceDestroyed(container.getSurface());
        }

        @Override
        public void onClick(float x, float y) {
            MirrorState.get().dispatchTap(getCarContext().getApplicationContext(), x, y);
        }

        @Override
        public void onScroll(float distanceX, float distanceY) {
            MirrorState.get().dispatchScroll(getCarContext().getApplicationContext(), distanceX, distanceY);
        }

        @Override
        public void onScale(float focusX, float focusY, float scaleFactor) {
            // 핀치는 전달하지 않는다.
        }

        @NonNull
        @Override
        public Template onGetTemplate() {
            Action retry = new Action.Builder()
                    .setTitle(getCarContext().getString(R.string.mirror_retry))
                    .setOnClickListener(() -> MirrorState.get().retry(getCarContext().getApplicationContext()))
                    .build();
            Action back = new Action.Builder()
                    .setTitle(getCarContext().getString(R.string.mirror_back))
                    .setOnClickListener(() -> MirrorState.get().dispatchGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK))
                    .build();
            Action home = new Action.Builder()
                    .setTitle(getCarContext().getString(R.string.mirror_home))
                    .setOnClickListener(() -> MirrorState.get().dispatchGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME))
                    .build();
            return new NavigationTemplate.Builder()
                    .setActionStrip(new ActionStrip.Builder()
                            .addAction(retry)
                            .addAction(back)
                            .addAction(home)
                            .build())
                    .setMapActionStrip(new ActionStrip.Builder().addAction(Action.PAN).build())
                    .build();
        }
    }
}
