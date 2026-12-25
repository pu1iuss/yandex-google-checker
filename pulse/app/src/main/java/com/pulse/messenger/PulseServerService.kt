
package com.pulse.messenger

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

object PulseServerStatus {
    private val mainHandler = Handler(Looper.getMainLooper())

    var isRunning by mutableStateOf(false)
        private set

    var statusText by mutableStateOf("Остановлен")
        private set

    var address by mutableStateOf("")
        private set

    fun setStarting() = update {
        isRunning = false
        statusText = "Запускается..."
        address = ""
    }

    fun setRunning(serverAddress: String) = update {
        isRunning = true
        statusText = if (serverAddress.isBlank()) {
            "Сервер запущен, но локальный IP-адрес не найден. Подключи телефон к Wi-Fi."
        } else {
            "Сервер принимает запросы в локальной сети."
        }
        address = serverAddress
    }

    fun setStopped() = update {
        isRunning = false
        statusText = "Остановлен"
        address = ""
    }

    fun setError(message: String) = update {
        isRunning = false
        statusText = "Ошибка запуска: " + message
        address = ""
    }

    private fun update(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post { action() }
        }
    }
}

class PulseServerService : Service() {

    companion object {
        const val ACTION_START = "com.pulse.messenger.action.START_SERVER"
        const val ACTION_STOP = "com.pulse.messenger.action.STOP_SERVER"

        const val PORT = 8787
        private const val CHANNEL_ID = "pulse_server_status"
        private const val NOTIFICATION_ID = 8787
    }

    @Volatile
    private var startRequested = false

    @Volatile
    private var serverSocket: ServerSocket? = null

