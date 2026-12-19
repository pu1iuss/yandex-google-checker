package com.checker.yandexgoogle;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.Gravity;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {

    private ConnectivityManager cm;
    private TextView status, google, yandex;
    private Button checkButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        cm = (ConnectivityManager)
                getSystemService(CONNECTIVITY_SERVICE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 50, 35, 35);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("Проверка интернета");
        title.setTextSize(26);

        status = new TextView(this);
        status.setText("Готов к проверке");
        status.setTextSize(18);

        google = new TextView(this);
        google.setText("Google: не проверен");
        google.setTextSize(18);

        yandex = new TextView(this);
        yandex.setText("Яндекс: не проверен");
        yandex.setTextSize(18);

        checkButton = new Button(this);
        checkButton.setText("ПРОВЕРИТЬ");

        layout.addView(title);
        layout.addView(status);
        layout.addView(google);
        layout.addView(yandex);
        layout.addView(checkButton);

        setContentView(layout);

        checkButton.setOnClickListener(v -> startCheck());
    }

    private boolean isVpnActive() {
        Network active = cm.getActiveNetwork();

        if (active == null) return false;

        NetworkCapabilities caps =
                cm.getNetworkCapabilities(active);

        return caps != null &&
                caps.hasTransport(
                        NetworkCapabilities.TRANSPORT_VPN);
    }

    private void startCheck() {

        if (isVpnActive()) {
            status.setText("VPN обнаружен! Проверка отменена.");
            return;
        }

        status.setText("Ищем мобильную сеть...");
        google.setText("Google: ожидание");
        yandex.setText("Яндекс: ожидание");
        checkButton.setEnabled(false);

        NetworkRequest request = new NetworkRequest.Builder()
                .addTransportType(
                        NetworkCapabilities.TRANSPORT_CELLULAR)
                .build();

        AtomicBoolean finished = new AtomicBoolean(false);

        Handler handler = new Handler(Looper.getMainLooper());

        ConnectivityManager.NetworkCallback callback =
                new ConnectivityManager.NetworkCallback() {

            @Override
            public void onAvailable(Network network) {

                if (!finished.compareAndSet(false, true))
                    return;

                handler.removeCallbacksAndMessages(null);

                if (isVpnActive()) {
                    finishCheck(null, true);
                    return;
                }

                cm.bindProcessToNetwork(network);

                new Thread(() -> {
                    boolean g = checkSite(
                            network, "https://www.google.com/generate_204");

                    boolean y = checkSite(
                            network, "https://ya.ru/");

                    cm.bindProcessToNetwork(null);

                    runOnUiThread(() -> {
                        google.setText("Google: " +
                                (g ? "ДОСТУПЕН" : "НЕДОСТУПЕН"));

                        yandex.setText("Яндекс: " +
                                (y ? "ДОСТУПЕН" : "НЕДОСТУПЕН"));

                        status.setText("Проверка завершена через мобильную сеть");
                        checkButton.setEnabled(true);
                    });

                    try {
                        cm.unregisterNetworkCallback(this);
                    } catch (Exception ignored) {}
                }).start();
            }

            @Override
            public void onUnavailable() {
                if (!finished.compareAndSet(false, true))
                    return;

                finishCheck(null, false);
            }
        };

        try {
            cm.requestNetwork(request, callback, 15000);
        } catch (Exception e) {
            finishCheck(callback, false);
            return;
        }

        handler.postDelayed(() -> {
            if (finished.compareAndSet(false, true)) {
                finishCheck(callback, false);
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

    private void finishCheck(
            ConnectivityManager.NetworkCallback callback,
            boolean vpn) {

        if (callback != null) {
            try {
                cm.unregisterNetworkCallback(callback);
            } catch (Exception ignored) {}
        }

        runOnUiThread(() -> {
            status.setText(vpn
                    ? "VPN обнаружен! Проверка отменена."
                    : "Мобильная сеть недоступна.");

            checkButton.setEnabled(true);
        });
    }

    @Override
    protected void onDestroy() {
        cm.bindProcessToNetwork(null);
        super.onDestroy();
    }
}
