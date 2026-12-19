
package com.checker.yandexgoogle;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

public class MonitoringService extends Service {

    public static final String ACTION_ENABLE =
            "com.checker.yandexgoogle.ENABLE";

    public static final String ACTION_DISABLE =
            "com.checker.yandexgoogle.DISABLE";

    public static final String ACTION_CHECK_NOW =
            "com.checker.yandexgoogle.CHECK_NOW";

    private static final String PREFS = "checker_settings";

    private static final String MONITOR_CHANNEL =
            "monitoring_channel";

    private static final String ALERT_CHANNEL =
            "alert_channel_v15";

    private static final int ONGOING_ID = 101;
    private static final int ALERT_ID = 102;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final AtomicBoolean checking =
            new AtomicBoolean(false);

    private SharedPreferences prefs;
    private ConnectivityManager cm;

    private BroadcastReceiver unlockReceiver;

    private boolean receiverRegistered = false;
    private volatile boolean oneShot = false;

    private final Runnable periodicCheck = new Runnable() {
        @Override
        public void run() {

            if (!prefs.getBoolean("monitoring", false)) {
                return;
            }

            runCheck();

            handler.postDelayed(this, getIntervalMillis());
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        cm = (ConnectivityManager)
                getSystemService(CONNECTIVITY_SERVICE);

        createNotificationChannels();
    }

    @Override
    public int onStartCommand(
            Intent intent,
            int flags,
            int startId
    ) {

        String action = intent == null
                ? ACTION_ENABLE
                : intent.getAction();

        if (ACTION_DISABLE.equals(action)) {

            prefs.edit()
                    .putBoolean("monitoring", false)
                    .apply();

            handler.removeCallbacks(periodicCheck);
            unregisterUnlockReceiver();

            stopForeground(true);
            stopSelf();

            return START_NOT_STICKY;
        }

        startForegroundNotification();

        if (ACTION_ENABLE.equals(action)) {

            prefs.edit()
                    .putBoolean("monitoring", true)
                    .apply();

            oneShot = false;

            registerUnlockReceiver();

            handler.removeCallbacks(periodicCheck);

            runCheck();

            handler.postDelayed(
                    periodicCheck,
                    getIntervalMillis()
            );

        } else if (ACTION_CHECK_NOW.equals(action)) {

            oneShot = !prefs.getBoolean("monitoring", false);

            runCheck();
        }

        return START_STICKY;
    }

    private long getIntervalMillis() {

        int minutes = prefs.getInt(
                "interval_minutes",
                5
        );

        if (minutes < 1) {
            minutes = 1;
        }

        if (minutes > 1440) {
            minutes = 1440;
        }

        return minutes * 60 * 1000L;
    }

    /**
     * PendingIntent для кнопки «Проверить».
     */
    private PendingIntent getCheckNowPendingIntent() {

        Intent intent = new Intent(
                this,
                MonitoringService.class
        );

        intent.setAction(ACTION_CHECK_NOW);

        int flags =
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            return PendingIntent.getForegroundService(
                    this,
                    103,
                    intent,
                    flags
            );
        }

        return PendingIntent.getService(
                this,
                103,
                intent,
                flags
        );
    }

    private void registerUnlockReceiver() {

        if (receiverRegistered) return;

        unlockReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(
                    Context context,
                    Intent intent
            ) {

                if (Intent.ACTION_USER_PRESENT.equals(
                        intent.getAction()
                )) {
                    runCheck();
                }
            }
        };

        IntentFilter filter = new IntentFilter(
                Intent.ACTION_USER_PRESENT
        );

        ContextCompat.registerReceiver(
                this,
                unlockReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
        );

