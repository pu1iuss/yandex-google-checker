package com.checker.yandexgoogle;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {

    private ConnectivityManager cm;
    private TextView status, networkInfo;
    private TextView googleResult, yandexResult;
    private TextView googleDetail, yandexDetail;
    private Button checkButton;

    private final Handler handler =
            new Handler(Looper.getMainLooper());
    private ConnectivityManager.NetworkCallback callback;
    private AtomicBoolean finished;

    private final int BG = Color.rgb(11, 18, 32);
    private final int CARD = Color.rgb(25, 37, 56);
    private final int BLUE = Color.rgb(45, 120, 235);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(155, 171, 195);
    private final int GREEN = Color.rgb(46, 210, 145);
    private final int RED = Color.rgb(255, 90, 105);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        cm = (ConnectivityManager)
                getSystemService(CONNECTIVITY_SERVICE);

        buildInterface();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private void buildInterface() {

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(30), dp(22), dp(25));

        scroll.addView(root);

        TextView brand = text("●  WHITELIST CHECKER", 14, GREEN);
        brand.setTypeface(null, Typeface.BOLD);
        root.addView(brand);

        TextView title = text("WhiteList Checker", 28, WHITE);
        title.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(15);
        root.addView(title, titleParams);

        TextView version = text("Версия 1.1 alpha", 13, MUTED);
        root.addView(version);

        TextView subtitle = text(
                "Проверка доступности сервисов через мобильный интернет",
                14, MUTED);

        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(-1, -2);
        subParams.topMargin = dp(7);
        subParams.bottomMargin = dp(25);
        root.addView(subtitle, subParams);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(dp(18), dp(18), dp(18), dp(18));
        statusCard.setBackground(shape(CARD, 20));

        TextView statusTitle =
                text("СОСТОЯНИЕ ПРОВЕРКИ", 11, MUTED);
        statusTitle.setTypeface(null, Typeface.BOLD);
        statusCard.addView(statusTitle);

        status = text("Готов к проверке", 19, WHITE);
        status.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(12);
        statusCard.addView(status, statusParams);

        networkInfo = text(
                "Мобильная сеть: ожидает проверки",
                13, MUTED);

        LinearLayout.LayoutParams netParams =
                new LinearLayout.LayoutParams(-1, -2);
        netParams.topMargin = dp(9);
        statusCard.addView(networkInfo, netParams);

        root.addView(statusCard);

        TextView servicesTitle =
                text("ПРОВЕРКА СЕРВИСОВ", 12, MUTED);
        servicesTitle.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams servicesParams =
                new LinearLayout.LayoutParams(-1, -2);
        servicesParams.topMargin = dp(27);
        servicesParams.bottomMargin = dp(12);
        root.addView(servicesTitle, servicesParams);

        root.addView(createServiceCard("Google", true));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(12);

        root.addView(createServiceCard("Яндекс", false),
                cardParams);

        checkButton = new Button(this);
        checkButton.setText("НАЧАТЬ ПРОВЕРКУ");
        checkButton.setTextColor(WHITE);
        checkButton.setTextSize(15);
        checkButton.setTypeface(null, Typeface.BOLD);
        checkButton.setAllCaps(false);
        checkButton.setBackground(shape(BLUE, 16));
        checkButton.setPadding(dp(10), dp(17), dp(10), dp(17));

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(-1, -2);
        buttonParams.topMargin = dp(25);
        root.addView(checkButton, buttonParams);

        TextView footer = text(
                "Проверка выполняется только через мобильную сеть.",
                12, MUTED);
        footer.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams footerParams =
                new LinearLayout.LayoutParams(-1, -2);
        footerParams.topMargin = dp(18);
        root.addView(footer, footerParams);

        setContentView(scroll);

        checkButton.setOnClickListener(v -> startCheck());
    }

    private View createServiceCard(String name, boolean isGoogle) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(17), dp(18), dp(17));
        card.setBackground(shape(CARD, 18));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView icon = text(
                isGoogle ? "G" : "Я",
                23, isGoogle ? BLUE : RED);
        icon.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(35), -2);
        row.addView(icon, iconParams);

        TextView serviceName = text(name, 19, WHITE);
        serviceName.setTypeface(null, Typeface.BOLD);
        row.addView(serviceName);

        card.addView(row);

        TextView result = text("Не проверен", 16, MUTED);
        result.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams resultParams =
                new LinearLayout.LayoutParams(-1, -2);
        resultParams.topMargin = dp(14);
        card.addView(result, resultParams);

        TextView detail = text(
                "Ожидает проверки",
                12, MUTED);

        LinearLayout.LayoutParams detailParams =
                new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(5);
        card.addView(detail, detailParams);

        if (isGoogle) {
            googleResult = result;
            googleDetail = detail;
        } else {
            yandexResult = result;
            yandexDetail = detail;
        }

        return card;
    }

    private boolean isVpnActive() {
        for (Network n : cm.getAllNetworks()) {
            NetworkCapabilities caps =
                    cm.getNetworkCapabilities(n);

            if (caps != null &&
                    caps.hasTransport(
                            NetworkCapabilities.TRANSPORT_VPN)) {
                return true;
            }
        }
        return false;
    }

    private void startCheck() {

        if (isVpnActive()) {
            status.setText("VPN обнаружен!");
            networkInfo.setText(
                    "Отключи VPN перед проверкой.");
            return;
        }

        status.setText("Ищем мобильную сеть...");
        networkInfo.setText("Ожидание подключения 4G / 5G");

        googleResult.setText("Ожидание...");
        yandexResult.setText("Ожидание...");
        googleDetail.setText("Подключение...");
        yandexDetail.setText("Подключение...");

        checkButton.setEnabled(false);

        finished = new AtomicBoolean(false);

        NetworkRequest request =
                new NetworkRequest.Builder()
                        .addTransportType(
                                NetworkCapabilities.TRANSPORT_CELLULAR)
                        .build();

        callback = new ConnectivityManager.NetworkCallback() {

            @Override
            public void onAvailable(Network network) {

                if (!finished.compareAndSet(false, true))
                    return;

                handler.removeCallbacksAndMessages(null);

                if (isVpnActive()) {
                    finishUI(false, false, "VPN обнаружен!");
                    unregister();
                    return;
                }

                runOnUiThread(() -> {
                    status.setText("Выполняется проверка...");
                    networkInfo.setText(
                            "Мобильная сеть подключена");
                });

                new Thread(() -> {

                    boolean g = checkSite(
                            network,
                            "https://www.google.com/generate_204");

                    boolean y = checkSite(
                            network,
                            "https://ya.ru/");

                    runOnUiThread(() -> {
                        finishUI(g, y, "Проверка завершена");
                        networkInfo.setText(
                                "Результат получен через мобильную сеть");
                    });

                    unregister();

                }).start();
            }

            @Override
            public void onUnavailable() {
                if (!finished.compareAndSet(false, true))
                    return;

                finishUI(false, false,
                        "Мобильная сеть недоступна");
                unregister();
            }
        };

        try {
            cm.requestNetwork(request, callback, 15000);
        } catch (Exception e) {
            finished.set(true);
            finishUI(false, false,
                    "Не удалось запросить мобильную сеть");
            unregister();
            return;
        }

        handler.postDelayed(() -> {
            if (finished.compareAndSet(false, true)) {
                finishUI(false, false,
                        "Время ожидания истекло");
                unregister();
            }
        }, 17000);
    }

    private boolean checkSite(Network network, String address) {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(address);
            connection = (HttpURLConnection)
                    network.openConnection(url);

            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(true);

            int code = connection.getResponseCode();

            return code >= 200 && code < 400;

        } catch (Exception e) {
            return false;
        } finally {
            if (connection != null)
                connection.disconnect();
        }
    }

    private void finishUI(boolean google, boolean yandex,
                          String message) {

        status.setText(message);

        googleResult.setText(
                google ? "● ДОСТУПЕН" : "● НЕДОСТУПЕН");

        googleResult.setTextColor(google ? GREEN : RED);

        yandexResult.setText(
                yandex ? "● ДОСТУПЕН" : "● НЕДОСТУПЕН");

        yandexResult.setTextColor(yandex ? GREEN : RED);

        googleDetail.setText("Проверка Google завершена");
        yandexDetail.setText("Проверка Яндекса завершена");

        checkButton.setEnabled(true);
    }

    private void unregister() {
        if (callback != null) {
            try {
                cm.unregisterNetworkCallback(callback);
            } catch (Exception ignored) {}
            callback = null;
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        unregister();
        super.onDestroy();
    }
}
