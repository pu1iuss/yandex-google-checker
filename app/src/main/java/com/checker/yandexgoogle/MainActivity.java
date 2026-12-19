
package com.checker.yandexgoogle;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.color.DynamicColors;

public class MainActivity extends Activity {

    private static final String PREFS = "checker_settings";
    private static final String CHANNEL = "hyperisland_test";

    private SharedPreferences prefs;

    private TextView statusText;
    private TextView googleText;
    private TextView yandexText;
    private TextView maxText;
    private TextView vpnText;
    private MaterialSwitch monitorSwitch;

    private boolean settingsScreen = false;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            if (!settingsScreen && statusText != null) {
                updateResults();
            }
            handler.postDelayed(this, 700);
        }
    };

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private boolean dynamicColorsEnabled() {
        return prefs.getBoolean("dynamic_colors", true)
                && Build.VERSION.SDK_INT >= 31;
    }

    private int accent() {
        if (dynamicColorsEnabled()) {
            TypedValue value = new TypedValue();
            if (getTheme().resolveAttribute(
                    com.google.android.material.R.attr.colorPrimary,
                    value,
                    true)) {
                return value.data;
            }
        }

        return prefs.getInt(
                "accent_color",
                Color.rgb(80, 120, 255)
        );
    }

    private boolean darkMode() {
        return prefs.getBoolean("dark_theme", true);
    }

    private int background() {
        return darkMode()
                ? Color.rgb(18, 18, 22)
                : Color.rgb(248, 248, 252);
    }

    private int foreground() {
        return darkMode()
                ? Color.WHITE
                : Color.rgb(25, 25, 30);
    }

    private int secondary() {
        return darkMode()
                ? 0xFFAAAAAA
                : 0xFF666666;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        if (dynamicColorsEnabled()) {
            DynamicColors.applyToActivityIfAvailable(this);
        }

        WindowCompat.setDecorFitsSystemWindows(
                getWindow(),
                false
        );

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        requestNotificationPermission();
        showMainScreen();

        handler.post(refreshRunnable);
    }

    private void applySystemInsets(
            ScrollView scroll,
            LinearLayout root
    ) {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(
                        getWindow(),
                        scroll
                );

        if (controller != null) {
            controller.setAppearanceLightStatusBars(!darkMode());
            controller.setAppearanceLightNavigationBars(!darkMode());
        }

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                scroll,
                (view, insets) -> {

                    androidx.core.graphics.Insets bars =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                                            | WindowInsetsCompat.Type.displayCutout()
                            );

                    root.setPadding(
                            dp(22) + bars.left,
                            dp(22) + bars.top,
                            dp(22) + bars.right,
                            dp(22) + bars.bottom
                    );

                    return insets;
                }
        );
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

    private TextView makeText(String value, int size) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(foreground());
        return text;
    }

    private LinearLayout createRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(22), dp(22), dp(22));
        root.setBackgroundColor(background());
        return root;
    }

    private void addSpace(LinearLayout root, int height) {
        root.addView(
                new View(this),
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private MaterialButton makeButton(String label) {
        MaterialButton button = new MaterialButton(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(
                ColorStateList.valueOf(accent())
        );
        button.setCornerRadius(dp(18));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setAllCaps(false);
        return button;
    }

    private void showMainScreen() {
        settingsScreen = false;

        LinearLayout root = createRoot();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background());
        scroll.addView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView title = makeText("WhiteList Checker Alpha", 24);
        title.setTypeface(null, Typeface.BOLD);

        header.addView(
                title,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        MaterialButton settings = makeButton("Настройки");
        settings.setTextSize(12);
        header.addView(settings);
        settings.setOnClickListener(v -> showSettingsScreen());

        root.addView(header);

        TextView version = makeText("VERSION 1.2", 12);
        version.setTextColor(secondary());
        root.addView(version);

        addSpace(root, 55);

        statusText = makeText("Готов к проверке", 20);
        statusText.setGravity(Gravity.CENTER);
        statusText.setTypeface(null, Typeface.BOLD);
        root.addView(statusText);

        TextView subtitle = makeText(
                "Проверка через мобильную сеть",
                13
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTextColor(secondary());
        root.addView(subtitle);

        MaterialButton check = makeButton("ПРОВЕРИТЬ");
        check.setTextSize(17);

        LinearLayout.LayoutParams checkParams =
                new LinearLayout.LayoutParams(dp(170), dp(64));

        checkParams.gravity = Gravity.CENTER;
        checkParams.topMargin = dp(35);
        checkParams.bottomMargin = dp(35);

        root.addView(check, checkParams);

        check.setOnClickListener(v -> {
            statusText.setText("Проверка...");
            startMonitoringService(
                    MonitoringService.ACTION_CHECK_NOW
            );
        });

        TextView resultsTitle = makeText("РЕЗУЛЬТАТЫ", 13);
        resultsTitle.setTypeface(null, Typeface.BOLD);
        root.addView(resultsTitle);

        googleText = addResult(root, "Google");
        yandexText = addResult(root, "Яндекс");
        maxText = addResult(root, "MAX");

        vpnText = makeText("VPN: неизвестно", 14);

        LinearLayout.LayoutParams vpnParams =
                new LinearLayout.LayoutParams(-1, -2);

        vpnParams.topMargin = dp(20);
        root.addView(vpnText, vpnParams);

        addSpace(root, 25);

        monitorSwitch = new MaterialSwitch(this);
        monitorSwitch.setText("Автоматический мониторинг");
        monitorSwitch.setTextColor(foreground());
        root.addView(monitorSwitch);

        TextView interval = makeText(
                "Проверка каждые 5 минут и при разблокировке",
                12
        );
        interval.setTextColor(secondary());
        root.addView(interval);

        monitorSwitch.setChecked(
                prefs.getBoolean("monitoring", false)
        );

        monitorSwitch.setOnCheckedChangeListener(
                (button, enabled) -> {
                    startMonitoringService(
                            enabled
                                    ? MonitoringService.ACTION_ENABLE
                                    : MonitoringService.ACTION_DISABLE
                    );
                }
        );

        setContentView(scroll);

        scroll.post(() -> applySystemInsets(scroll, root));

        updateResults();
    }

    private TextView addResult(
            LinearLayout root,
            String name
    ) {
        TextView row = makeText(
                name + " · Не проверен",
                15
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.topMargin = dp(15);
        root.addView(row, params);

        return row;
    }

    private void showSettingsScreen() {
        settingsScreen = true;

        LinearLayout root = createRoot();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background());
        scroll.addView(root);

        TextView title = makeText("Настройки", 25);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        addSpace(root, 20);

        MaterialButton back = makeButton("← Назад");
        root.addView(back);
        back.setOnClickListener(v -> showMainScreen());

        addSpace(root, 25);

        TextView appearance = makeText("ОФОРМЛЕНИЕ", 13);
        appearance.setTypeface(null, Typeface.BOLD);
        root.addView(appearance);

        MaterialSwitch themeSwitch = new MaterialSwitch(this);
        themeSwitch.setText("Тёмная тема");
        themeSwitch.setTextColor(foreground());
        themeSwitch.setChecked(darkMode());
        root.addView(themeSwitch);

        themeSwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("dark_theme", checked).apply();
            showSettingsScreen();
        });

        addSpace(root, 10);

        MaterialSwitch dynamicSwitch = new MaterialSwitch(this);
        dynamicSwitch.setText("Цвета Material You от обоев");
        dynamicSwitch.setTextColor(foreground());
        dynamicSwitch.setChecked(
                prefs.getBoolean("dynamic_colors", true)
        );
        root.addView(dynamicSwitch);

        dynamicSwitch.setOnCheckedChangeListener(
                (button, checked) -> {
                    prefs.edit()
                            .putBoolean("dynamic_colors", checked)
                            .apply();
                    recreate();
                }
        );

        TextView dynamicInfo = makeText(
                Build.VERSION.SDK_INT >= 31
                        ? "Использует системную палитру Android"
                        : "Доступно на Android 12 и новее",
                12
        );
        dynamicInfo.setTextColor(secondary());
        root.addView(dynamicInfo);

        addSpace(root, 18);

        TextView colorsTitle = makeText("Акцентный цвет", 16);
        root.addView(colorsTitle);

        int[] colors = {
                Color.rgb(70, 120, 255),
                Color.rgb(40, 180, 100),
                Color.rgb(230, 65, 65),
                Color.rgb(155, 90, 220),
                Color.rgb(235, 180, 40),
                Color.rgb(30, 180, 210),
                Color.rgb(230, 100, 160)
        };

        String[] names = {
                "Синий",
                "Зелёный",
                "Красный",
                "Фиолетовый",
                "Жёлтый",
                "Голубой",
                "Розовый"
        };

        for (int i = 0; i < colors.length; i++) {
            final int selected = colors[i];

            MaterialButton colorButton = makeButton(names[i]);

            colorButton.setBackgroundTintList(
                    ColorStateList.valueOf(selected)
            );

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(-1, dp(46));

            params.topMargin = dp(7);
            root.addView(colorButton, params);

            colorButton.setOnClickListener(v -> {
                prefs.edit()
                        .putInt("accent_color", selected)
                        .apply();
                showSettingsScreen();
            });
        }

        addSpace(root, 15);

        TextView customTitle = makeText("Свой цвет HEX", 16);
        root.addView(customTitle);

        EditText hexInput = new EditText(this);
        hexInput.setSingleLine(true);
        hexInput.setHint("#RRGGBB");
        hexInput.setTextColor(foreground());
        hexInput.setHintTextColor(secondary());
        root.addView(hexInput);

        MaterialButton applyColor =
                makeButton("Применить свой цвет");

        root.addView(applyColor);

        applyColor.setOnClickListener(v -> {
            String value = hexInput.getText().toString().trim();

            try {
                int color = Color.parseColor(value);

                prefs.edit()
                        .putInt("accent_color", color)
                        .apply();

                Toast.makeText(
                        this,
                        "Цвет сохранён",
                        Toast.LENGTH_SHORT
                ).show();

                showSettingsScreen();

            } catch (Exception e) {
                Toast.makeText(
                        this,
                        "Неверный HEX-код",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        addSpace(root, 30);

        TextView islandTitle = makeText("HYPERISLAND", 13);
        islandTitle.setTypeface(null, Typeface.BOLD);
        root.addView(islandTitle);

        MaterialSwitch islandSwitch = new MaterialSwitch(this);
        islandSwitch.setText("Интеграция с HyperIsland");
        islandSwitch.setTextColor(foreground());

        islandSwitch.setChecked(
                prefs.getBoolean("hyperisland", false)
        );

        root.addView(islandSwitch);

        MaterialButton islandTest =
                makeButton("Проверить HyperIsland");

        LinearLayout.LayoutParams testParams =
                new LinearLayout.LayoutParams(-1, dp(50));

        testParams.topMargin = dp(10);
        root.addView(islandTest, testParams);

        islandTest.setEnabled(islandSwitch.isChecked());
        islandTest.setAlpha(
                islandSwitch.isChecked() ? 1f : 0.4f
        );

        islandSwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit()
                    .putBoolean("hyperisland", checked)
                    .apply();

            islandTest.setEnabled(checked);
            islandTest.setAlpha(checked ? 1f : 0.4f);
        });

        islandTest.setOnClickListener(v -> {
            if (islandSwitch.isChecked()) {
                sendHyperIslandTest();
            }
        });

        TextView note = makeText(
                "Тест отправляет обычное Android-уведомление. "
                        + "Появление именно в HyperIsland зависит от "
                        + "поддержки и правил Xiaomi HyperOS.",
                12
        );

        note.setTextColor(secondary());

        LinearLayout.LayoutParams noteParams =
                new LinearLayout.LayoutParams(-1, -2);

        noteParams.topMargin = dp(10);
        root.addView(note, noteParams);

        setContentView(scroll);

        scroll.post(() -> applySystemInsets(scroll, root));
    }

    private void sendHyperIslandTest() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL,
                            "Тест HyperIsland",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            requestNotificationPermission();

            Toast.makeText(
                    this,
                    "Разреши уведомления и повтори тест",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        android.app.Notification notification =
                new NotificationCompat.Builder(this, CHANNEL)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("WhiteList Checker Alpha")
                        .setContentText(
                                "Тестовое уведомление HyperIsland"
                        )
                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH
                        )
                        .setAutoCancel(true)
                        .build();

        NotificationManager manager =
                (NotificationManager)
                        getSystemService(NOTIFICATION_SERVICE);

        manager.notify(777, notification);

        Toast.makeText(
                this,
                "Тестовое уведомление отправлено",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void startMonitoringService(String action) {
        Intent intent = new Intent(this, MonitoringService.class);
        intent.setAction(action);

        if (Build.VERSION.SDK_INT >= 26) {
            ContextCompat.startForegroundService(this, intent);
        } else {
            startService(intent);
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

    private void updateResults() {
        if (prefs == null || statusText == null) return;

        statusText.setText(
                prefs.getString("state", "Готов к проверке")
        );

        googleText.setText(
                "Google · " + getAvailability("google")
        );

        yandexText.setText(
                "Яндекс · " + getAvailability("yandex")
        );

        maxText.setText(
                "MAX · " + getAvailability("max")
        );

        vpnText.setText(
                prefs.getString("vpn", "VPN: неизвестно")
        );

        if (monitorSwitch != null &&
                monitorSwitch.isChecked() !=
                        prefs.getBoolean("monitoring", false)) {

            monitorSwitch.setChecked(
                    prefs.getBoolean("monitoring", false)
            );
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (prefs != null && statusText != null) {
            updateResults();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refreshRunnable);
        super.onDestroy();
    }
}
