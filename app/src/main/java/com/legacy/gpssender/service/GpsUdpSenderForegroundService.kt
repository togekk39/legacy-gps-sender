package com.legacy.gpssender.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.legacy.gpssender.nmea.NmeaBuilder
import com.legacy.gpssender.util.TAG
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GpsUdpSenderForegroundService : Service() {
    private var locationManager: LocationManager? = null
    private var locationListener: LocationListener? = null
    private var socket: DatagramSocket? = null
    private var lastSendTimeMs: Long = 0L

    private var currentIp: String = ""
    private var currentPort: Int = DEFAULT_PORT
    private var currentRateHz: Int = DEFAULT_RATE

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        currentIp = intent?.getStringExtra(EXTRA_IP) ?: currentIp
        currentPort = intent?.getIntExtra(EXTRA_PORT, DEFAULT_PORT) ?: DEFAULT_PORT
        currentRateHz = intent?.getIntExtra(EXTRA_RATE_HZ, DEFAULT_RATE) ?: DEFAULT_RATE

        when (action) {
            ACTION_START -> {
                startForegroundService()
                startLocationUpdates()
            }
            ACTION_STOP -> {
                stopServiceWork()
            }
            ACTION_SEND_TEST -> {
                startForegroundService()
                sendTestPacket()
            }
            else -> {
                startForegroundService()
                startLocationUpdates()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopServiceWork()
        super.onDestroy()
    }

    private fun startForegroundService() {
        val channelId = NOTIFICATION_CHANNEL_ID
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "GPS UDP Sender",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("LegacyGpsSender")
            .setContentText("送往 $currentIp:$currentPort @ ${currentRateHz}Hz")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceCompat.FOREGROUND_SERVICE_TYPE_LOCATION
        )
    }

    private fun startLocationUpdates() {
        if (locationManager == null) {
            locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        }
        if (socket == null) {
            socket = DatagramSocket()
        }
        val manager = locationManager ?: return
        val minTimeMs = (1000L / currentRateHz.coerceAtLeast(1))
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> {
                sendStatus(providerStatus = "GPS on")
                LocationManager.GPS_PROVIDER
            }
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> {
                sendStatus(providerStatus = "GPS off → NETWORK")
                LocationManager.NETWORK_PROVIDER
            }
            else -> {
                sendStatus(lastError = "GPS/Network provider 都關閉")
                return
            }
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                sendStatus(lastFix = formatLocation(location))
                val now = System.currentTimeMillis()
                if (now - lastSendTimeMs < minTimeMs) return
                lastSendTimeMs = now
                sendLocationPacket(location)
            }
        }
        locationListener = listener
        try {
            manager.requestLocationUpdates(
                provider,
                minTimeMs,
                0f,
                listener,
                Looper.getMainLooper()
            )
        } catch (exception: SecurityException) {
            sendStatus(lastError = "定位權限不足")
            Log.e(TAG, "Location permission missing", exception)
        } catch (exception: Exception) {
            sendStatus(lastError = "啟動定位失敗: ${exception.message}")
            Log.e(TAG, "Failed to request updates", exception)
        }
    }

    private fun sendLocationPacket(location: Location) {
        val payload = NmeaBuilder.buildRmc(location)
        sendUdp(payload)
    }

    private fun sendTestPacket() {
        val payload = NmeaBuilder.buildTestRmc()
        sendUdp(payload)
    }

    private fun sendUdp(payload: String) {
        try {
            val address = InetAddress.getByName(currentIp)
            val bytes = payload.toByteArray(Charsets.UTF_8)
            val packet = DatagramPacket(bytes, bytes.size, address, currentPort)
            socket?.send(packet)
            val preview = if (payload.length > 80) payload.substring(0, 80) + "…" else payload
            val timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            sendStatus(lastSend = "$timestamp → $currentIp:$currentPort | $preview")
            Log.i(TAG, "Sent UDP packet: $preview")
        } catch (exception: Exception) {
            sendStatus(lastError = "UDP 發送失敗: ${exception.message}")
            Log.e(TAG, "UDP send failed", exception)
        }
    }

    private fun stopServiceWork() {
        locationListener?.let { listener ->
            locationManager?.removeUpdates(listener)
        }
        locationListener = null
        socket?.close()
        socket = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun formatLocation(location: Location): String {
        val speed = if (location.hasSpeed()) String.format(Locale.US, "%.2f", location.speed) else "-"
        val bearing = if (location.hasBearing()) String.format(Locale.US, "%.1f", location.bearing) else "-"
        val accuracy = if (location.hasAccuracy()) String.format(Locale.US, "%.1f", location.accuracy) else "-"
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(location.time))
        return "lat=${location.latitude}, lon=${location.longitude}, speed=${speed}m/s, " +
            "bearing=${bearing}, acc=${accuracy}m, time=$time"
    }

    private fun sendStatus(
        providerStatus: String? = null,
        lastFix: String? = null,
        lastSend: String? = null,
        lastError: String? = null
    ) {
        val intent = Intent(ACTION_STATUS).apply {
            if (providerStatus != null) putExtra(EXTRA_PROVIDER_STATUS, providerStatus)
            if (lastFix != null) putExtra(EXTRA_LAST_FIX, lastFix)
            if (lastSend != null) putExtra(EXTRA_LAST_SEND, lastSend)
            if (lastError != null) putExtra(EXTRA_LAST_ERROR, lastError)
        }
        sendBroadcast(intent)
    }

    companion object {
        const val ACTION_STATUS = "com.legacy.gpssender.ACTION_STATUS"
        const val ACTION_START = "com.legacy.gpssender.ACTION_START"
        const val ACTION_STOP = "com.legacy.gpssender.ACTION_STOP"
        const val ACTION_SEND_TEST = "com.legacy.gpssender.ACTION_SEND_TEST"

        const val EXTRA_IP = "extra_ip"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_RATE_HZ = "extra_rate_hz"
        const val EXTRA_MODE = "extra_mode"

        const val EXTRA_PROVIDER_STATUS = "extra_provider_status"
        const val EXTRA_LAST_FIX = "extra_last_fix"
        const val EXTRA_LAST_SEND = "extra_last_send"
        const val EXTRA_LAST_ERROR = "extra_last_error"

        private const val DEFAULT_PORT = 2947
        private const val DEFAULT_RATE = 1

        private const val NOTIFICATION_CHANNEL_ID = "gps_udp_sender"
        private const val NOTIFICATION_ID = 1001
    }
}
