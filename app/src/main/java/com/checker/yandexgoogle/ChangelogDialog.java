package com.checker.yandexgoogle;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;

public final class ChangelogDialog {

    private static final String PREFS = "checker_settings";

    private static class Release {
        final String version;
        final String[] changes;

        Release(String version, String... changes) {
            this.version = version;
            this.changes = changes;
        }
    }

    private static final Release[] RELEASES = {
            new Release(
                    "1.7",
                    "Обновлён фон: добавлены редкие звёздочки, круги и квадраты.",
                    "Обновлена иконка приложения и значок уведомлений.",
                    "Обновлена типографика главного экрана.",
                    "Улучшены уведомления со статусами Google, Яндекса и MAX.",
                    "Добавлена настройка уведомлений для HyperBridge."
            ),
            new Release(
                    "1.6",
                    "Обновление оформления Material You.",
                    "Анимации переходов между разделами.",
                    "Исправление отображения нижней панели навигации.",
                    "Добавлены ссылки на каналы MAX и Telegram.",
                    "Добавлен раздел истории изменений."
            )
    };

    private static int dp(Activity activity, int value) {
        return (int) (
                value * activity.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private static int accent(Activity activity) {
        TypedValue value = new TypedValue();

        if (activity.getTheme().resolveAttribute(
                com.google.android.material.R.attr.colorPrimary,
                value,
                true
        )) {
            return value.data;
        }

        return activity.getSharedPreferences(
                PREFS,
                Activity.MODE_PRIVATE
        ).getInt("accent_color", Color.rgb(92, 125, 255));
    }

    private static TextView makeText(
            Activity activity,
            String value,
            int size,
            int color,
            boolean bold
    ) {
        TextView text = new TextView(activity);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return text;
    }

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }

        boolean dark = activity.getSharedPreferences(
                PREFS,
                Activity.MODE_PRIVATE
        ).getBoolean("dark_theme", true);

        int accent = accent(activity);
        int background = dark
                ? Color.rgb(19, 20, 27)
                : Color.rgb(247, 247, 251);
        int surface = dark
                ? Color.rgb(31, 32, 41)
                : Color.WHITE;
        int foreground = dark
                ? Color.rgb(245, 245, 250)
                : Color.rgb(30, 31, 39);
        int secondary = dark
                ? Color.rgb(175, 177, 190)
                : Color.rgb(105, 108, 121);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setBackgroundColor(background);
        scroll.setPadding(
                dp(activity, 16),
                dp(activity, 8),
                dp(activity, 16),
                dp(activity, 12)
        );

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(
                container,
                new ScrollView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        for (Release release : RELEASES) {
            MaterialCardView card = new MaterialCardView(activity);
            card.setRadius(dp(activity, 20));
            card.setCardElevation(0f);
            card.setCardBackgroundColor(surface);
            card.setStrokeWidth(dp(activity, 1));
            card.setStrokeColor(
                    ColorStateList.valueOf(
                            dark
                                    ? Color.rgb(65, 66, 78)
                                    : Color.rgb(224, 225, 235)
                    )
            );

            LinearLayout content = new LinearLayout(activity);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(
                    dp(activity, 17),
                    dp(activity, 16),
                    dp(activity, 17),
                    dp(activity, 16)
            );

            TextView version = makeText(
                    activity,
                    "Версия " + release.version,
                    19,
                    accent,
                    true
            );
            content.addView(version);

            TextView description = makeText(
                    activity,
                    "Что нового",
                    12,
                    secondary,
                    true
            );

            LinearLayout.LayoutParams descriptionParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
            descriptionParams.topMargin = dp(activity, 9);
            content.addView(description, descriptionParams);

            for (String change : release.changes) {
                TextView item = makeText(
                        activity,
                        "•  " + change,
                        14,
                        foreground,
                        false
                );
                item.setLineSpacing(dp(activity, 3), 1f);

                LinearLayout.LayoutParams itemParams =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );
                itemParams.topMargin = dp(activity, 8);
                content.addView(item, itemParams);
            }

            card.addView(content);

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
            cardParams.bottomMargin = dp(activity, 12);
            container.addView(card, cardParams);
        }

        new AlertDialog.Builder(activity)
                .setTitle("История изменений")
                .setView(scroll)
                .setPositiveButton("Закрыть", null)
                .show();
    }

    private ChangelogDialog() {
    }
}
