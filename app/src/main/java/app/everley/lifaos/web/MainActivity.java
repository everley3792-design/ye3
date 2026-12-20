package app.everley.lifaos.web;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;

import android.content.ContentResolver;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.app.NotificationManager;
import android.provider.Settings;
import android.database.Cursor;
import android.provider.DocumentsContract;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lifa OS 網頁版外殼：完全離線載入 assets/index.html，
 * 並補上 WebView 預設沒有的能力：系統返回鍵、匯入檔案、匯出備份、複製、震動。
 */
public class MainActivity extends Activity {
    private static final int REQ_OPEN = 1;
    private static final int REQ_SAVE = 2;
    private static final int REQ_TREE = 3;
    private static final int REQ_NOTIFY = 4;
    /** App 是否正在前景（給 AlarmReceiver 判斷要不要重複跳通知）。 */
    static volatile boolean foreground = false;
    private static final String PREFS = "lifa";
    private static final String KEY_TREE = "backupTree";
    private static final String AUTO_PREFIX = "lifa-os-auto-";

    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private String pendingSaveText;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#FBF6E4"));
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#FBF6E4"));
        root.addView(web, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        setupEdgeToEdge(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);

        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.addJavascriptInterface(new Bridge(), "LifaAndroid");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // 只允許本機頁面；其他網址一律不開（App 完全離線）
                return !"file".equals(request.getUrl().getScheme());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent;
                try {
                    intent = params.createIntent();
                } catch (Exception e) {
                    intent = null;
                }
                if (intent == null) {
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                }
                try {
                    startActivityForResult(intent, REQ_OPEN);
                } catch (ActivityNotFoundException e) {
                    Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                    fallback.addCategory(Intent.CATEGORY_OPENABLE);
                    fallback.setType("*/*");
                    try {
                        startActivityForResult(fallback, REQ_OPEN);
                    } catch (ActivityNotFoundException e2) {
                        fileCallback.onReceiveValue(null);
                        fileCallback = null;
                        return false;
                    }
                }
                return true;
            }
        });

        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl("file:///android_asset/index.html");
        }
    }

    /** 內容畫到狀態列／導覽列底下，再用 padding 讓開，所有 Android 版本表現一致。 */
    @SuppressWarnings("deprecation")
    private void setupEdgeToEdge(View root) {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            }
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
    }

    /** 先讓網頁處理（關閉視窗、回上一頁）；已經在首頁才離開 App。 */
    private void handleBack() {
        web.evaluateJavascript("(window.lifaBack && window.lifaBack()) ? '1' : '0'", value -> {
            if (value == null || !value.contains("1")) finish();
        });
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        handleBack();
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_OPEN) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileCallback = null;
            }
        } else if (requestCode == REQ_SAVE) {
            boolean ok = false;
            if (resultCode == RESULT_OK && data != null && data.getData() != null && pendingSaveText != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
                    if (out != null) {
                        out.write(pendingSaveText.getBytes(StandardCharsets.UTF_8));
                        ok = true;
                    }
                } catch (Exception ignored) {
                    ok = false;
                }
            }
            pendingSaveText = null;
            web.evaluateJavascript("window.lifaSaved && window.lifaSaved(" + ok + ")", null);
        } else if (requestCode == REQ_TREE) {
            boolean ok = false;
            String name = "";
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri tree = data.getData();
                try {
                    getContentResolver().takePersistableUriPermission(tree,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    Uri old = savedTree();
                    if (old != null && !old.equals(tree)) releaseTree(old);
                    prefs().edit().putString(KEY_TREE, tree.toString()).apply();
                    name = treeName(tree);
                    ok = true;
                } catch (Exception ignored) {
                    ok = false;
                }
            }
            web.evaluateJavascript("window.lifaFolderPicked && window.lifaFolderPicked(" + ok + "," + JSONObject.quote(name) + ")", null);
        }
    }

    /* ---------------- 備份資料夾（使用者選的資料夾，解除安裝 App 後仍保留） ---------------- */

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** 回傳仍然有讀寫權限的資料夾；權限被收回就當作沒設定。 */
    private Uri savedTree() {
        String s = prefs().getString(KEY_TREE, null);
        if (s == null) return null;
        Uri tree = Uri.parse(s);
        for (UriPermission p : getContentResolver().getPersistedUriPermissions()) {
            if (p.getUri().equals(tree) && p.isReadPermission() && p.isWritePermission()) return tree;
        }
        return null;
    }

    private void releaseTree(Uri tree) {
        try {
            getContentResolver().releasePersistableUriPermission(tree,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception ignored) {
        }
    }

    private String treeName(Uri tree) {
        Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        try (Cursor c = getContentResolver().query(doc, new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null) return n;
            }
        } catch (Exception ignored) {
        }
        String id = DocumentsContract.getTreeDocumentId(tree);
        int i = id.lastIndexOf(':');
        return i >= 0 && i < id.length() - 1 ? id.substring(i + 1) : id;
    }

    /** 寫入（同名就覆蓋），再把多出來的自動備份刪掉，只留最近 keep 份。 */
    private boolean writeToTree(String name, String text, int keep) {
        Uri tree = savedTree();
        if (tree == null) return false;
        ContentResolver cr = getContentResolver();
        String treeId = DocumentsContract.getTreeDocumentId(tree);
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, treeId);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId);
        List<String[]> autos = new ArrayList<>();
        Uri target = null;
        try (Cursor c = cr.query(children, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            while (c != null && c.moveToNext()) {
                String id = c.getString(0), n = c.getString(1);
                if (id == null || n == null) continue;
                if (n.equals(name)) target = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                else if (n.startsWith(AUTO_PREFIX) && n.endsWith(".json")) autos.add(new String[]{id, n});
            }
        } catch (Exception e) {
            return false;
        }
        try {
            if (target == null) target = DocumentsContract.createDocument(cr, parent, "application/json", name);
            if (target == null) return false;
            OutputStream out;
            try {
                out = cr.openOutputStream(target, "wt");
            } catch (Exception e) {
                out = cr.openOutputStream(target, "w");
            }
            if (out == null) return false;
            try (OutputStream o = out) {
                o.write(text.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            return false;
        }
        if (keep > 0 && name.startsWith(AUTO_PREFIX)) {
            autos.add(new String[]{"", name});
            autos.sort((a, b) -> b[1].compareTo(a[1]));
            for (int i = keep; i < autos.size(); i++) {
                if (autos.get(i)[0].isEmpty()) continue;
                try {
                    DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, autos.get(i)[0]));
                } catch (Exception ignored) {
                }
            }
        }
        return true;
    }

    /* ---------------- App 私有快照（不需權限；解除安裝時會一起清掉） ---------------- */

    private File snapDir() {
        File d = new File(getFilesDir(), "snapshots");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static String cleanId(String id) {
        return id == null ? "" : id.replaceAll("[^A-Za-z0-9_-]", "");
    }

    private static boolean writeFile(File f, String text) {
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (Exception e) {
            tmp.delete();
            return false;
        }
        if (f.exists() && !f.delete()) {
            tmp.delete();
            return false;
        }
        return tmp.renameTo(f);
    }

    private static String readFile(File f) {
        if (!f.exists()) return null;
        try (InputStream in = new FileInputStream(f); ByteArrayOutputStream buf = new ByteArrayOutputStream()) {
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) > 0) buf.write(b, 0, n);
            return new String(buf.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onPause() {
        super.onPause();
        foreground = false;
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        foreground = true;
        web.onResume();
        web.evaluateJavascript("window.lifaResumed && window.lifaResumed()", null);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFY && web != null) web.evaluateJavascript("window.lifaResumed && window.lifaResumed()", null);
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    /** 給網頁呼叫的原生能力。 */
    private final class Bridge {
        @JavascriptInterface
        public void saveFile(String name, String text) {
            runOnUiThread(() -> {
                pendingSaveText = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, name);
                try {
                    startActivityForResult(i, REQ_SAVE);
                } catch (ActivityNotFoundException e) {
                    pendingSaveText = null;
                    web.evaluateJavascript("window.lifaSaved && window.lifaSaved(false)", null);
                }
            });
        }

        @JavascriptInterface
        public void copyText(String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Lifa OS", text));
            });
        }

        @SuppressWarnings("deprecation")
        @JavascriptInterface
        public void vibrate(int ms) {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            long d = Math.max(1, Math.min(ms, 400));
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(d, VibrationEffect.DEFAULT_AMPLITUDE));
            else v.vibrate(d);
        }

        @JavascriptInterface
        public boolean snapPut(String id, String meta, String data) {
            String k = cleanId(id);
            if (k.isEmpty() || data == null) return false;
            File dir = snapDir();
            return writeFile(new File(dir, k + ".json"), data) && writeFile(new File(dir, k + ".meta"), meta == null ? "{}" : meta);
        }

        @JavascriptInterface
        public String snapGet(String id) {
            String k = cleanId(id);
            return k.isEmpty() ? null : readFile(new File(snapDir(), k + ".json"));
        }

        @JavascriptInterface
        public boolean snapDel(String id) {
            String k = cleanId(id);
            if (k.isEmpty()) return false;
            File dir = snapDir();
            new File(dir, k + ".json").delete();
            return new File(dir, k + ".meta").delete();
        }

        @JavascriptInterface
        public String snapList() {
            JSONArray arr = new JSONArray();
            File[] files = snapDir().listFiles();
            if (files != null) {
                for (File f : files) {
                    if (!f.getName().endsWith(".meta")) continue;
                    String t = readFile(f);
                    if (t == null) continue;
                    try {
                        arr.put(new JSONObject(t));
                    } catch (Exception ignored) {
                    }
                }
            }
            return arr.toString();
        }

        @JavascriptInterface
        public void pickFolder() {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
                try {
                    startActivityForResult(i, REQ_TREE);
                } catch (ActivityNotFoundException e) {
                    web.evaluateJavascript("window.lifaFolderPicked && window.lifaFolderPicked(false,'')", null);
                }
            });
        }

        @JavascriptInterface
        public String folderInfo() {
            JSONObject o = new JSONObject();
            try {
                Uri tree = savedTree();
                o.put("set", tree != null);
                o.put("name", tree != null ? treeName(tree) : "");
            } catch (Exception ignored) {
            }
            return o.toString();
        }

        @JavascriptInterface
        public boolean folderWrite(String name, String text, int keep) {
            if (name == null || text == null || name.contains("/")) return false;
            return writeToTree(name, text, keep);
        }

        @JavascriptInterface
        public void alarmSync(String json) {
            Alarms.sync(MainActivity.this, json == null ? "[]" : json);
        }

        @JavascriptInterface
        public String notifyStatus() {
            JSONObject o = new JSONObject();
            try {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                o.put("granted", nm != null && nm.areNotificationsEnabled());
                o.put("exact", Alarms.canExact(MainActivity.this));
                o.put("sdk", Build.VERSION.SDK_INT);
            } catch (Exception ignored) {
            }
            return o.toString();
        }

        @JavascriptInterface
        public void requestNotify() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIFY);
                } else {
                    Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    try {
                        startActivity(i);
                    } catch (ActivityNotFoundException ignored) {
                    }
                }
            });
        }

        @JavascriptInterface
        public void openExactSettings() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT < 31) return;
                Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()));
                try {
                    startActivity(i);
                } catch (ActivityNotFoundException ignored) {
                }
            });
        }

        @JavascriptInterface
        public void folderClear() {
            Uri tree = savedTree();
            if (tree != null) releaseTree(tree);
            prefs().edit().remove(KEY_TREE).apply();
        }
    }
}
