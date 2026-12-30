package com.westvill.diarybot;

import android.app.Activity;
import android.app.DownloadManager;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.graphics.Color;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.DownloadListener;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.view.Window;
import android.view.WindowManager;
import android.net.Uri;
import org.json.JSONObject;
import com.google.firebase.messaging.FirebaseMessaging;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private static final String PREFS = "diary_reminder";
    private static final String CHANNEL = "diary_daily_reminder_v2";
    private static final int REMINDER_ID = 7101;
    private static final long ONE_HOUR = 60L * 60L * 1000L;
    private WebView webView;
    private MediaPlayer incomingMessagePlayer;
    private String pendingAuthUrl;
    private boolean pendingPrompt = false;
    private boolean pageReady = false;
    private ValueCallback<Uri[]> pendingFileCallback;
    private static final int IMAGE_PICKER_REQUEST = 7401;

    private SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pendingAuthUrl = getIntent() != null && getIntent().getData() != null
                ? getIntent().getData().toString() : null;
        if (getIntent() != null && getIntent().getBooleanExtra("diary_reminder", false)) pendingPrompt = true;
        createNotificationChannel();
        Window w = getWindow();
        w.setStatusBarColor(Color.rgb(83,107,130));
        w.setNavigationBarColor(Color.rgb(248,250,251));
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(233,237,241));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        webView.addJavascriptInterface(new ReminderBridge(), "DiaryNative");
        webView.addJavascriptInterface(new PushBridge(), "DiaryBotPush");
        webView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pageReady = true;
                deliverPendingAuthUrl();
                deliverPendingPrompt();
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("diarybot".equals(uri.getScheme())) {
                    pendingAuthUrl = uri.toString(); deliverPendingAuthUrl(); return true;
                }
                return false;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                Uri uri = Uri.parse(url);
                if ("diarybot".equals(uri.getScheme())) {
                    pendingAuthUrl = url; deliverPendingAuthUrl(); return true;
                }
                return false;
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> filePathCallback, FileChooserParams params) {
                if (pendingFileCallback != null) pendingFileCallback.onReceiveValue(null);
                pendingFileCallback = filePathCallback;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("image/*");
                try { startActivityForResult(Intent.createChooser(pick, "Elegir fotografía"), IMAGE_PICKER_REQUEST); }
                catch (Exception ex) { pendingFileCallback.onReceiveValue(null); pendingFileCallback = null; return false; }
                return true;
            }
        });
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            try {
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.setTitle("DIARY BOT · Actualización");
                request.setDescription("Descargando el instalador de DIARY BOT");
                request.setMimeType("application/vnd.android.package-archive");
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "DIARY-BOT-update.apk");
                request.setAllowedOverMetered(true);
                request.setAllowedOverRoaming(true);
                DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                if (manager != null) manager.enqueue(request);
            } catch (Exception ex) {
                android.widget.Toast.makeText(MainActivity.this, "No se pudo iniciar la descarga.", android.widget.Toast.LENGTH_LONG).show();
            }
        });
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_PICKER_REQUEST && pendingFileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) result = new Uri[]{data.getData()};
            pendingFileCallback.onReceiveValue(result);
            pendingFileCallback = null;
        }
    }

    private class ReminderBridge {
        @JavascriptInterface public void playIncomingMessageSound() {
            runOnUiThread(() -> {
                try {
                    if (incomingMessagePlayer != null) {
                        incomingMessagePlayer.stop();
                        incomingMessagePlayer.release();
                        incomingMessagePlayer = null;
                    }
                    incomingMessagePlayer = MediaPlayer.create(MainActivity.this, R.raw.diary_reminder);
                    if (incomingMessagePlayer != null) {
                        incomingMessagePlayer.setOnCompletionListener(player -> {
                            player.release();
                            if (incomingMessagePlayer == player) incomingMessagePlayer = null;
                        });
                        incomingMessagePlayer.start();
                    }
                } catch (Exception ignored) {
                    if (incomingMessagePlayer != null) {
                        try { incomingMessagePlayer.release(); } catch (Exception ignoredAgain) { }
                        incomingMessagePlayer = null;
                    }
                }
            });
        }

        @JavascriptInterface public void setReminderEnabled(boolean enabled) {
            prefs().edit().putBoolean("enabled", enabled).apply();
            if (!enabled) cancelReminder();
            else if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                runOnUiThread(() -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7102));
            }
        }
    }


    private class PushBridge {
        @JavascriptInterface public void registerSessionToken(String accessToken, String supabaseUrl, String apiKey) {
            requestNotificationPermissionIfNeeded();
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    postFcmToken(supabaseUrl, apiKey, accessToken, task.getResult(), "register");
                }
            });
        }

        @JavascriptInterface public void unregisterSessionToken(String accessToken, String supabaseUrl, String apiKey) {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    postFcmToken(supabaseUrl, apiKey, accessToken, task.getResult(), "unregister");
                }
            });
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            runOnUiThread(() -> requestPermissions(
                    new String[]{"android.permission.POST_NOTIFICATIONS"}, 7103));
        }
    }

    private void postFcmToken(String supabaseUrl, String apiKey, String accessToken, String fcmToken, String action) {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL endpoint = new URL(supabaseUrl.replaceAll("/+$", "") + "/functions/v1/diary-bot-fcm-register");
                connection = (HttpURLConnection) endpoint.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("apikey", apiKey);
                connection.setRequestProperty("Authorization", "Bearer " + accessToken);
                JSONObject body = new JSONObject();
                body.put("token", fcmToken);
                body.put("action", action);
                byte[] bytes = body.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(bytes);
                }
                connection.getResponseCode();
            } catch (Exception ignored) {
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private void scheduleReminder() {
        if (!prefs().getBoolean("enabled", false)) return;
        prefs().edit().putLong("paused_at", System.currentTimeMillis()).apply();
        Intent intent = new Intent(this, DiaryReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, REMINDER_ID, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarm != null) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + ONE_HOUR, pi);
    }

    private void cancelReminder() {
        Intent intent = new Intent(this, DiaryReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, REMINDER_ID, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarm != null) alarm.cancel(pi);
    }

    private void deliverPendingPrompt() {
        if (!pendingPrompt || webView == null || !pageReady) return;
        pendingPrompt = false;
        webView.post(() -> webView.evaluateJavascript(
                "if(window.showDailyQuestionFromNative){window.showDailyQuestionFromNative();}else{window.__diaryReminderPending=true;}", null));
    }

    private void deliverPendingAuthUrl() {
        if (webView == null || pendingAuthUrl == null) return;
        final String callback = pendingAuthUrl; pendingAuthUrl = null;
        webView.post(() -> webView.evaluateJavascript(
                "if(window.handleAuthCallback){window.handleAuthCallback(" + JSONObject.quote(callback) + ");}", null));
    }

    @Override protected void onPause() {
        scheduleReminder();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        long pausedAt = prefs().getLong("paused_at", 0L);
        if (pausedAt > 0L && System.currentTimeMillis() - pausedAt >= ONE_HOUR &&
                prefs().getBoolean("enabled", false)) pendingPrompt = true;
        prefs().edit().remove("paused_at").apply();
        cancelReminder();
        deliverPendingPrompt();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getData() != null) pendingAuthUrl = intent.getData().toString();
        if (intent != null && intent.getBooleanExtra("diary_reminder", false)) pendingPrompt = true;
        deliverPendingAuthUrl(); deliverPendingPrompt();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Recordatorio de DIARY BOT", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Te recuerda escribir en tu diario después de una hora sin entrar.");
            channel.enableVibration(true);
            Uri soundUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.diary_reminder);
            AudioAttributes audio = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(soundUri, audio);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (incomingMessagePlayer != null) {
            try { incomingMessagePlayer.release(); } catch (Exception ignored) { }
            incomingMessagePlayer = null;
        }
        if (webView != null) { webView.loadUrl("about:blank"); webView.destroy(); webView = null; }
        super.onDestroy();
    }
}