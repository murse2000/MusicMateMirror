package com.murse2000.musicmatemirror;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 미러링 앱의 안내 화면.
 * 실제 미러링은 Android Auto의 화면 미러링 항목에서 시작한다.
 */
public final class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
