package com.example.wakemeup

object AlarmController {

    fun start(service: android.app.Service) {

        // always stop previous first
        stop()

        val audioManager =
            service.getSystemService(
                android.content.Context.AUDIO_SERVICE
            ) as android.media.AudioManager

        audioManager.setStreamVolume(
            android.media.AudioManager.STREAM_ALARM,
            audioManager.getStreamMaxVolume(
                android.media.AudioManager.STREAM_ALARM
            ),
            0
        )

        alarmPlayer = android.media.MediaPlayer().apply {
            setDataSource(
                service,
                android.net.Uri.parse(
                    "android.resource://${service.packageName}/${R.raw.alarm}"
                )
            )

            setAudioStreamType(
                android.media.AudioManager.STREAM_ALARM
            )
            isLooping = true
            prepare()
            start()
        }

        alarmVibrator =
            service.getSystemService(
                android.content.Context.VIBRATOR_SERVICE
            ) as android.os.Vibrator

        if (android.os.Build.VERSION.SDK_INT >=
            android.os.Build.VERSION_CODES.O) {

            alarmVibrator?.vibrate(
                android.os.VibrationEffect.createWaveform(
                    longArrayOf(0,500,500),
                    -1
                )
            )
        }

        alarmTriggered = true
    }

    fun stop() {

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
    }
}