        receiverRegistered = true;
    }

    private void unregisterUnlockReceiver() {

        if (!receiverRegistered) return;

        try {
            unregisterReceiver(unlockReceiver);
        } catch (Exception ignored) {
        }

        receiverRegistered = false;
        unlockReceiver = null;
    }

    private boolean isVpnActive() {

        if (cm == null) return false;

        try {
            for (Network network : cm.getAllNetworks()) {

                NetworkCapabilities caps =
                        cm.getNetworkCapabilities(network);

                if (caps != null &&
                        caps.hasTransport(
                                NetworkCapabilities.TRANSPORT_VPN
                        )) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }

        return false;
    }

    private Network findCellularNetwork() {

        if (cm == null) return null;

        try {
            for (Network network : cm.getAllNetworks()) {

                NetworkCapabilities caps =
                        cm.getNetworkCapabilities(network);

                if (caps == null) continue;

                boolean cellular = caps.hasTransport(
                        NetworkCapabilities.TRANSPORT_CELLULAR
                );

                boolean internet = caps.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_INTERNET
                );

                boolean validated = caps.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED
                );

                if (cellular && internet && validated) {
                    return network;
                }
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private void runCheck() {

        if (!checking.compareAndSet(false, true)) {
            return;
        }

        prefs.edit()
                .putString("state", "Проверка...")
                .apply();

        new Thread(() -> {

            try {

                if (isVpnActive()) {

                    prefs.edit()
                            .putString(
                                    "vpn",
                                    "VPN обнаружен — проверка пропущена"
                            )
                            .putString(
                                    "state",
                                    "Отключите VPN для проверки"
                            )
                            .apply();

                    return;
                }

                Network network = findCellularNetwork();

                if (network == null) {

                    prefs.edit()
                            .putString(
                                    "vpn",
                                    "VPN не обнаружен"
                            )
                            .putString(
                                    "state",
                                    "Мобильная сеть недоступна"
                            )
                            .apply();

                    return;
                }

                boolean google = checkSite(
                        network,
                        "https://www.google.com/generate_204"
                );

                boolean yandex = checkSite(
                        network,
                        "https://ya.ru/"
                );

                boolean max = checkSite(
                        network,
                        "https://max.ru/"
                );

                String state = determineState(
                        google,
                        yandex,
                        max
                );

                saveResult(
                        google,
                        yandex,
                        max,
                        state,
                        "VPN не обнаружен"
                );

            } catch (Exception e) {

                prefs.edit()
                        .putString(
                                "state",
                                "Ошибка проверки"
                        )
                        .apply();

            } finally {

                finishCheck();
            }

        }).start();
    }

    private boolean checkSite(
            Network network,
            String address
    ) {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(address);

            connection = (HttpURLConnection)
                    network.openConnection(url);

            connection.setConnectTimeout(7000);
            connection.setReadTimeout(7000);
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(true);
            connection.setUseCaches(false);

            connection.setRequestProperty(
                    "User-Agent",
                    "WhiteListChecker/1.6"
            );

            int code = connection.getResponseCode();

            return code >= 200 && code < 400;

        } catch (Exception e) {

            return false;

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String determineState(
            boolean google,
            boolean yandex,
            boolean max
    ) {

        if (google && yandex && max) {
            return "Белые списки выключены";
        }

        if (!google && yandex && max) {
            return "Белые списки включены";
        }

        if (!google && !yandex && max) {
            return "Интернет ограничен";
        }

        if (!google && !yandex && !max) {
            return "Интернет недоступен";
        }

        return "Не удалось определить состояние";
    }

    private void saveResult(
            boolean google,
            boolean yandex,
            boolean max,
            String state,
            String vpn
    ) {

        String previous = prefs.getString(
                "last_state",
                ""
        );

        prefs.edit()
                .putBoolean("google", google)
                .putBoolean("yandex", yandex)
                .putBoolean("max", max)
                .putString("state", state)
                .putString("vpn", vpn)
                .putLong(
                        "last_check",
                        System.currentTimeMillis()
                )
                .putString("last_state", state)
                .apply();

        if (!previous.isEmpty() &&
                !previous.equals(state)) {

            sendStateNotification(state);
        }

        updateOngoingNotification();
    }

    private void finishCheck() {

        handler.post(() -> {

            checking.set(false);

            updateOngoingNotification();

            if (oneShot &&
                    !prefs.getBoolean("monitoring", false)) {

                stopForeground(true);
                stopSelf();
            }
        });
    }

    private void createNotificationChannels() {

        if (Build.VERSION.SDK_INT < 26) return;

        NotificationManager manager =
                getSystemService(NotificationManager.class);

        NotificationChannel monitor =
                new NotificationChannel(
                        MONITOR_CHANNEL,
                        "Фоновый мониторинг",
                        NotificationManager.IMPORTANCE_LOW
                );

        monitor.setDescription(
                "Показывает, что WhiteList Checker работает"
        );

        NotificationChannel alerts =
                new NotificationChannel(
                        ALERT_CHANNEL,
                        "Изменения состояния сети",
                        NotificationManager.IMPORTANCE_HIGH
                );

        alerts.setDescription(
                "Звуковые и вибрационные уведомления об изменении состояния сети"
        );

        alerts.enableVibration(true);
        alerts.setVibrationPattern(
                new long[]{0, 300, 150, 300}
        );

        alerts.enableLights(true);

        manager.createNotificationChannel(monitor);
        manager.createNotificationChannel(alerts);
    }

    private Notification buildOngoingNotification() {

        Intent intent = new Intent(this, MainActivity.class);

        PendingIntent pending = PendingIntent.getActivity(
                this,
                1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        int minutes = prefs.getInt(
                "interval_minutes",
                5
        );

        return new NotificationCompat.Builder(
                this,
                MONITOR_CHANNEL
        )
                .setSmallIcon(android.R.drawable.ic_popup_sync)
                .setContentTitle("WhiteList Checker Alpha")
                .setContentText(
                        prefs.getBoolean("monitoring", false)
                                ? "Автопроверка активна · " +
                                  minutes + " мин."
                                : "Выполняется проверка"
                )
                .setContentIntent(pending)
                .addAction(
                        android.R.drawable.ic_menu_search,
                        "Проверить",
                        getCheckNowPendingIntent()
                )
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void startForegroundNotification() {

        Notification notification =
                buildOngoingNotification();

        if (Build.VERSION.SDK_INT >= 34) {

            startForeground(
                    ONGOING_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );

        } else {

            startForeground(
                    ONGOING_ID,
                    notification
            );
        }
    }

    private void updateOngoingNotification() {

        NotificationManagerCompat.from(this).notify(
                ONGOING_ID,
                buildOngoingNotification()
        );
    }

    private void sendStateNotification(String state) {

        Intent intent = new Intent(this, MainActivity.class);

        PendingIntent pending = PendingIntent.getActivity(
                this,
                2,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification =
                new NotificationCompat.Builder(
                        this,
                        ALERT_CHANNEL
                )
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .setContentTitle(
                        "WhiteList Checker: изменение сети"
                )
                .setContentText(state)
                .setStyle(
                        new NotificationCompat.BigTextStyle()
                                .bigText(
                                        "Новое состояние сети: " + state
                                )
                )
                .setContentIntent(pending)
                .addAction(
                        android.R.drawable.ic_menu_search,
                        "Проверить",
                        getCheckNowPendingIntent()
                )
                .setAutoCancel(true)
                .setPriority(
                        NotificationCompat.PRIORITY_HIGH
                )
                .setDefaults(
                        NotificationCompat.DEFAULT_SOUND |
                        NotificationCompat.DEFAULT_VIBRATE
                )
                .build();

        if (Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(
                        android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED) {

            NotificationManagerCompat.from(this).notify(
                    ALERT_ID,
                    notification
            );
        }
    }

    @Override
    public void onDestroy() {

        handler.removeCallbacksAndMessages(null);
        unregisterUnlockReceiver();

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
