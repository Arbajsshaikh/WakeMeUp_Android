package com.example.wakemeup
import android.content.Intent

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
var globalWebView: WebView? = null

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        if (ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION),
                1
            )
        }

        webView = findViewById(R.id.webview)
        globalWebView = webView

        webView.settings.javaScriptEnabled = true
        webView.settings.setGeolocationEnabled(true)

        webView.webViewClient = WebViewClient()
        webView.addJavascriptInterface(AndroidBridge(), "Android")

        webView.webChromeClient =
            object : android.webkit.WebChromeClient() {
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: android.webkit.GeolocationPermissions.Callback?
                ) {
                    callback?.invoke(origin, true, false)
                }
            }

        webView.loadUrl("file:///android_asset/index.html")
    }

    inner class AndroidBridge {

        @android.webkit.JavascriptInterface
        fun startTracking(lat: Double, lng: Double, rad: Double) {

            targetLat = lat
            targetLng = lng
            radius = rad

            trackingEnabled = true

            android.util.Log.e(
                "WakeMeUp",
                "📍 Tracking ON"
            )

            val intent =
                Intent(this@MainActivity, LocationService::class.java)

            startForegroundService(intent)
        }

        @android.webkit.JavascriptInterface
        fun stopTracking() {

            trackingEnabled = false
            stopAlarmGlobal()

            android.util.Log.e("WakeMeUp", "🛑 Tracking OFF")
        }
    }
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        if (intent?.action == "STOP_ALARM") {

            trackingEnabled = false
            AlarmController.stop()

        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 1 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            webView.reload()
        }
    }
}
