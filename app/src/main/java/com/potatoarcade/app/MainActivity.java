package com.potatoarcade.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

public class MainActivity extends Activity {
    private WebView web;

    public class ArcadeBridge {
        @JavascriptInterface
        public boolean isAutomotive() {
            return getPackageManager().hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE);
        }

        @JavascriptInterface
        public void openExternal(String rawUrl) {
            try {
                Uri uri = Uri.parse(rawUrl);
                String host = uri.getHost();
                if (host == null || !(host.equals("doge-ai.2122pspblore.workers.dev") || host.equals("dog1e.vercel.app"))) return;
                Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                intent.addCategory(Intent.CATEGORY_BROWSABLE);
                startActivity(intent);
            } catch (Exception ignored) { }
        }

        @JavascriptInterface
        public void vibrate(String kind) {
            runOnUiThread(() -> {
                long[] pattern = "win".equals(kind)
                    ? new long[]{0, 70, 55, 130}
                    : "lose".equals(kind) ? new long[]{0, 180} : new long[]{0, 18};
                try {
                    Vibrator vibrator;
                    if (Build.VERSION.SDK_INT >= 31) {
                        VibratorManager manager = (VibratorManager) getSystemService(VIBRATOR_MANAGER_SERVICE);
                        vibrator = manager.getDefaultVibrator();
                    } else {
                        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                    }
                    if (vibrator != null && vibrator.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= 26) {
                            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
                        } else {
                            vibrator.vibrate(pattern, -1);
                        }
                    }
                } catch (Exception ignored) { }
            });
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        boolean automotive = getPackageManager().hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (!automotive) {
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        web = new WebView(this);
        web.setBackgroundColor(0xFF11111B);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        web.addJavascriptInterface(new ArcadeBridge(), "PotatoArcade");
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setPositiveButton("Leave game", (dialog, which) -> result.confirm())
                    .setNegativeButton("Stay here", (dialog, which) -> result.cancel())
                    .setOnCancelListener(dialog -> result.cancel())
                    .show();
                return true;
            }
        });
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override protected void onPause() {
        if (web != null) {
            web.evaluateJavascript("if(window.pauseForCar){window.pauseForCar();}", null);
            web.onPause();
            web.pauseTimers();
        }
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) {
            web.resumeTimers();
            web.onResume();
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
