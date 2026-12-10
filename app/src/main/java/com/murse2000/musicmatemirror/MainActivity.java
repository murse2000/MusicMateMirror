package com.murse2000.musicmatemirror;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 미러링 앱의 안내 화면.
 * 실제 미러링은 Android Auto의 화면 미러링 항목에서 시작한다.
 */
public final class MainActivity extends Activity {
    private AlertDialog exitDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBackPressed);
        }
        UpdateManager.checkOnLaunch(this);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24), dp(32), dp(24), dp(24));
        layout.setBackgroundColor(Color.parseColor("#120E18"));

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextColor(Color.WHITE);
        title.setTextSize(24f);
        layout.addView(title);

        TextView description = new TextView(this);
        description.setText("휴대전화에서 보고 싶은 앱을 먼저 연 뒤, 차량 화면 앱 목록에서 "
                + "「화면 미러링」을 선택하세요. 휴대전화에 화면 공유 승인창이 뜨면 승인해야 합니다.\n\n"
                + "주차 상태에서만 사용하세요. 차량 화면 터치를 휴대전화로 전달하려면 "
                + "아래 버튼에서 접근성 서비스를 켜야 합니다. 켜지 않으면 표시만 됩니다.");
        description.setTextColor(Color.parseColor("#E8E8E8"));
        description.setTextSize(16f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(16);
        description.setLayoutParams(descriptionParams);
        layout.addView(description);

        Button accessibilityButton = new Button(this);
        accessibilityButton.setText("접근성 설정 열기");
        accessibilityButton.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        buttonParams.topMargin = dp(24);
        accessibilityButton.setLayoutParams(buttonParams);
        layout.addView(accessibilityButton);

        setContentView(layout);
    }

    @Override
    public void onBackPressed() {
        handleBackPressed();
    }

    private void handleBackPressed() {
        if (exitDialog != null && exitDialog.isShowing()) return;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        card.setPadding(pad, pad, pad, dp(18));
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#211926"));
        background.setCornerRadius(dp(22));
        background.setStroke(dp(1), Color.parseColor("#3A2B3D"));
        card.setBackground(background);

        TextView title = new TextView(this);
        title.setText("앱을 종료할까요?");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18f);
        card.addView(title);

        TextView message = new TextView(this);
        message.setText("다운로드 중인 곡이 있으면 백그라운드에서 계속됩니다.");
        message.setTextColor(Color.parseColor("#C7B6C4"));
        message.setTextSize(13f);
        message.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = dp(8);
        message.setLayoutParams(messageParams);
        card.addView(message);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = dp(20);
        actions.setLayoutParams(actionsParams);
        card.addView(actions);

        Button cancel = new Button(this);
        cancel.setText("취소");
        GradientDrawable cancelBackground = new GradientDrawable();
        cancelBackground.setColor(Color.parseColor("#1FFFFFFF"));
        cancelBackground.setCornerRadius(dp(16));
        cancel.setBackground(cancelBackground);
        cancel.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        cancel.setLayoutParams(cancelParams);
        actions.addView(cancel);

        Button confirm = new Button(this);
        confirm.setText("종료");
        GradientDrawable confirmBackground = new GradientDrawable();
        confirmBackground.setColor(Color.parseColor("#FF9CBB"));
        confirmBackground.setCornerRadius(dp(16));
        confirm.setBackground(confirmBackground);
        confirm.setTextColor(Color.parseColor("#291322"));
        LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        confirmParams.leftMargin = dp(10);
        confirm.setLayoutParams(confirmParams);
        actions.addView(confirm);

        exitDialog = new AlertDialog.Builder(this).setView(card).create();
        if (exitDialog.getWindow() != null) {
            exitDialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }
        cancel.setOnClickListener(v -> exitDialog.dismiss());
        confirm.setOnClickListener(v -> finish());
        exitDialog.show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
