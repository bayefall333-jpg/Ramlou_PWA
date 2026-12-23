package com.ramlou.geo;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private WebView web;
    private static final int PICK_FILE = 41;
    private ValueCallback<Uri[]> pickCallback;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        // La WebView n'implémente pas navigator.share : on fournit un partage natif.
        web.addJavascriptInterface(new ShareBridge(), "RamlouAndroid");
        // Choix d'un fichier (restauration du Cahier) ; active aussi les messages alert/confirm des pages.
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (pickCallback != null) pickCallback.onReceiveValue(null);
                pickCallback = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                try {
                    startActivityForResult(i, PICK_FILE);
                    return true;
                } catch (ActivityNotFoundException e) {
                    pickCallback = null;
                    return false;
                }
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith("file:///android_asset/")) return false;
                try {
                    Intent i = u.startsWith("intent:") ? Intent.parseUri(u, Intent.URI_INTENT_SCHEME)
                                                       : new Intent(Intent.ACTION_VIEW, Uri.parse(u));
                    startActivity(i);
                } catch (ActivityNotFoundException e) {
                    if (u.startsWith("intent:")) {
                        try {
                            String f = Intent.parseUri(u, Intent.URI_INTENT_SCHEME).getStringExtra("browser_fallback_url");
                            if (f != null) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(f)));
                        } catch (Exception ignored) { }
                    }
                } catch (Exception ignored) { }
                return true;
            }
        });
        if (b == null) web.loadUrl("file:///android_asset/index.html"); else web.restoreState(b);
    }

    /** Pont JS : window.RamlouAndroid.shareImage(base64Png, texte, titre), printPage(titre). */
    private class ShareBridge {
        /** Impression native (la WebView n'implémente pas window.print). */
        @JavascriptInterface
        public void printPage(String title) {
            final String t = (title == null || title.isEmpty()) ? "Ramlou" : title;
            runOnUiThread(() -> {
                try {
                    PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                    PrintDocumentAdapter ad = web.createPrintDocumentAdapter(t);
                    pm.print(t, ad, new PrintAttributes.Builder().build());
                } catch (Exception ignored) { }
            });
        }

        @JavascriptInterface
        public boolean shareFile(String base64, String name, String mime) {
            try {
                byte[] data = Base64.decode(base64, Base64.DEFAULT);
                String safe = (name == null ? "fichier" : name).replaceAll("[^A-Za-z0-9._-]", "_");
                if (safe.isEmpty() || safe.startsWith(".")) safe = "fichier" + safe;
                File dir = ShareProvider.shareDir(MainActivity.this);
                File[] old = dir.listFiles();
                if (old != null) for (File o : old) o.delete();
                File f = new File(dir, safe);
                try (FileOutputStream out = new FileOutputStream(f)) { out.write(data); }
                final Uri uri = ShareProvider.uriFor(MainActivity.this, f);
                final Intent send = new Intent(Intent.ACTION_SEND);
                send.setType(mime == null || mime.isEmpty() ? "application/octet-stream" : mime);
                send.putExtra(Intent.EXTRA_STREAM, uri);
                send.putExtra(Intent.EXTRA_SUBJECT, safe);
                send.setClipData(ClipData.newRawUri(safe, uri));
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                final Intent chooser = Intent.createChooser(send, "Enregistrer ou envoyer");
                runOnUiThread(() -> { try { startActivity(chooser); } catch (Exception ignored) { } });
                return true;
            } catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public boolean shareImage(String base64, String text, String title) {
            try {
                byte[] png = Base64.decode(base64, Base64.DEFAULT);
                File dir = ShareProvider.shareDir(MainActivity.this);
                File[] old = dir.listFiles();
                if (old != null) for (File o : old) o.delete();
                File f = new File(dir, "theme-geomancie.png");
                try (FileOutputStream out = new FileOutputStream(f)) { out.write(png); }
                final Uri uri = ShareProvider.uriFor(MainActivity.this, f);
                final Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("image/png");
                send.putExtra(Intent.EXTRA_STREAM, uri);
                if (text != null && !text.isEmpty()) send.putExtra(Intent.EXTRA_TEXT, text);
                if (title != null && !title.isEmpty()) send.putExtra(Intent.EXTRA_SUBJECT, title);
                send.setClipData(ClipData.newRawUri("theme-geomancie.png", uri));
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                final Intent chooser = Intent.createChooser(send, "Partager le thème");
                // WhatsApp standard uniquement : on retire WhatsApp Business de la liste.
                List<ComponentName> excl = new ArrayList<>();
                for (ResolveInfo ri : getPackageManager().queryIntentActivities(send, 0)) {
                    if ("com.whatsapp.w4b".equals(ri.activityInfo.packageName))
                        excl.add(new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name));
                }
                if (!excl.isEmpty())
                    chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, excl.toArray(new ComponentName[0]));
                runOnUiThread(() -> {
                    try { startActivity(chooser); } catch (Exception ignored) { }
                });
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_FILE || pickCallback == null) return;
        pickCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
        pickCallback = null;
    }

    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }

    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
