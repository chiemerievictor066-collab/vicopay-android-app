package com.vicopay.live;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.*;
import com.google.firebase.messaging.FirebaseMessaging;
import org.json.JSONObject;

public class MainActivity extends Activity {
    static final String SITE = "https://vicopay.live/";
    static boolean visible = false;
    private WebView web;
    private String fcmToken = "";
    private ValueCallback<Uri[]> filePick;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                if ("https".equals(scheme) || "http".equals(scheme)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) { }  // tel:, mailto:, whatsapp:
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) { registerPhone(); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest request) {
                if ("vicopay.live".equals(request.getOrigin().getHost())) request.grant(request.getResources());
                else request.deny();
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (filePick != null) filePick.onReceiveValue(null);
                filePick = cb;
                try { startActivityForResult(p.createIntent(), 1); } catch (Exception e) { filePick = null; return false; }
                return true;
            }
        });
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(t -> { fcmToken = t; registerPhone(); });
        askPermissions();
        open(getIntent());
    }

    private void askPermissions() {
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA}, 2);
        else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA}, 2);
        // Android 14+: without this the call screen cannot open over the lock screen
        if (Build.VERSION.SDK_INT >= 34 && !getSystemService(NotificationManager.class).canUseFullScreenIntent()
                && !getPreferences(MODE_PRIVATE).getBoolean("askedFullScreen", false)) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("askedFullScreen", true).apply();
            startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName())));
        }
    }

    // Tells the server which phone to ring for the person who is signed in.
    private void registerPhone() {
        if (web == null || fcmToken.isEmpty()) return;
        web.evaluateJavascript("(function(){var t=localStorage.getItem('vicoPayToken');if(!t||sessionStorage.getItem('vicoFcm')===t)return;"
                + "fetch('/api/vm/push/fcm',{method:'POST',headers:{'Content-Type':'application/json','Authorization':'Bearer '+t},"
                + "body:JSON.stringify({token:" + JSONObject.quote(fcmToken) + "})}).then(function(r){if(r.ok)sessionStorage.setItem('vicoFcm',t);});})()", null);
    }

    private void open(Intent i) {
        String path = i == null ? null : i.getStringExtra("path");
        web.loadUrl(SITE + (path == null ? "home.html" : path));
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); if (i.getStringExtra("path") != null) open(i); }
    @Override protected void onResume() { super.onResume(); visible = true; }
    @Override protected void onPause() { super.onPause(); visible = false; }
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
    @Override protected void onActivityResult(int req, int result, Intent data) {
        if (req == 1 && filePick != null) { filePick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data)); filePick = null; }
    }
}
