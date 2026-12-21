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
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Date;

public class MainActivity extends Activity {

    private static final String PREFS = "checker_settings";
    private static final String CHANNEL = "hyperisland_test";

    private static final int TAB_HOME = 1;
    private static final int TAB_MONITOR = 2;
    private static final int TAB_SETTINGS = 3;

    private static final int[] ACCENT_COLORS = {
            Color.rgb(92, 125, 255),
            Color.rgb(45, 170, 110),
            Color.rgb(225, 75, 85),
            Color.rgb(156, 100, 220),
            Color.rgb(220, 160, 45),
            Color.rgb(30, 160, 195),
            Color.rgb(220, 95, 155)
    };

    private static final String[] ACCENT_NAMES = {
            "Синий", "Зелёный", "Красный", "Фиолетовый",
            "Янтарный", "Голубой", "Розовый"
    };

    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int currentTab = TAB_HOME;
    private boolean updatingSwitch;

    private TextView statusText;
    private TextView lastCheckText;
    private TextView vpnText;
    private TextView monitorSummaryText;
    private TextView monitorStatusText;
    private MaterialSwitch monitorSwitch;
    private View stateDot;

    private ServiceCard googleCard;
    private ServiceCard yandexCard;
    private ServiceCard maxCard;

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            if (prefs != null) {
                updateResults();
            }

