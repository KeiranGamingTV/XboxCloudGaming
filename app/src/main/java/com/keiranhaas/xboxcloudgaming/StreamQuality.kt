package com.keiranhaas.xboxcloudgaming

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

object StreamQuality {

    private val ORIGINS = setOf("https://xbox.com", "https://*.xbox.com")

    private const val SCRIPT = """
    (function() {
      var nativeFetch = window.fetch;
      window.fetch = async function(input, init) {
        var url = typeof input === 'string' ? input : (input.url || String(input));
        if (!url.split('?')[0].endsWith('/sessions/cloud/play')) {
          return nativeFetch.call(window, input, init);
        }
        var request = new Request(input, init);
        try {
          var body = await request.clone().json();
          body.settings.osName = 'tizen';
          var headers = new Headers(request.headers);
          var info = JSON.parse(headers.get('x-ms-device-info'));
          info.dev.os.name = 'tizen';
          info.dev.displayInfo.dimensions = { widthInPixels: 4096, heightInPixels: 2160 };
          headers.set('x-ms-device-info', JSON.stringify(info));
          request = new Request(request, { headers: headers, body: JSON.stringify(body) });
          console.log('XCG_HQ request changed');
        } catch (e) {
          console.log('XCG_HQ failed: ' + e.message);
        }
        return nativeFetch.call(window, request);
      };
      document.addEventListener('resize', function(e) {
        var v = e.target;
        if (v && v.videoWidth) console.log('XCG_HQ ' + (v.srcObject ? 'stream ' : 'other ') + v.videoWidth + 'x' + v.videoHeight);
      }, true);
    })();
    """

    fun install(webView: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        WebViewCompat.addDocumentStartJavaScript(webView, SCRIPT, ORIGINS)
    }
}