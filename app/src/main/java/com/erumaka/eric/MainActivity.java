package com.erumaka.eric;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;

public class MainActivity extends Activity {

private WebView webView;
private TextToSpeech ericTts;
private boolean ttsReady = false;

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    webView = new WebView(this);

    WebSettings settings = webView.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    settings.setMediaPlaybackRequiresUserGesture(false);

    webView.setWebChromeClient(new WebChromeClient() {
        @Override
        public void onPermissionRequest(PermissionRequest request) {
            runOnUiThread(() -> request.grant(
                request.getResources()
            ));
        }
    });

    webView.addJavascriptInterface(new EricBridge(), "Native");

    setContentView(webView);

    ericTts = new TextToSpeech(this, result -> {
        if (result == TextToSpeech.SUCCESS) {
            int languageResult = ericTts.setLanguage(Locale.US);

            ttsReady =
                languageResult != TextToSpeech.LANG_MISSING_DATA &&
                languageResult != TextToSpeech.LANG_NOT_SUPPORTED;

            ericTts.setOnUtteranceProgressListener(
                new UtteranceProgressListener() {
                    @Override
                    public void onStart(String id) {
                    }

                    @Override
                    public void onDone(String id) {
                        runOnUiThread(() ->
                            webView.evaluateJavascript(
                                "window.ericSpeechFinished && window.ericSpeechFinished();",
                                null
                            )
                        );
                    }

                    @Override
                    public void onError(String id) {
                    }
                }
            );
        }
    });

    webView.loadUrl(
        "file:///android_asset/index.html"
    );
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