            handler.postDelayed(this, 1000);
        }
    };

    private static class ServiceCard {
        final String name;
        final String symbol;
        final TextView status;
        final View dot;

        ServiceCard(String name, String symbol, TextView status, View dot) {
            this.name = name;
            this.symbol = symbol;
            this.status = status;
            this.dot = dot;
        }
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private boolean darkMode() {
        return prefs.getBoolean("dark_theme", true);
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
                    true
            )) {
                return value.data;
            }
        }

        return prefs.getInt("accent_color", ACCENT_COLORS[0]);
    }

    private int blendColors(int base, int overlay, float amount) {
        float inverse = 1f - amount;

        return Color.rgb(
                Math.round(Color.red(base) * inverse
                        + Color.red(overlay) * amount),
                Math.round(Color.green(base) * inverse
                        + Color.green(overlay) * amount),
                Math.round(Color.blue(base) * inverse
                        + Color.blue(overlay) * amount)
        );
    }

    private int backgroundColor() {
        int base = darkMode()
                ? Color.rgb(18, 19, 25)
                : Color.rgb(247, 247, 251);

        return blendColors(
                base,
                accent(),
                darkMode() ? 0.055f : 0.045f
        );
    }

    private int surfaceColor() {
        int base = darkMode()
                ? Color.rgb(29, 30, 38)
                : Color.rgb(255, 255, 255);

        return blendColors(base, accent(), 0.035f);
    }

    private int surfaceAltColor() {
        int base = darkMode()
                ? Color.rgb(40, 41, 51)
                : Color.rgb(239, 239, 247);

        return blendColors(base, accent(), 0.075f);
    }

    private int foregroundColor() {
        return darkMode()
                ? Color.rgb(245, 245, 250)
                : Color.rgb(29, 31, 39);
    }

    private int secondaryColor() {
        return darkMode()
                ? Color.rgb(171, 174, 185)
                : Color.rgb(105, 109, 122);
    }

    private int outlineColor() {
        return darkMode()
                ? Color.rgb(54, 57, 68)
                : Color.rgb(225, 227, 235);
    }

    private int successColor() {
        return darkMode()
                ? Color.rgb(104, 216, 158)
                : Color.rgb(24, 139, 83);
    }

    private int warningColor() {
        return darkMode()
                ? Color.rgb(245, 194, 105)
                : Color.rgb(166, 105, 14);
    }

    private int errorColor() {
        return darkMode()
                ? Color.rgb(255, 130, 137)
                : Color.rgb(190, 45, 55);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        if (dynamicColorsEnabled()) {
            DynamicColors.applyToActivityIfAvailable(this);
        }

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        requestNotificationPermission();

        setTab(TAB_HOME);

        handler.post(refreshRunnable);
    }

    private void setSystemBarAppearance(View view) {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), view);

        if (controller != null) {
            controller.setAppearanceLightStatusBars(!darkMode());
            controller.setAppearanceLightNavigationBars(!darkMode());
        }
    }

    private void applyInsets(View root) {
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, insets) -> {

                    androidx.core.graphics.Insets bars =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                                            | WindowInsetsCompat.Type.displayCutout()
                            );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return insets;
                }
        );

        androidx.core.view.ViewCompat.requestApplyInsets(root);

        setSystemBarAppearance(root);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(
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

    private void setTab(int tab) {
        currentTab = tab;

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(surfaceColor());

        FrameLayout content = new FrameLayout(this);
        content.setBackgroundColor(backgroundColor());

        shell.addView(
                content,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                )
        );

        BottomNavigationView navigation =
                new BottomNavigationView(this);

        navigation.setBackgroundColor(surfaceColor());
        navigation.setElevation(dp(8));
        navigation.setItemActiveIndicatorEnabled(true);
        navigation.setItemActiveIndicatorColor(
                ColorStateList.valueOf(
                        withAlpha(accent(), darkMode() ? 82 : 48)
                )
        );
        navigation.setItemRippleColor(
                ColorStateList.valueOf(withAlpha(accent(), 28))
        );

        ColorStateList navigationTint =
                new ColorStateList(
                        new int[][]{
                                new int[]{android.R.attr.state_checked},
                                new int[]{}
                        },
                        new int[]{
                                accent(),
                                secondaryColor()
                        }
                );

        navigation.setItemIconTintList(navigationTint);
        navigation.setItemTextColor(navigationTint);

        navigation.setLabelVisibilityMode(
                BottomNavigationView.LABEL_VISIBILITY_LABELED
        );

        navigation.getMenu()
                .add(Menu.NONE, TAB_HOME, Menu.NONE, "Главная")
                .setIcon(android.R.drawable.ic_menu_view);

        navigation.getMenu()
                .add(Menu.NONE, TAB_MONITOR, Menu.NONE, "Мониторинг")
                .setIcon(android.R.drawable.ic_menu_recent_history);

        navigation.getMenu()
                .add(Menu.NONE, TAB_SETTINGS, Menu.NONE, "Настройки")
                .setIcon(android.R.drawable.ic_menu_preferences);

        navigation.setSelectedItemId(tab);

        navigation.setOnItemSelectedListener(item -> {
            showTabContent(content, item.getItemId());
            return true;
        });

        shell.addView(
                navigation,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        setContentView(shell);

        applyInsets(shell);

        showTabContent(content, tab);
    }

    private void showTabContent(FrameLayout container, int tab) {
        currentTab = tab;

        clearScreenReferences();

        View oldView = container.getChildAt(0);
        if (oldView != null) {
            oldView.animate().cancel();
        }
        container.removeAllViews();

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(
                dp(20),
                dp(18),
                dp(20),
                dp(22)
        );
        column.setBackgroundColor(backgroundColor());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);

        scroll.addView(
                column,
                new ScrollView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        container.addView(
                scroll,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );

        if (tab == TAB_HOME) {
            buildHomeScreen(column);
        } else if (tab == TAB_MONITOR) {
            buildMonitorScreen(column);
        } else {
            buildSettingsScreen(column);
        }

        scroll.setAlpha(0f);
        scroll.setTranslationY(dp(8));
        scroll.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(190)
                .start();

        updateResults();
    }

    private void clearScreenReferences() {
        statusText = null;
        lastCheckText = null;
        vpnText = null;
        monitorSummaryText = null;
        monitorStatusText = null;
        monitorSwitch = null;
        stateDot = null;

        googleCard = null;
        yandexCard = null;
        maxCard = null;
    }

    private LinearLayout makeColumn() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout makeRow() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(foregroundColor());

        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return view;
    }

    private void gap(LinearLayout parent, int heightDp) {
        parent.addView(
                new View(this),
                new LinearLayout.LayoutParams(1, dp(heightDp))
        );
    }

    private MaterialCardView card() {
        MaterialCardView card = new MaterialCardView(this);

        card.setRadius(dp(22));
        card.setCardElevation(0f);
        card.setCardBackgroundColor(surfaceColor());

        card.setStrokeWidth(dp(1));
        card.setStrokeColor(
                ColorStateList.valueOf(outlineColor())
        );

        card.setUseCompatPadding(false);

        return card;
    }

    private LinearLayout cardContent(MaterialCardView card) {
        LinearLayout content = makeColumn();

        content.setPadding(
                dp(17),
                dp(16),
                dp(17),
                dp(16)
        );

        card.addView(
                content,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        return content;
    }

    private void styleSwitch(MaterialSwitch control) {
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };

        control.setThumbTintList(
                new ColorStateList(
                        states,
                        new int[]{
                                accent(),
                                secondaryColor()
                        }
                )
        );

        control.setTrackTintList(
                new ColorStateList(
                        states,
                        new int[]{
                                withAlpha(accent(), 105),
                                outlineColor()
                        }
                )
        );
    }

    private MaterialButton button(String label, boolean filled) {
        MaterialButton button = new MaterialButton(this);

        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        button.setCornerRadius(dp(16));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setMinHeight(dp(48));

        button.setTextColor(
                filled ? Color.WHITE : foregroundColor()
        );

        button.setBackgroundTintList(
                ColorStateList.valueOf(
                        filled ? accent() : surfaceAltColor()
                )
        );

        if (!filled) {
            button.setStrokeWidth(dp(1));
            button.setStrokeColor(
                    ColorStateList.valueOf(outlineColor())
            );
        }

        return button;
    }

    private void buildHomeScreen(LinearLayout root) {
        LinearLayout header = makeRow();
        LinearLayout titleColumn = makeColumn();

        TextView title = text(
                "WhiteList Checker Alpha",
                19,
                true
        );

        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);

        titleColumn.addView(title);

        TextView subtitle = text(
                "Проверка доступности сервисов",
                12,
                false
        );

        subtitle.setTextColor(secondaryColor());

        titleColumn.addView(subtitle);

        header.addView(
                titleColumn,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        MaterialButton settings = button("⚙", false);
        settings.setTextSize(20);
        settings.setCornerRadius(dp(15));

        LinearLayout.LayoutParams settingsParams =
                new LinearLayout.LayoutParams(dp(50), dp(48));

        header.addView(settings, settingsParams);

        settings.setOnClickListener(v -> setTab(TAB_SETTINGS));

        root.addView(header);

        gap(root, 20);

        MaterialCardView stateCard = card();
        LinearLayout stateContent = cardContent(stateCard);

        LinearLayout stateHeader = makeRow();

        TextView stateLabel = text(
                "СОСТОЯНИЕ СЕТИ",
                11,
                true
        );

        stateLabel.setTextColor(secondaryColor());
        stateLabel.setLetterSpacing(0.08f);

        stateHeader.addView(
                stateLabel,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        stateDot = new View(this);
        stateDot.setBackground(circleDrawable(accent()));

        stateHeader.addView(
                stateDot,
                new LinearLayout.LayoutParams(dp(10), dp(10))
        );

        stateContent.addView(stateHeader);

        gap(stateContent, 12);

        statusText = text("Готов к проверке", 23, true);
        statusText.setMaxLines(2);

        stateContent.addView(statusText);

        gap(stateContent, 5);

        lastCheckText = text("Ещё не проверяли", 12, false);
        lastCheckText.setTextColor(secondaryColor());

        stateContent.addView(lastCheckText);

        LinearLayout.LayoutParams stateParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        root.addView(stateCard, stateParams);

        gap(root, 18);

        TextView resultsTitle = text("Сервисы", 17, true);
        root.addView(resultsTitle);

        gap(root, 10);

        LinearLayout servicesRow = makeRow();

        googleCard = createServiceCard("Google", "G");
        yandexCard = createServiceCard("Яндекс", "Я");
        maxCard = createServiceCard("MAX", "M");

        addServiceCard(servicesRow, googleCard);
        addServiceCard(servicesRow, yandexCard);
        addServiceCard(servicesRow, maxCard);

        root.addView(servicesRow);

        gap(root, 18);

        MaterialButton checkButton =
                button("Проверить сейчас", true);

        checkButton.setTextSize(16);
        checkButton.setMinHeight(dp(56));

        root.addView(
                checkButton,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(56)
                )
        );

        checkButton.setOnClickListener(v -> {
            if (statusText != null) {
                statusText.setText("Проверка...");
            }

            startMonitoringService(
                    MonitoringService.ACTION_CHECK_NOW
            );
        });

        gap(root, 14);

        MaterialCardView networkCard = card();
        LinearLayout networkContent = cardContent(networkCard);

        TextView vpnTitle = text("Подключение", 14, true);
        networkContent.addView(vpnTitle);

        gap(networkContent, 5);

        vpnText = text("VPN: неизвестно", 12, false);
        vpnText.setTextColor(secondaryColor());

        networkContent.addView(vpnText);
        root.addView(networkCard);

        gap(root, 14);

        MaterialCardView monitorCard = card();

        monitorCard.setClickable(true);
        monitorCard.setFocusable(true);

        LinearLayout monitorContent = cardContent(monitorCard);
        LinearLayout monitorHeader = makeRow();
        LinearLayout monitorLabels = makeColumn();

        monitorLabels.addView(
                text("Автоматический мониторинг", 14, true)
        );

        monitorSummaryText = text(
                "Выключен · проверка каждые 5 мин.",
                12,
                false
        );

        monitorSummaryText.setTextColor(secondaryColor());

        monitorLabels.addView(monitorSummaryText);

        monitorHeader.addView(
                monitorLabels,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView arrow = text("›", 28, false);
        arrow.setTextColor(secondaryColor());

        monitorHeader.addView(arrow);
        monitorContent.addView(monitorHeader);

        monitorCard.setOnClickListener(
                v -> setTab(TAB_MONITOR)
        );

        root.addView(monitorCard);

        TextView version = text("VERSION " + getAppVersionName(), 10, true);
        version.setTextColor(secondaryColor());
        version.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams versionParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        versionParams.topMargin = dp(18);

        root.addView(version, versionParams);
    }

    private ServiceCard createServiceCard(
            String name,
            String symbol
    ) {
        return new ServiceCard(
                name,
                symbol,
                createServiceStatusText(name),
                createStatusDot()
        );
    }

    private TextView createServiceStatusText(String name) {
        TextView view = text("Ожидает", 11, true);
        view.setTextColor(secondaryColor());
        return view;
    }

    private View createStatusDot() {
        View dot = new View(this);
        dot.setBackground(circleDrawable(secondaryColor()));
        return dot;
    }

    private void addServiceCard(
            LinearLayout row,
            ServiceCard service
    ) {
        MaterialCardView outer = card();

        LinearLayout content = makeColumn();
        content.setGravity(Gravity.CENTER);

        content.setPadding(
                dp(5),
                dp(13),
                dp(5),
                dp(13)
        );

        outer.addView(
                content,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        TextView symbol = text(service.symbol, 16, true);
        symbol.setGravity(Gravity.CENTER);
        symbol.setTextColor(accent());

        symbol.setBackground(
                roundDrawable(
                        withAlpha(accent(), 35),
                        dp(13)
                )
        );

        content.addView(
                symbol,
                new LinearLayout.LayoutParams(dp(34), dp(34))
        );

        TextView nameText = text(service.name, 13, true);
        nameText.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams nameParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        nameParams.topMargin = dp(8);

        content.addView(nameText, nameParams);

        LinearLayout statusRow = makeRow();
        statusRow.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams statusRowParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        statusRowParams.topMargin = dp(5);

        statusRow.addView(
                service.dot,
                new LinearLayout.LayoutParams(dp(7), dp(7))
        );

        TextView status = service.status;

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        statusParams.leftMargin = dp(5);

        statusRow.addView(status, statusParams);
        content.addView(statusRow, statusRowParams);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );

        cardParams.setMargins(dp(3), 0, dp(3), 0);

        row.addView(outer, cardParams);
    }

    private void buildMonitorScreen(LinearLayout root) {
        addScreenHeader(
                root,
                "Мониторинг",
                "Автоматическая проверка мобильной сети"
        );

        gap(root, 18);

        MaterialCardView monitorCard = card();
        LinearLayout monitorContent = cardContent(monitorCard);

        LinearLayout toggleRow = makeRow();
        LinearLayout labels = makeColumn();

        labels.addView(
                text("Фоновый мониторинг", 15, true)
        );

        TextView hint = text(
                "Проверять сеть по расписанию",
                12,
                false
        );

        hint.setTextColor(secondaryColor());
        labels.addView(hint);

        toggleRow.addView(
                labels,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        monitorSwitch = new MaterialSwitch(this);
        styleSwitch(monitorSwitch);

        monitorSwitch.setChecked(
                prefs.getBoolean("monitoring", false)
        );

        toggleRow.addView(monitorSwitch);
        monitorContent.addView(toggleRow);

        monitorSwitch.setOnCheckedChangeListener(
                (button, enabled) -> {
                    if (!updatingSwitch) {
                        setMonitoringEnabled(enabled);
                    }
                }
        );

        gap(monitorContent, 12);

        monitorStatusText = text(
                "Мониторинг выключен",
                12,
                false
        );

        monitorStatusText.setTextColor(secondaryColor());

        monitorContent.addView(monitorStatusText);
        root.addView(monitorCard);

        gap(root, 20);

        TextView intervalTitle = text(
                "Интервал проверки",
                17,
                true
        );

        root.addView(intervalTitle);

        TextView intervalSubtitle = text(
                "Выбери, как часто проверять соединение",
                12,
                false
        );

        intervalSubtitle.setTextColor(secondaryColor());
        root.addView(intervalSubtitle);

        gap(root, 12);

        int current = getIntervalMinutes();

        int[] quick = {1, 3, 5, 10, 15, 30};

        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout quickRow = makeRow();

            for (int col = 0; col < 3; col++) {
                int minutes = quick[rowIndex * 3 + col];

                MaterialButton quickButton =
                        button(minutes + " мин", minutes == current);

                quickButton.setTextSize(13);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                0,
                                dp(46),
                                1f
                        );

                params.setMargins(dp(3), 0, dp(3), 0);

                quickRow.addView(quickButton, params);

                quickButton.setOnClickListener(
                        v -> saveInterval(minutes)
                );
            }

            root.addView(quickRow);

            if (rowIndex == 0) {
                gap(root, 8);
            }
        }

        gap(root, 18);

        MaterialCardView customCard = card();
        LinearLayout customContent = cardContent(customCard);

        customContent.addView(
                text("Свой интервал", 14, true)
        );

        TextView customHint = text(
                "От 1 до 1440 минут",
                12,
                false
        );

        customHint.setTextColor(secondaryColor());
        customContent.addView(customHint);

        gap(customContent, 10);

        LinearLayout customRow = makeRow();

        EditText customInput = new EditText(this);

        customInput.setSingleLine(true);
        customInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        customInput.setHint("Например, 45");

        customInput.setTextColor(foregroundColor());
        customInput.setHintTextColor(secondaryColor());
        customInput.setTextSize(15);

        customInput.setPadding(
                dp(14),
                0,
                dp(14),
                0
        );

        customInput.setBackground(
                roundDrawable(surfaceAltColor(), dp(14))
        );

        customRow.addView(
                customInput,
                new LinearLayout.LayoutParams(
                        0,
                        dp(50),
                        1f
                )
        );

        MaterialButton apply = button("Применить", true);

        LinearLayout.LayoutParams applyParams =
                new LinearLayout.LayoutParams(
                        dp(120),
                        dp(50)
                );

        applyParams.leftMargin = dp(9);

        customRow.addView(apply, applyParams);

        apply.setOnClickListener(v -> {
            String raw = customInput.getText().toString().trim();

            try {
                int minutes = Integer.parseInt(raw);

                if (minutes < 1 || minutes > 1440) {
                    throw new NumberFormatException();
                }

                saveInterval(minutes);

            } catch (NumberFormatException e) {
                Toast.makeText(
                        this,
                        "Введи число от 1 до 1440",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        customContent.addView(customRow);
        root.addView(customCard);

        gap(root, 14);

        MaterialCardView infoCard = card();
        LinearLayout info = cardContent(infoCard);

        info.addView(
                text("Как работает мониторинг", 14, true)
        );

        gap(info, 6);

        TextView infoText = text(
                "Проверка выполняется через мобильную сеть и пропускается, если обнаружен VPN. "
                        + "Также выполняется проверка при разблокировке телефона. "
                        + "Android и энергосбережение могут ограничивать длительную фоновую работу.",
                12,
                false
        );

        infoText.setTextColor(secondaryColor());
        infoText.setLineSpacing(dp(3), 1f);

        info.addView(infoText);
        root.addView(infoCard);
    }

    private void buildSettingsScreen(LinearLayout root) {
        addScreenHeader(
                root,
                "Настройки",
                "Оформление и дополнительные функции"
        );

        gap(root, 18);

        MaterialCardView appearanceCard = card();
        LinearLayout appearance = cardContent(appearanceCard);

        appearance.addView(
                text("Внешний вид", 16, true)
        );

        gap(appearance, 12);

        MaterialSwitch themeSwitch = new MaterialSwitch(this);
        styleSwitch(themeSwitch);

        themeSwitch.setText("Тёмная тема");
        themeSwitch.setTextColor(foregroundColor());
        themeSwitch.setChecked(darkMode());

        appearance.addView(themeSwitch);

        themeSwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit()
                    .putBoolean("dark_theme", checked)
                    .apply();

            setTab(TAB_SETTINGS);
        });

        gap(appearance, 8);

        MaterialSwitch dynamicSwitch = new MaterialSwitch(this);
        styleSwitch(dynamicSwitch);

        dynamicSwitch.setText("Динамические цвета Android");
        dynamicSwitch.setTextColor(foregroundColor());

        dynamicSwitch.setChecked(dynamicColorsEnabled());

        appearance.addView(dynamicSwitch);

        dynamicSwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit()
                    .putBoolean("dynamic_colors", checked)
                    .apply();

            recreate();
        });

        TextView dynamicHint = text(
                Build.VERSION.SDK_INT >= 31
                        ? "Использовать палитру оформления телефона"
                        : "Доступно на Android 12 и новее",
                12,
                false
        );

        dynamicHint.setTextColor(secondaryColor());
        appearance.addView(dynamicHint);

        root.addView(appearanceCard);

        gap(root, 16);

        MaterialCardView colorCard = card();
        LinearLayout colors = cardContent(colorCard);

        colors.addView(
                text("Акцентный цвет", 16, true)
        );

        TextView colorHint = text(
                "Для ручного выбора отключи динамические цвета",
                12,
                false
        );

        colorHint.setTextColor(secondaryColor());
        colors.addView(colorHint);

        gap(colors, 10);

        for (int rowIndex = 0; rowIndex < 3; rowIndex++) {
            LinearLayout colorRow = makeRow();

            for (int col = 0; col < 3; col++) {
                int index = rowIndex * 3 + col;

                if (index >= ACCENT_COLORS.length) {
                    break;
                }

                final int selectedColor = ACCENT_COLORS[index];

                MaterialButton colorButton =
                        button(ACCENT_NAMES[index], false);

                colorButton.setTextSize(12);

                colorButton.setTextColor(
                        isLightColor(selectedColor)
                                ? Color.rgb(35, 35, 35)
                                : Color.WHITE
                );

                colorButton.setBackgroundTintList(
                        ColorStateList.valueOf(selectedColor)
                );

                colorButton.setStrokeWidth(dp(1));

                colorButton.setStrokeColor(
                        ColorStateList.valueOf(
                                withAlpha(foregroundColor(), 45)
                        )
                );

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                0,
                                dp(42),
                                1f
                        );

                params.setMargins(dp(3), 0, dp(3), 0);

                colorRow.addView(colorButton, params);

                colorButton.setOnClickListener(v -> {
                    prefs.edit()
                            .putInt("accent_color", selectedColor)
                            .putBoolean("dynamic_colors", false)
                            .apply();

                    setTab(TAB_SETTINGS);
                });
            }

            colors.addView(colorRow);

            if (rowIndex < 2) {
                gap(colors, 7);
            }
        }

        gap(colors, 13);

        EditText hexInput = new EditText(this);

        hexInput.setSingleLine(true);
        hexInput.setHint("Свой HEX, например #5C7DFF");

        hexInput.setTextColor(foregroundColor());
        hexInput.setHintTextColor(secondaryColor());

        hexInput.setPadding(dp(12), 0, dp(12), 0);

        hexInput.setBackground(
                roundDrawable(surfaceAltColor(), dp(13))
        );

        colors.addView(
                hexInput,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50)
                )
        );

        gap(colors, 8);

        MaterialButton applyHex = button("Применить HEX", true);

        colors.addView(
                applyHex,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46)
                )
        );

        applyHex.setOnClickListener(v -> {
            try {
                int color = Color.parseColor(
                        hexInput.getText().toString().trim()
                );

                prefs.edit()
                        .putInt("accent_color", color)
                        .putBoolean("dynamic_colors", false)
                        .apply();

                setTab(TAB_SETTINGS);

            } catch (Exception e) {
                Toast.makeText(
                        this,
                        "Неверный HEX-код",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        root.addView(colorCard);

        gap(root, 16);

        MaterialCardView islandCard = card();
        LinearLayout island = cardContent(islandCard);

        island.addView(
                text("HyperIsland", 16, true)
        );

        TextView islandHint = text(
                "Отправляет тестовое Android-уведомление. Появление именно в HyperIsland "
                        + "зависит от поддержки и настроек HyperOS.",
                12,
                false
        );

        islandHint.setTextColor(secondaryColor());
        island.addView(islandHint);

        gap(island, 8);

        MaterialSwitch islandSwitch = new MaterialSwitch(this);
        styleSwitch(islandSwitch);

        islandSwitch.setText("Разрешить тест HyperIsland");
        islandSwitch.setTextColor(foregroundColor());

        islandSwitch.setChecked(
                prefs.getBoolean("hyperisland", false)
        );

        island.addView(islandSwitch);

        MaterialButton islandTest =
                button("Отправить тестовое уведомление", true);

        LinearLayout.LayoutParams islandButtonParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        islandButtonParams.topMargin = dp(9);

        island.addView(islandTest, islandButtonParams);

        islandTest.setEnabled(islandSwitch.isChecked());

        islandTest.setAlpha(
                islandSwitch.isChecked() ? 1f : 0.45f
        );

        islandSwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit()
                    .putBoolean("hyperisland", checked)
                    .apply();

            islandTest.setEnabled(checked);
            islandTest.setAlpha(checked ? 1f : 0.45f);
        });

        islandTest.setOnClickListener(v -> {
            if (islandSwitch.isChecked()) {
                sendHyperIslandTest();
            }
        });

        root.addView(islandCard);

        gap(root, 16);

        MaterialCardView channelsCard = card();
        LinearLayout channels = cardContent(channelsCard);

        channels.addView(text("Наши каналы", 16, true));
        gap(channels, 10);

        MaterialButton maxChannelButton =
                button("Наш канал в MAX", false);

        channels.addView(
                maxChannelButton,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46)
                )
        );

        maxChannelButton.setOnClickListener(v -> openExternalLink(
                "https://max.ru/join/7_jaRLsG8Po7S8WsbRnnUyDz4-uS2ThCpy5squf3bS8"
        ));

        gap(channels, 8);

        MaterialButton telegramChannelButton =
                button("Наш канал в Telegram", false);

        channels.addView(
                telegramChannelButton,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46)
                )
        );

        telegramChannelButton.setOnClickListener(v -> openExternalLink(
                "https://t.me/pu1iusschecker"
        ));

        root.addView(channelsCard);

        gap(root, 16);

        MaterialCardView historyCard = card();
        LinearLayout history = cardContent(historyCard);

        LinearLayout historyRow = makeRow();
        LinearLayout historyLabels = makeColumn();

        historyLabels.addView(
                text("История изменений", 15, true)
        );

        TextView historyHint = text(
                "Все обновления WhiteList Checker Alpha",
                12,
                false
        );

        historyHint.setTextColor(secondaryColor());
        historyLabels.addView(historyHint);

        historyRow.addView(
                historyLabels,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView historyArrow = text("›", 27, false);
        historyArrow.setTextColor(secondaryColor());
        historyRow.addView(historyArrow);

        history.addView(historyRow);

        historyCard.setClickable(true);
        historyCard.setFocusable(true);
        historyCard.setOnClickListener(v -> showChangelog());

        root.addView(historyCard);

        gap(root, 14);

        TextView version = text(
                "WhiteList Checker Alpha · " + getAppVersionName(),
                11,
                false
        );

        version.setTextColor(secondaryColor());
        version.setGravity(Gravity.CENTER);

        root.addView(
                version,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(28)
                )
        );
    }

    private String getAppVersionName() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return getPackageManager()
                        .getPackageInfo(
                                getPackageName(),
                                android.content.pm.PackageManager.PackageInfoFlags.of(0)
                        ).versionName;
            }

            return getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.6";
        }
    }

    private void showChangelog() {
        int background = backgroundColor();
        int foreground = foregroundColor();
        int secondary = secondaryColor();
        int accentColor = accent();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setBackgroundColor(background);
        scroll.setPadding(
                dp(16),
                dp(8),
                dp(16),
                dp(12)
        );

        LinearLayout container = makeColumn();

        scroll.addView(
                container,
                new ScrollView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        addReleaseCard(
                container,
                "1.6",
                new String[]{
                        "Обновление оформления Material You.",
                        "Анимации переходов между разделами.",
                        "Исправление отображения нижней панели навигации.",
                        "Добавлены ссылки на каналы MAX и Telegram.",
                        "Добавлен раздел истории изменений."
                },
                background,
                foreground,
                secondary,
                accentColor
        );

        new android.app.AlertDialog.Builder(this)
                .setTitle("История изменений")
                .setView(scroll)
                .setPositiveButton("Закрыть", null)
                .show();
    }

    private void addReleaseCard(
            LinearLayout parent,
            String version,
            String[] changes,
            int background,
            int foreground,
            int secondary,
            int accentColor
    ) {
        MaterialCardView releaseCard = card();
        releaseCard.setCardBackgroundColor(surfaceColor());
        LinearLayout releaseContent = cardContent(releaseCard);

        TextView releaseTitle = text(
                "Версия " + version,
                18,
                true
        );
        releaseTitle.setTextColor(accentColor);
        releaseContent.addView(releaseTitle);

        TextView subtitle = text("Что нового", 12, true);
        subtitle.setTextColor(secondary);

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
        subtitleParams.topMargin = dp(8);
        releaseContent.addView(subtitle, subtitleParams);

        for (String change : changes) {
            TextView item = text("•  " + change, 14, false);
            item.setTextColor(foreground);
            item.setLineSpacing(dp(3), 1f);

            LinearLayout.LayoutParams itemParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
            itemParams.topMargin = dp(8);
            releaseContent.addView(item, itemParams);
        }

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
        cardParams.bottomMargin = dp(12);
        parent.addView(releaseCard, cardParams);
    }

    private void openExternalLink(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(android.net.Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Не удалось открыть ссылку",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void addScreenHeader(
            LinearLayout root,
            String title,
            String subtitle
    ) {
        root.addView(text(title, 25, true));

        TextView description = text(subtitle, 12, false);
        description.setTextColor(secondaryColor());

        root.addView(description);
    }

    private void setMonitoringEnabled(boolean enabled) {
        prefs.edit()
                .putBoolean("monitoring", enabled)
                .apply();

        startMonitoringService(
                enabled
                        ? MonitoringService.ACTION_ENABLE
                        : MonitoringService.ACTION_DISABLE
        );

        updateResults();
    }

    private int getIntervalMinutes() {
        int minutes = prefs.getInt("interval_minutes", 5);

        return Math.max(1, Math.min(1440, minutes));
    }

    private void saveInterval(int minutes) {
        int safeMinutes = Math.max(1, Math.min(1440, minutes));

        prefs.edit()
                .putInt("interval_minutes", safeMinutes)
                .apply();

        if (prefs.getBoolean("monitoring", false)) {
            startMonitoringService(
                    MonitoringService.ACTION_ENABLE
            );
        }

        Toast.makeText(
                this,
                "Интервал: " + formatInterval(safeMinutes),
                Toast.LENGTH_SHORT
        ).show();

        setTab(TAB_MONITOR);
    }

    private String formatInterval(int minutes) {
        if (minutes < 60) {
            return minutes + " мин.";
        }

        if (minutes % 60 == 0) {
            return (minutes / 60) + " ч.";
        }

        return (minutes / 60) + " ч. " + (minutes % 60) + " мин.";
    }

    private void startMonitoringService(String action) {
        Intent intent = new Intent(this, MonitoringService.class);
        intent.setAction(action);

        try {
            if (MonitoringService.ACTION_DISABLE.equals(action)) {
                startService(intent);
            } else if (Build.VERSION.SDK_INT >= 26) {
                ContextCompat.startForegroundService(this, intent);
            } else {
                startService(intent);
            }
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Не удалось запустить мониторинг: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private boolean checkSkippedBecauseOfVpn() {
        return prefs.getBoolean("check_skipped_vpn", false);
    }

    private String availability(String key) {
        if (checkSkippedBecauseOfVpn()) {
            return "Не проверен";
        }

        if (!prefs.contains(key)) {
            return "Ожидает";
        }

        return prefs.getBoolean(key, false)
                ? "Доступен"
                : "Недоступен";
    }

    private int availabilityColor(String key) {
        if (checkSkippedBecauseOfVpn() || !prefs.contains(key)) {
            return secondaryColor();
        }

        return prefs.getBoolean(key, false)
                ? successColor()
                : errorColor();
    }

    private void updateServiceCard(ServiceCard card, String key) {
        if (card == null) {
            return;
        }

        card.status.setText(availability(key));

        int color = availabilityColor(key);

        card.status.setTextColor(color);
        card.dot.setBackground(circleDrawable(color));
    }

    private void updateResults() {
        if (prefs == null) {
            return;
        }

        String state = prefs.getString(
                "state",
                "Готов к проверке"
        );

        if (statusText != null) {
            statusText.setText(state);
        }

        if (lastCheckText != null) {
            lastCheckText.setText(getLastCheckText());
        }

        if (stateDot != null) {
            stateDot.setBackground(
                    circleDrawable(stateColor(state))
            );
        }

        updateServiceCard(googleCard, "google");
        updateServiceCard(yandexCard, "yandex");
        updateServiceCard(maxCard, "max");

        String vpn = prefs.getString(
                "vpn",
                "VPN: неизвестно"
        );

        if (vpnText != null) {
            vpnText.setText(vpn);

            vpnText.setTextColor(
                    vpn.contains("VPN обнаружен")
                            && !vpn.contains("VPN не обнаружен")
                            ? warningColor()
                            : secondaryColor()
            );
        }

        boolean enabled = prefs.getBoolean("monitoring", false);
        String interval = formatInterval(getIntervalMinutes());

        if (monitorSummaryText != null) {
            monitorSummaryText.setText(
                    (enabled ? "Включён" : "Выключен")
                            + " · проверка каждые " + interval
            );
        }

        if (monitorStatusText != null) {
            monitorStatusText.setText(
                    enabled
                            ? "Мониторинг включён · интервал " + interval
                            : "Мониторинг выключен"
            );

            monitorStatusText.setTextColor(
                    enabled ? successColor() : secondaryColor()
            );
        }

        if (monitorSwitch != null
                && monitorSwitch.isChecked() != enabled) {

            updatingSwitch = true;
            monitorSwitch.setChecked(enabled);
            updatingSwitch = false;
        }
    }

    private String getLastCheckText() {
        long timestamp = prefs.getLong("last_check", 0L);

        if (timestamp <= 0L) {
            return "Ещё не проверяли";
        }

        String time = DateFormat.getTimeFormat(this)
                .format(new Date(timestamp));

        return "Последняя проверка · " + time;
    }

    private int stateColor(String state) {
        if (state == null) {
            return accent();
        }

        if (state.contains("выключены")) {
            return successColor();
        }

        if (state.contains("включены")
                || state.contains("ограничен")
                || state.contains("Отключите VPN")) {
            return warningColor();
        }

        if (state.contains("недоступен")
                || state.contains("недоступна")
                || state.contains("Ошибка")) {
            return errorColor();
        }

        return accent();
    }

    private GradientDrawable circleDrawable(int color) {
        GradientDrawable drawable = new GradientDrawable();

        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);

        return drawable;
    }

    private GradientDrawable roundDrawable(
            int color,
            int radius
    ) {
        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(radius);

        return drawable;
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(
                alpha,
                Color.red(color),
                Color.green(color),
                Color.blue(color)
        );
    }

    private boolean isLightColor(int color) {
        double luminance = (
                0.299 * Color.red(color)
                        + 0.587 * Color.green(color)
                        + 0.114 * Color.blue(color)
        ) / 255.0;

        return luminance > 0.68;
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

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(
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

    @Override
    protected void onResume() {
        super.onResume();
        updateResults();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
