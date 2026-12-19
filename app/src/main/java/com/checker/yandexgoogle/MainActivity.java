package com.checker.yandexgoogle;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;

public class MainActivity extends Activity {

    private static final String PREFS = "checker_settings";

    private TextView statusText;
    private TextView googleText;
    private TextView yandexText;
    private TextView maxText;
    private TextView vpnText;

    private MaterialSwitch monitorSwitch;
    private SharedPreferences prefs;

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private TextView makeText(String value, int size) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorOnSurface,
                0xFFFFFFFF
        ));
        return text;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        DynamicColors.applyToActivityIfAvailable(this);
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        requestNotificationPermission();
        buildInterface();
        updateResults();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.POST_NOTIFICATIONS
                    },
                    100
            );
        }
    }

    private void buildInterface() {

        int surface = MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorSurface,
                0xFF121212
        );

        int primary = MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorPrimary,
                0xFFD0BCFF
        );

        int onPrimary = MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorOnPrimary,
                0xFF381E72
        );

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(surface);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(25), dp(24), dp(25));

        scroll.addView(root);

        TextView title = makeText(
                "WhiteList Checker",
                25
        );
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView version = makeText(
                "ALPHA · VERSION 1.2",
                12
        );
        version.setAlpha(0.65f);

        LinearLayout.LayoutParams versionParams =
                new LinearLayout.LayoutParams(-1, -2);
        versionParams.topMargin = dp(5);
        root.addView(version, versionParams);

        View space1 = new View(this);
        root.addView(space1,
                new LinearLayout.LayoutParams(1, dp(65)));

        statusText = makeText(
                "Готов к проверке",
                20
        );
        statusText.setGravity(Gravity.CENTER);
        statusText.setTypeface(null, Typeface.BOLD);
        root.addView(statusText);

        TextView subtitle = makeText(
                "Проверка через мобильную сеть",
                13
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setAlpha(0.7f);

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(8);
        root.addView(subtitle, subtitleParams);

        MaterialButton checkButton =
                new MaterialButton(this);

        checkButton.setText("ПРОВЕРИТЬ");
        checkButton.setTextSize(17);
        checkButton.setTextColor(onPrimary);
        checkButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(primary)
        );
        checkButton.setCornerRadius(dp(100));
        checkButton.setInsetTop(0);
        checkButton.setInsetBottom(0);
        checkButton.setAllCaps(false);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        dp(164),
                        dp(164)
                );

        buttonParams.gravity = Gravity.CENTER;
        buttonParams.topMargin = dp(35);
        buttonParams.bottomMargin = dp(35);

        root.addView(checkButton, buttonParams);

        checkButton.setOnClickListener(v -> {
            statusText.setText("Проверяем сервисы...");
            startMonitoringService(
                    MonitoringService.ACTION_CHECK_NOW
            );
        });

        TextView resultsTitle = makeText(
                "РЕЗУЛЬТАТЫ",
                13
        );
        resultsTitle.setTypeface(null, Typeface.BOLD);
        root.addView(resultsTitle);

        googleText = addResult(root, "Google");
        yandexText = addResult(root, "Яндекс");
        maxText = addResult(root, "MAX");

        vpnText = makeText(
                "VPN: неизвестно",
                14
        );

        LinearLayout.LayoutParams vpnParams =
                new LinearLayout.LayoutParams(-1, -2);
        vpnParams.topMargin = dp(18);
        root.addView(vpnText, vpnParams);

        View divider = new View(this);
        divider.setBackgroundColor(
                MaterialColors.getColor(
                        this,
                        com.google.android.material.R.attr.colorOutlineVariant,
                        0xFF555555
                )
        );

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(-1, dp(1));
        dividerParams.topMargin = dp(25);
        dividerParams.bottomMargin = dp(20);
        root.addView(divider, dividerParams);

        monitorSwitch = new MaterialSwitch(this);
        monitorSwitch.setText(
                "Автоматический мониторинг"
        );
        monitorSwitch.setTextSize(15);

        root.addView(monitorSwitch);

        TextView interval = makeText(
                "Проверка каждые 5 минут и при разблокировке",
                12
        );
        interval.setAlpha(0.7f);

        LinearLayout.LayoutParams intervalParams =
                new LinearLayout.LayoutParams(-1, -2);
        intervalParams.topMargin = dp(7);
        root.addView(interval, intervalParams);

        monitorSwitch.setChecked(
                prefs.getBoolean("monitoring", false)
        );

        monitorSwitch.setOnCheckedChangeListener(
                (button, enabled) -> {
                    if (enabled) {
                        startMonitoringService(
                                MonitoringService.ACTION_ENABLE
                        );
                    } else {
                        startMonitoringService(
                                MonitoringService.ACTION_DISABLE
                        );
                    }
                }
        );

        setContentView(scroll);
    }

    private TextView addResult(
            LinearLayout root,
            String name
    ) {
        TextView row = makeText(
                name + "  ·  Не проверен",
                15
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.topMargin = dp(14);
        root.addView(row, params);

        return row;
    }

    private void startMonitoringService(String action) {
        Intent intent = new Intent(
                this,
                MonitoringService.class
        );

        intent.setAction(action);

        if (Build.VERSION.SDK_INT >= 26) {
            ContextCompat.startForegroundService(this, intent);
        } else {
            startService(intent);
        }
    }

    private void updateResults() {

        if (prefs == null) return;

        statusText.setText(
                prefs.getString(
                        "state",
                        "Готов к проверке"
                )
        );

        googleText.setText(
                "Google  ·  " +
                getAvailability("google")
        );

        yandexText.setText(
                "Яндекс  ·  " +
                getAvailability("yandex")
        );

        maxText.setText(
                "MAX  ·  " +
                getAvailability("max")
        );

        vpnText.setText(
                prefs.getString(
                        "vpn",
                        "VPN: неизвестно"
                )
        );

        if (monitorSwitch != null) {
            monitorSwitch.setChecked(
                    prefs.getBoolean("monitoring", false)
            );
        }
    }

    private String getAvailability(String key) {
        if (!prefs.contains(key)) {
            return "Не проверен";
        }

        return prefs.getBoolean(key, false)
                ? "Доступен"
                : "Недоступен";
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (prefs != null && statusText != null) {
            updateResults();
        }
    }
}
