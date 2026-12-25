package com.keiranhaas.xboxcloudgaming

import android.os.Build
import android.os.VibrationEffect
import android.view.InputDevice
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

object ControllerRumble {

    private val ORIGINS = setOf("https://xbox.com", "https://*.xbox.com")

    private const val SCRIPT = """
    (function() {
      if (!window.Gamepad || !window.xcgRumble) return;
      var actuator = {
        type: 'dual-rumble',
        effects: ['dual-rumble'],
        playEffect: function(type, p) {
          p = p || {};
          window.xcgRumble.postMessage((p.duration || 0) + ',' +
            Math.max(p.strongMagnitude || 0, p.weakMagnitude || 0));
          return Promise.resolve('complete');
        },
        reset: function() {
          window.xcgRumble.postMessage('0,0');
          return Promise.resolve('complete');
        }
      };
      Object.defineProperty(Gamepad.prototype, 'vibrationActuator', {
        configurable: true,
        get: function() { return actuator; }
      });
    })();
    """

    fun install(webView: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) ||
            !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
        ) return

        WebViewCompat.addWebMessageListener(webView, "xcgRumble", ORIGINS) { _, message, _, _, _ ->
            message.data?.let { rumble(it) }
        }
        WebViewCompat.addDocumentStartJavaScript(webView, SCRIPT, ORIGINS)
    }

    @Suppress("DEPRECATION")
    private fun rumble(data: String) {
        val parts = data.split(",")
        val duration = parts.getOrNull(0)?.toDoubleOrNull()?.toLong() ?: return
        val strength = parts.getOrNull(1)?.toDoubleOrNull() ?: return

        val vibrator = InputDevice.getDeviceIds()
            .asSequence()
            .mapNotNull { InputDevice.getDevice(it) }
            .filter { it.supportsSource(InputDevice.SOURCE_GAMEPAD) }
            .map { it.vibrator }
            .firstOrNull { it.hasVibrator() } ?: return

        val amplitude = (strength * 255).toInt().coerceIn(0, 255)
        if (duration <= 0 || amplitude == 0) {
            vibrator.cancel()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration.coerceAtMost(5000), amplitude))
        } else {
            vibrator.vibrate(duration.coerceAtMost(5000))
        }
    }
}