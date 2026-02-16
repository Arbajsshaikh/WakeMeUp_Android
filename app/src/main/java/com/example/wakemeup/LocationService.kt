package com.example.wakemeup

import android.app.*
import android.content.Intent
import android.location.*
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

var trackingEnabled = false

var alarmPlayer: android.media.MediaPlayer? = null
var alarmVibrator: android.os.Vibrator? = null
var alarmTriggered = false

var targetLat = 18.5204
var targetLng = 73.8567
var radius = 50.0

fun stopAlarmGlobal() {

    try {
        alarmPlayer?.let {
            if (it.isPlaying) it.stop()
            it.reset()
            it.release()
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }

    alarmPlayer = null

    alarmVibrator?.cancel()
    alarmVibrator = null

    alarmTriggered = false

    android.util.Log.e("WakeMeUp","🛑 Alarm stopped")
    globalWebView?.post {
        globalWebView?.evaluateJavascript(
            "stopWebAlarm();",
            null
        )
    }

}

class LocationService : Service() {

    lateinit var locationManager: LocationManager
    lateinit var locationListener: LocationListener

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        val channelId = "wake_me_up_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "WakeMeUp Tracking",
                NotificationManager.IMPORTANCE_HIGH
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        // STOP BUTTON
        val stopIntent =
            Intent(this, LocationService::class.java).apply {
                action = "STOP_ALARM"
            }

        val stopPendingIntent =
            PendingIntent.getService(
                this,
                0,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )



        val notification: Notification =
            NotificationCompat.Builder(this, channelId)
                .setContentTitle("WakeMeUp Running")
                .setContentText("Tracking location in background")
                .setSmallIcon(android.R.drawable.ic_dialog_map)
                .addAction(
                    android.R.drawable.ic_media_pause,
                    "STOP ALARM",
                    stopPendingIntent
                )
                .setOngoing(true)
                .build()

        startForeground(1, notification)

        // GPS
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
            == android.content.pm.PackageManager.PERMISSION_GRANTED) {

            locationListener = object : LocationListener {

                override fun onLocationChanged(location: Location) {
                    if (!trackingEnabled) return


                    val results = FloatArray(1)

                    Location.distanceBetween(
                        location.latitude,
                        location.longitude,
                        targetLat,
                        targetLng,
                        results
                    )

                    val distance = results[0]

                    android.util.Log.e(
                        "WakeMeUp",
                        "Tracking=$trackingEnabled Distance=$distance"
                    )

                    // ⭐ STRICT RULE
                    if (trackingEnabled &&
                        distance < radius &&
                        !alarmTriggered) {

                        alarmTriggered = true
                        AlarmController.start(this@LocationService)


                    }

                    if (distance > radius + 20) {
                        alarmTriggered = false
                    }
                }
            }

            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                2000,
                2f,
                locationListener
            )
        }
    }



    override fun onDestroy() {
        super.onDestroy()

        locationManager.removeUpdates(locationListener)
        AlarmController.stop()

    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (intent?.action == "STOP_ALARM") {

            android.util.Log.e("WakeMeUp","🔥 STOP PRESSED")

            trackingEnabled = false
            AlarmController.stop()

            // stop web alarm also
            globalWebView?.post {
                globalWebView?.evaluateJavascript(
                    "stopWebAlarm();",
                    null
                )
            }

            stopForeground(true)
            stopSelf()

            return START_NOT_STICKY
        }

        return START_STICKY
    }

}
