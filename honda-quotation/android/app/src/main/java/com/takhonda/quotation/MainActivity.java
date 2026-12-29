package com.takhonda.quotation;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** แอปห่อหน้าเว็บ "ใบเสนอราคา Honda" (assets/index.html) ด้วย WebView */
public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private static final int REQ_FILE = 1001;
    private static final int REQ_SAVE = 1002;
    private String pendingSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // localStorage: เก็บใบที่บันทึก / ตั้งค่าราคา
        s.setAllowFileAccess(true);
        s.setBuiltInZoomControls(false);
        s.setTextZoom(100);

        web.addJavascriptInterface(new Bridge(), "AndroidApp");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                // ให้ปุ่ม "พิมพ์ / บันทึก PDF" ใช้ระบบพิมพ์ของ Android (เลือก Save as PDF ได้)
                view.evaluateJavascript("window.print=function(){AndroidApp.print();};", null);
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if ("file".equals(u.getScheme())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, u));
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onJsConfirm(WebView v, String url, String msg, final JsResult r) {
                new AlertDialog.Builder(MainActivity.this).setMessage(msg)
                    .setPositiveButton("ตกลง", (d, w) -> r.confirm())
                    .setNegativeButton("ยกเลิก", (d, w) -> r.cancel())
                    .setOnCancelListener(d -> r.cancel()).show();
                return true;
            }
            @Override
            public boolean onJsAlert(WebView v, String url, String msg, final JsResult r) {
                new AlertDialog.Builder(MainActivity.this).setMessage(msg)
                    .setPositiveButton("ตกลง", (d, w) -> r.confirm())
                    .setOnCancelListener(d -> r.confirm()).show();
                return true;
            }
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try { startActivityForResult(p.createIntent(), REQ_FILE); }
                catch (Exception e) { fileCallback = null; return false; }
                return true;
            }
        });

        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_SAVE) {
            String text = pendingSave; pendingSave = null;
            if (res == RESULT_OK && data != null && data.getData() != null && text != null) {
                try (OutputStream os = getContentResolver().openOutputStream(data.getData())) {
                    os.write(text.getBytes(StandardCharsets.UTF_8));
                    Toast.makeText(this, "บันทึกไฟล์สำรองแล้ว", Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(this, "บันทึกไฟล์ไม่สำเร็จ: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        }
        if (req == REQ_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCallback = null;
        }
        super.onActivityResult(req, res, data);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        // เก็บสถานะใบเสนอราคาปัจจุบันก่อนออกจากแอป
        web.evaluateJavascript("try{localStorage.setItem('hq_last',JSON.stringify(state))}catch(e){}", null);
        super.onPause();
    }

    private class Bridge {
        /** บันทึกไฟล์ (เช่นไฟล์สำรอง .json) — ให้ผู้ใช้เลือกตำแหน่งเก็บผ่านหน้าต่าง "บันทึกเป็น" ของ Android */
        @JavascriptInterface
        public void saveFile(String name, String text) {
            runOnUiThread(() -> {
                pendingSave = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, name);
                try { startActivityForResult(i, REQ_SAVE); }
                catch (Exception e) { pendingSave = null; Toast.makeText(MainActivity.this, "เปิดหน้าบันทึกไฟล์ไม่ได้", Toast.LENGTH_LONG).show(); }
            });
        }

        @JavascriptInterface
        public void print() {
            runOnUiThread(() -> {
                web.evaluateJavascript("try{fitPrint()}catch(e){}", null);
                PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                String title = web.getTitle() == null ? "ใบเสนอราคา" : web.getTitle();
                PrintDocumentAdapter adapter = web.createPrintDocumentAdapter(title);
                pm.print(title, adapter, new PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS).build());
                web.postDelayed(() -> web.evaluateJavascript("try{unfit()}catch(e){}", null), 20000);
            });
        }
    }
}
