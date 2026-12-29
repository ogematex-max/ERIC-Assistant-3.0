package com.erumaka.eric;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public class MainActivity extends Activity {

    private WebView webView;
    private TextToSpeech ericTts;
    private boolean ttsReady = false;

    private static final int MIC_PERMISSION = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    if (checkSelfPermission(
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(request.getResources());
                    } else {
                        request.deny();
                    }
                });
            }
        });

        webView.addJavascriptInterface(new EricBridge(), "Native");

        setContentView(webView);

        ericTts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                int languageResult =
                    ericTts.setLanguage(Locale.US);

                ttsReady =
                    languageResult != TextToSpeech.LANG_MISSING_DATA &&
                    languageResult != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");

        if (checkSelfPermission(
            Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.RECORD_AUDIO},
                MIC_PERMISSION
            );
        }
    }

    private class EricBridge {

        @JavascriptInterface
        public void speak(String message) {
            runOnUiThread(() -> {
                if (ttsReady && ericTts != null) {
                    ericTts.speak(
                        message,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "ERIC_SPEECH"
                    );
                }
            });
        }

        @JavascriptInterface
        public void stopSpeaking() {
            runOnUiThread(() -> {
                if (ericTts != null) {
                    ericTts.stop();
                }
            });
        }
    }

    @Override
    protected void onDestroy() {
        if (ericTts != null) {
            ericTts.stop();
            ericTts.shutdown();
        }

        if (webView != null) {
            webView.destroy();
        }

        super.onDestroy();
    }
}