    private var serverThread: Thread? = null
    private var clientPool: ThreadPoolExecutor? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPulseServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                promoteToForeground("Запускается...")
                startPulseServer()
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        cleanup(updateStatus = false)
        super.onDestroy()
    }

    private fun promoteToForeground(status: String) {
        val serviceType = if (Build.VERSION.SDK_INT >= 34) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(status),
            serviceType
        )
    }

    private fun startPulseServer() {
        if (startRequested || serverThread?.isAlive == true) return

        startRequested = true
        PulseServerStatus.setStarting()

        serverThread = Thread({ runServerLoop() }, "PulseServerSocket").also {
            it.isDaemon = true
            it.start()
        }
    }

    private fun runServerLoop() {
        var openedSocket: ServerSocket? = null
        var failureMessage: String? = null

        try {
            val socket = ServerSocket()
            socket.reuseAddress = true
            socket.bind(InetSocketAddress("0.0.0.0", PORT), 32)
            openedSocket = socket
            serverSocket = socket

            val pool = ThreadPoolExecutor(
                2,
                4,
                30L,
                TimeUnit.SECONDS,
                ArrayBlockingQueue(24)
            )
            clientPool = pool

            val localIp = findLocalIpv4Address()
            val displayAddress = localIp?.let { "http://" + it + ":" + PORT } ?: ""

            PulseServerStatus.setRunning(displayAddress)
            updateNotification("Работает • порт " + PORT)

            while (startRequested && !socket.isClosed) {
                val client = socket.accept()
                try {
                    pool.execute { handleClient(client) }
                } catch (_: RejectedExecutionException) {
                    runCatching { client.close() }
                }
            }
        } catch (error: Exception) {
            if (startRequested) {
                failureMessage = error.localizedMessage ?: "Не удалось открыть сетевой порт."
                PulseServerStatus.setError(failureMessage!!)
            }
        } finally {
            startRequested = false
            runCatching { openedSocket?.close() }
            if (serverSocket === openedSocket) serverSocket = null
            clientPool?.shutdownNow()
            clientPool = null

            if (failureMessage == null) {
                PulseServerStatus.setStopped()
            }

            if (failureMessage != null) {
                stopSelf()
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            try {
                socket.soTimeout = 4000

                val reader = BufferedReader(
                    InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII)
                )

                val requestLine = reader.readLine() ?: return
                if (requestLine.length > 2048) {
                    sendResponse(socket, 414, "URI Too Long", "text/plain; charset=utf-8")
                    return
                }

                var headerBytes = requestLine.length
                var headerCount = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    headerBytes += line.length
                    headerCount++
                    if (headerBytes > 8192 || headerCount > 32) {
                        sendResponse(socket, 431, "Request Header Fields Too Large", "text/plain; charset=utf-8")
                        return
                    }
                    if (line.isEmpty()) break
                }

                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0)?.uppercase(Locale.US) ?: ""
                val path = parts.getOrNull(1)?.substringBefore("?") ?: "/"
                val remote = socket.inetAddress

                if (!remote.isLoopbackAddress && !remote.isSiteLocalAddress) {
                    sendResponse(socket, 403, "Local network access only", "text/plain; charset=utf-8")
                    return
                }

                when {
                    method == "OPTIONS" -> sendResponse(
                        socket, 204, "", "text/plain; charset=utf-8"
                    )

                    method != "GET" && method != "HEAD" -> sendResponse(
                        socket, 405, "Method Not Allowed", "text/plain; charset=utf-8"
                    )

                    path == "/health" -> sendResponse(
                        socket,
                        200,
                        """{"status":"ok","server":"Pulse","stage":"local-preview","messaging":false}""",
                        "application/json; charset=utf-8",
                        method == "HEAD"
                    )

                    path == "/" -> sendResponse(
                        socket,
                        200,
                        "Pulse Server is running. Health check: /health",
                        "text/plain; charset=utf-8",
                        method == "HEAD"
                    )

                    else -> sendResponse(
                        socket, 404, "Not Found", "text/plain; charset=utf-8"
                    )
                }
            } catch (_: Exception) {
                // A disconnected or malformed client must not stop the server.
            }
        }
    }

    private fun sendResponse(
        socket: Socket,
        statusCode: Int,
        body: String,
        contentType: String,
        headOnly: Boolean = false
    ) {
        val statusText = when (statusCode) {
            200 -> "OK"
            204 -> "No Content"
            403 -> "Forbidden"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            414 -> "URI Too Long"
            431 -> "Request Header Fields Too Large"
            else -> "Error"
        }

        val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 ").append(statusCode).append(" ").append(statusText).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(bodyBytes.size).append("\r\n")
            append("Connection: close\r\n")
            append("Cache-Control: no-store\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Methods: GET, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("\r\n")
        }

        val output = socket.getOutputStream()
        output.write(headers.toByteArray(StandardCharsets.US_ASCII))
        if (!headOnly && statusCode != 204) {
            output.write(bodyBytes)
        }
        output.flush()
    }

    private fun findLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            val candidates = mutableListOf<Pair<Int, String>>()

            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (!networkInterface.isUp || networkInterface.isLoopback) continue

                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address is Inet4Address && address.isSiteLocalAddress && !address.isLoopbackAddress) {
                        val priority = when {
                            networkInterface.name.startsWith("wlan", ignoreCase = true) -> 0
                            networkInterface.name.startsWith("eth", ignoreCase = true) -> 1
                            else -> 2
                        }
                        candidates.add(priority to address.hostAddress.orEmpty())
                    }
                }
            }

            candidates.sortedBy { it.first }.firstOrNull()?.second
        } catch (_: Exception) {
            null
        }
    }

    private fun updateNotification(status: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(status))
    }

    private fun buildNotification(status: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle("Pulse Server")
            .setContentText(status)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    1,
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .addAction(
                android.R.drawable.ic_media_pause,
                "Остановить",
                PendingIntent.getService(
                    this,
                    2,
                    Intent(this, PulseServerService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pulse Server",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Статус фонового сервера Pulse"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun stopPulseServer() {
        cleanup(updateStatus = true)
    }

    private fun cleanup(updateStatus: Boolean) {
        startRequested = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        clientPool?.shutdownNow()
        clientPool = null
        serverThread?.interrupt()
        serverThread = null

        if (updateStatus) {
            PulseServerStatus.setStopped()
        }
    }
}
