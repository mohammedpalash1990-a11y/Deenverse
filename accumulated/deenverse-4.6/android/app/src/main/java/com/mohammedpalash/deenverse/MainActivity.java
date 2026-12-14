package com.mohammedpalash.deenverse;

import android.app.Activity;
import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;

import java.util.Calendar;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#052e26"));
        getWindow().setNavigationBarColor(Color.parseColor("#052e26"));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#052e26"));
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setGeolocationEnabled(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("file:///android_asset/")
                        || url.startsWith("https://api.alquran.cloud")
                        || url.startsWith("https://cdn.jsdelivr.net")
                        || url.startsWith("https://api.aladhan.com")
                        || url.startsWith("https://fonts.g")) {
                    return false;
                }
                if (url.startsWith("http://") || url.startsWith("https://")
                        || url.startsWith("mailto:") || url.startsWith("tel:")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception ignored) {
                    }
                    return true;
                }
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin,
                    GeolocationPermissions.Callback callback) {
                // Coarse location only (prayer times / Qibla); ask the user
                // at runtime instead of auto-granting the WebView prompt.
                if (Build.VERSION.SDK_INT >= 23
                        && checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION")
                                != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(
                            new String[]{"android.permission.ACCESS_COARSE_LOCATION"}, 3005);
                    callback.invoke(origin, false, false);
                } else {
                    callback.invoke(origin, true, false);
                }
            }
        });

        webView.addJavascriptInterface(new NativeBridge(), "DeenverseNative");
        AudioService.listener = new AudioService.Listener() {
            @Override public void onEvent(final String event) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (webView != null) {
                            webView.evaluateJavascript(
                                    "window.__dvAudioEvent && window.__dvAudioEvent('"
                                            + event + "')", null);
                        }
                    }
                });
            }
        };

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl("file:///android_asset/www/index.html");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView == null) {
            super.onBackPressed();
            return;
        }
        // Ask the web app first: it returns true when it went back to the
        // previous in-app screen; only exit when already on the home screen.
        webView.evaluateJavascript(
                "(window.__dvBack && window.__dvBack()) ? '1' : '0'",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (value != null && value.contains("1")) {
                            return; // handled inside the app
                        }
                        if (webView.canGoBack()) {
                            webView.goBack();
                        } else {
                            MainActivity.super.onBackPressed();
                        }
                    }
                });
    }

    public static void scheduleAlarm(Context context, int hour, int minute) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent intent = new Intent(context, DailyHadithReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(context, 2002, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        } catch (Exception e) {
            am.set(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        }
    }

    public class NativeBridge {
        @JavascriptInterface
        public int getVersionCode() { return 37; }

        @JavascriptInterface
        public String getVersionName() { return "4.6"; }

        @JavascriptInterface
        public void scheduleDailyHadith(String textsJson, int hour, int minute) {
            SharedPreferences prefs =
                    getSharedPreferences(DailyHadithReceiver.PREFS, Context.MODE_PRIVATE);
            prefs.edit()
                    .putString(DailyHadithReceiver.KEY_TEXTS, textsJson)
                    .putInt(DailyHadithReceiver.KEY_HOUR, hour)
                    .putInt(DailyHadithReceiver.KEY_MINUTE, minute)
                    .putBoolean(DailyHadithReceiver.KEY_ON, true)
                    .apply();
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                            != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{"android.permission.POST_NOTIFICATIONS"}, 3003);
            }
            scheduleAlarm(MainActivity.this, hour, minute);
        }

        @JavascriptInterface
        public void cancelDailyHadith() {
            SharedPreferences prefs =
                    getSharedPreferences(DailyHadithReceiver.PREFS, Context.MODE_PRIVATE);
            prefs.edit().putBoolean(DailyHadithReceiver.KEY_ON, false).apply();
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                Intent intent = new Intent(MainActivity.this, DailyHadithReceiver.class);
                PendingIntent pi = PendingIntent.getBroadcast(MainActivity.this, 2002, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                am.cancel(pi);
            }
        }
        @JavascriptInterface
        public void audioPlay(String url, String title, String subtitle) {
            Intent i = new Intent(MainActivity.this, AudioService.class)
                    .setAction(AudioService.ACTION_PLAY)
                    .putExtra("url", url).putExtra("title", title)
                    .putExtra("subtitle", subtitle);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        }

        @JavascriptInterface
        public void audioPause() {
            startService(new Intent(MainActivity.this, AudioService.class)
                    .setAction(AudioService.ACTION_PAUSE));
        }

        @JavascriptInterface
        public void audioResume() {
            startService(new Intent(MainActivity.this, AudioService.class)
                    .setAction(AudioService.ACTION_RESUME));
        }

        @JavascriptInterface
        public void audioStop() {
            startService(new Intent(MainActivity.this, AudioService.class)
                    .setAction(AudioService.ACTION_STOP));
        }


        @JavascriptInterface
        public void downloadUpdate(final String url) {
            // Open the counter download link in
            // Chrome/browser; the user downloads and installs manually.
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception ignored) {
                    }
                }
            });
        }

        @JavascriptInterface
        public void schedulePrayerAlerts(String itemsJson) {
            SharedPreferences prefs =
                    getSharedPreferences(DailyHadithReceiver.PREFS, Context.MODE_PRIVATE);
            prefs.edit().putString(PrayerReceiver.KEY_ITEMS, itemsJson).apply();
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                            != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{"android.permission.POST_NOTIFICATIONS"}, 3004);
            }
            PrayerReceiver.cancelAll(MainActivity.this);
            PrayerReceiver.scheduleAll(MainActivity.this);
        }

        @JavascriptInterface
        public void cancelPrayerAlerts() {
            SharedPreferences prefs =
                    getSharedPreferences(DailyHadithReceiver.PREFS, Context.MODE_PRIVATE);
            prefs.edit().remove(PrayerReceiver.KEY_ITEMS).apply();
            PrayerReceiver.cancelAll(MainActivity.this);
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
