package com.erumaka.eric;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.content.pm.PackageManager;
import android.Manifest;
import android.speech.tts.TextToSpeech;
import android.webkit.WebSettings;

import org.json.JSONObject;

import java.io.File;
import java.io.InputStream;
import java.io.FileOutputStream;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private WebView webView;
    private TextToSpeech tts;
    private EricAI ericAI;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private boolean ttsReady = false;

    private static final int MODEL_REQUEST = 1001;
    private static final int AUDIO_PERMISSION = 1002;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ericAI = new EricAI();

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        webView.setWebViewClient(new WebViewClient());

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

        webView.addJavascriptInterface(
                new EricBridge(), "Native"
        );

        webView.loadUrl(
                "file:///android_asset/index.html"
        );

        tts = new TextToSpeech(
                this,
                status -> {
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true;
                        tts.setLanguage(Locale.US);
                    }
                }
        );

        if (checkSelfPermission(
                Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.RECORD_AUDIO
                    },
                    AUDIO_PERMISSION
            );
        }
    }

    private void sendToPage(String function, String message) {
        String safeMessage = JSONObject.quote(message);

        runOnUiThread(() -> {
            webView.evaluateJavascript(
                    "window." + function + "(" + safeMessage + ")",
                    null
            );
        });
    }

    private void selectModel() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        startActivityForResult(intent, MODEL_REQUEST);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == MODEL_REQUEST
                && resultCode == RESULT_OK
                && data != null) {

            Uri uri = data.getData();

            if (uri != null) {
                executor.execute(() -> copyAndLoadModel(uri));
            }
        }
    }

    private void copyAndLoadModel(Uri uri) {
        File modelFile = new File(
                getFilesDir(),
                "gemma_model.litertlm"
        );

        try (
                InputStream input =
                        getContentResolver().openInputStream(uri);

                FileOutputStream output =
                        new FileOutputStream(modelFile)
        ) {
            if (input == null) {
                throw new Exception("Cannot open selected file.");
            }

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            output.flush();

            String result = ericAI.initialize(
                    modelFile.getAbsolutePath()
            );

            sendToPage("ericModelStatus", result);

        } catch (Exception error) {
            sendToPage(
                    "ericModelStatus",
                    "Model loading error: " + error.getMessage()
            );
        }
    }

    public class EricBridge {

        @JavascriptInterface
        public void speak(String message) {
            runOnUiThread(() -> {
                if (ttsReady) {
                    tts.speak(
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
                if (tts != null) {
                    tts.stop();
                }
            });
        }

        @JavascriptInterface
        public void chooseModel() {
            runOnUiThread(() -> selectModel());
        }

        @JavascriptInterface
        public void ask(String question) {
            executor.execute(() -> {
                String answer = ericAI.ask(question);
                sendToPage("ericAIResponse", answer);
            });
        }

        @JavascriptInterface
        public void stopAI() {
            executor.execute(() -> ericAI.close());
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();

        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }

        if (ericAI != null) {
            ericAI.close();
        }

        if (webView != null) {
            webView.destroy();
        }

        super.onDestroy();
    }
}
