package com.js.docscan;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.UriPermission;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.SurfaceTexture;
import android.graphics.pdf.PdfDocument;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.database.Cursor;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int REQ_CAMERA = 1;
    private static final int REQ_PICK = 2;
    private static final int REQ_TREE_IMG = 3;
    private static final int REQ_TREE_PDF = 4;

    // Pages kept as JPEG bytes to bound memory.
    private static class Page { byte[] jpeg; int w, h; }
    private final List<Page> pages = new ArrayList<Page>();

    private Bitmap sourceBmp;      // captured / picked photo
    private float[] detectedQuad;  // in sourceBmp coords
    private Bitmap correctedBmp;   // warped, un-enhanced base
    private Bitmap enhancedBmp;    // current mode result
    private int enhanceMode = Enhance.MODE_COLOR;
    // v1.5: sharpening level 0..3 (remembered), perspective-aspect
    // toggle (remembered, default on), focal length in sourceBmp
    // pixels (0 = unknown), last warp quad + rotation steps so the
    // aspect toggle can re-warp without losing rotation.
    private int sharpenLevel = 0;
    private boolean aspectPersp = true;
    private boolean perspApplied = false;
    private double sourceFocalPx = 0;
    private double decodedFocalPx = 0;
    private float[] lastQuad;
    private int rotateSteps = 0;
    private float cameraFocalMm = 0;
    private float sensorWmm = 0;
    private int captureJpegW = 0, captureJpegH = 0;

    private FrameLayout root;
    private FrameLayout previewHolder;
    private TextureView textureView;
    private OverlayView overlayView;
    private TextView statusText;
    private Button flashBtn, pagesBtn;
    private int langPref = Str.PREF_AUTO;  // -1 auto, else Str language index
    private int lang = Str.EN;             // resolved UI language
    private String imgTreeUri;             // remembered image folder (SAF), or null
    private String pdfTreeUri;             // remembered PDF folder (SAF), or null
    private int imgLoc = Core.LOC_DEFAULT; // remembered image location (Core.LOC_*)
    private int pdfLoc = Core.LOC_DEFAULT; // remembered PDF location (Core.LOC_*)
    // Current screen, for system-back routing (v1.3).
    private static final int SCREEN_CAMERA = 0, SCREEN_CROP = 1,
            SCREEN_ENHANCE = 2, SCREEN_PAGES = 3, SCREEN_SETTINGS = 4,
            SCREEN_HELP = 5, SCREEN_UPDATE = 6;
    private int currentScreen = SCREEN_CAMERA;
    private boolean liveFoundShown = false;
    // Continuous (連拍) mode (v1.4): after adding a page, return to the
    // camera to shoot the next page instead of going to the pages list.
    // Remembered across restarts.
    private boolean burstMode = false;
    // Online update (v1.8): manual by default, opt-in auto-check
    // on launch. updateStatusView is the update screen's status
    // line (null off that screen); pendingInstallApk waits for the
    // unknown-sources permission round-trip.
    private volatile boolean updateBusy = false;
    private volatile boolean updateDownloadCancelled = false;
    private File pendingInstallApk = null;
    private TextView updateStatusView = null;
    private Button updateManualBtn = null, updateAutoBtn = null;
    private TextView updateHintView = null;

    // Camera2
    private CameraDevice camera;
    private CameraCaptureSession session;
    private ImageReader imageReader;
    private HandlerThread camThread;
    private Handler camHandler;
    private String cameraId;
    private int sensorOrientation = 90;
    private boolean hasFlash = false;
    private boolean torchOn = false;
    private Size previewSize = new Size(1280, 720);
    private boolean capturing = false;

    // Live edge preview (v1.1): YUV analysis stream, throttled, background.
    private ImageReader analysisReader;
    private HandlerThread analysisThread;
    private Handler analysisHandler;
    private Surface previewSurface;
    private final AtomicBoolean analysisBusy = new AtomicBoolean(false);
    private volatile long lastAnalysisMs = 0;
    private final Object liveLock = new Object();
    private float[] smoothedQuadNorm;  // EMA-smoothed live quad, normalized
    private int liveMissCount = 0;
    private long lastLiveMs = 0;
    private float[] pendingSeedNorm;   // live quad snapshot at shutter press

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        android.content.SharedPreferences prefs =
                getSharedPreferences("docscan", MODE_PRIVATE);
        langPref = prefs.getInt("lang", Str.PREF_AUTO);
        lang = Str.resolve(Locale.getDefault(), langPref);
        imgTreeUri = prefs.getString("imgTreeUri", null);
        pdfTreeUri = prefs.getString("pdfTreeUri", null);
        // v1.3 preset locations; migrate v1.2 state (a remembered SAF
        // folder with no preset record means CUSTOM).
        imgLoc = prefs.getInt("imgLoc",
                imgTreeUri != null ? Core.LOC_CUSTOM : Core.LOC_DEFAULT);
        pdfLoc = prefs.getInt("pdfLoc",
                pdfTreeUri != null ? Core.LOC_CUSTOM : Core.LOC_DEFAULT);
        if (!Core.validLoc(imgLoc)) imgLoc = Core.LOC_DEFAULT;
        if (!Core.validLoc(pdfLoc)) pdfLoc = Core.LOC_DEFAULT;
        burstMode = prefs.getBoolean("burstMode", false);
        sharpenLevel = prefs.getInt("sharpen", 0);
        if (sharpenLevel < 0 || sharpenLevel > 3) sharpenLevel = 0;
        aspectPersp = prefs.getBoolean("aspectPersp", true);
        root = new FrameLayout(this);
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new OnBackInvokedCallback() {
                public void onBackInvoked() {
                    if (!handleBack()) finish();
                }
            });
        }
        showCameraScreen();
        if (prefs.getBoolean("updateAuto", false)) {
            new Handler().postDelayed(new Runnable() {
                public void run() { checkForUpdates(false); }
            }, 800);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingInstallApk != null
                && getPackageManager().canRequestPackageInstalls()) {
            File apk = pendingInstallApk;
            pendingInstallApk = null;
            launchInstall(apk);
        }
        if (textureView != null && hasCameraPermission()) startCamera();
    }

    @Override protected void onPause() {
        closeCamera();
        super.onPause();
    }

    /** System back, routed by current screen (v1.3): pages list returns
     *  to scan mode with scanned pages kept (never cleared, app does not
     *  exit); crop returns to the camera (like Cancel); enhance returns
     *  to edge correction (like Adjust Edges); camera screen falls
     *  through to the default behaviour (exit). Dialogs consume back
     *  themselves before this is reached. Returns true if handled. */
    private boolean handleBack() {
        switch (currentScreen) {
            case SCREEN_PAGES:
            case SCREEN_CROP:
                showCameraScreen();
                return true;
            case SCREEN_ENHANCE:
                showCropScreen();
                return true;
            case SCREEN_SETTINGS:
                showCameraScreen();
                return true;
            case SCREEN_HELP:
            case SCREEN_UPDATE:
                showSettingsScreen();
                return true;
            default:
                return false;
        }
    }

    @Override public void onBackPressed() {
        if (!handleBack()) super.onBackPressed();
    }

    // ---------------- helpers ----------------
    private boolean hasCameraPermission() {
        return checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private String S(int key) { return Str.get(lang, key); }
    private String S(int key, Object... args) {
        return String.format(Locale.US, Str.get(lang, key), args);
    }

    /** Language picker: Auto first, then the 8 languages with flags.
     *  Choice is remembered (SharedPreferences) and applied immediately
     *  by rebuilding the main screen. No Simplified Chinese option. */
    private void showLanguagePicker() {
        final AlertDialog dlg = new AlertDialog.Builder(this).create();
        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.rgb(32, 32, 32));
        col.setPadding(dp(12), dp(8), dp(12), dp(12));
        col.addView(label(S(Str.CHOOSE_LANGUAGE), 18));
        Button autoBtn = btn((langPref == Str.PREF_AUTO ? "✓ " : "")
                + "🌐 " + S(Str.AUTO_FOLLOW), new View.OnClickListener() {
            public void onClick(View v) { chooseLanguage(Str.PREF_AUTO, dlg); }
        });
        styleButton(autoBtn, langPref == Str.PREF_AUTO);
        col.addView(autoBtn);
        for (int i = 0; i < Str.LANG_COUNT; i++) {
            final int idx = i;
            Button b = btn((langPref == idx ? "✓ " : "")
                    + Str.LANG_FLAGS[idx] + " " + Str.LANG_NAMES[idx],
                    new View.OnClickListener() {
                public void onClick(View v) { chooseLanguage(idx, dlg); }
            });
            styleButton(b, langPref == idx);
            col.addView(b);
        }
        col.addView(btn(S(Str.CANCEL), new View.OnClickListener() {
            public void onClick(View v) { dlg.dismiss(); }
        }));
        scroll.addView(col);
        dlg.setView(scroll);
        dlg.show();
    }

    private void chooseLanguage(int pref, AlertDialog dlg) {
        langPref = pref;
        getSharedPreferences("docscan", MODE_PRIVATE).edit()
                .putInt("lang", pref).apply();
        lang = Str.resolve(Locale.getDefault(), langPref);
        dlg.dismiss();
        // Rebuild in the new language, landing back in Settings (v1.6:
        // the language picker now lives there, not on the camera screen).
        showSettingsScreen();
    }

    // Rounded (pill) button style (v1.2): corner radius 28dp, i.e. about
    // half the button height, so every button reads as a capsule, not a
    // square. Pressed state darkens + ripples; touch target stays >=48dp.
    private GradientDrawable roundedShape(int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(28));
        g.setColor(fill);
        return g;
    }

    private Drawable buttonBackground(boolean accent) {
        int normal = accent ? Color.rgb(0, 170, 100) : Color.rgb(235, 235, 235);
        int pressed = accent ? Color.rgb(0, 130, 75) : Color.rgb(170, 230, 200);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, roundedShape(pressed));
        states.addState(new int[]{-android.R.attr.state_enabled},
                roundedShape(Color.rgb(120, 120, 120)));
        states.addState(new int[]{}, roundedShape(normal));
        GradientDrawable mask = roundedShape(Color.WHITE);
        return new RippleDrawable(
                ColorStateList.valueOf(Color.argb(90, 0, 160, 90)), states, mask);
    }

    private void styleButton(Button b, boolean accent) {
        b.setBackground(buttonBackground(accent));
        b.setTextColor(accent ? Color.WHITE : Color.BLACK);
        b.setAllCaps(false);
        b.setPadding(dp(18), dp(10), dp(18), dp(10));
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(64));
        b.setElevation(dp(2));
        b.setStateListAnimator(null);
    }

    private Button btn(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text); b.setTextSize(16); b.setOnClickListener(l);
        styleButton(b, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    /** Button that shares its row width evenly (weight 1), so a row of
     *  buttons can never squeeze the last one off-screen on narrow
     *  displays or large font scales. */
    private Button btnFlex(String text, View.OnClickListener l) {
        Button b = btn(text, l);
        b.setSingleLine(true);
        b.setPadding(dp(6), dp(10), dp(6), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    /** Round the buttons of a shown AlertDialog too (positive = accent). */
    private void styleDialogButtons(AlertDialog dlg) {
        int[] which = {DialogInterface.BUTTON_POSITIVE,
                DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL};
        for (int w : which) {
            Button b = dlg.getButton(w);
            if (b == null) continue;
            styleButton(b, w == DialogInterface.BUTTON_POSITIVE);
            b.setTextSize(16);
            ViewGroup.LayoutParams lp = b.getLayoutParams();
            if (lp instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) lp;
                llp.setMargins(dp(6), dp(6), dp(6), dp(6));
                b.setLayoutParams(llp);
            }
        }
    }

    private TextView label(String text, float size) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        return t;
    }

    private LinearLayout bar() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(Color.rgb(32, 32, 32));
        l.setPadding(dp(6), dp(6), dp(6), dp(6));
        return l;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void busy(final String msg, final Runnable work, final Runnable done) {
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setMessage(msg).setCancelable(false).create();
        dlg.show();
        new Thread(new Runnable() {
            public void run() {
                try { work.run(); } catch (final Throwable t) {
                    runOnUiThread(new Runnable() { public void run() {
                        toast(S(Str.ERROR, t.getMessage())); }});
                }
                runOnUiThread(new Runnable() { public void run() {
                    dlg.dismiss(); if (done != null) done.run(); }});
            }
        }).start();
    }


    // ---------------- settings (v1.6) ----------------
    /** Current language selection as shown in Settings. */
    private String currentLanguageLabel() {
        if (langPref == Str.PREF_AUTO)
            return "🌐 " + S(Str.AUTO_FOLLOW) + " (" + Str.LANG_NAMES[lang] + ")";
        return Str.LANG_FLAGS[langPref] + " " + Str.LANG_NAMES[langPref];
    }

    private String appVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0)
                    .versionName;
        } catch (Exception e) {
            return "1.10";
        }
    }

    /** Full-width rounded settings row. */
    private Button settingsRow(String text, View.OnClickListener l) {
        Button b = btn(text, l);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(12), dp(6), dp(12), dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout screenColumn(int screen, String title) {
        currentScreen = screen;
        closeCamera();
        textureView = null;
        overlayView = null;
        root.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.BLACK);
        col.addView(label(title, 19));
        return col;
    }

    private void finishScreen(LinearLayout col) {
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showSettingsScreen() {
        LinearLayout col = screenColumn(SCREEN_SETTINGS,
                "⚙ " + S(Str.SETTINGS));
        col.addView(settingsRow("🌐 " + S(Str.LANGUAGE) + "："
                + currentLanguageLabel(), new View.OnClickListener() {
            public void onClick(View v) { showLanguagePicker(); }
        }));
        col.addView(settingsRow("📖 " + S(Str.HELP),
                new View.OnClickListener() {
            public void onClick(View v) { showHelpScreen(); }
        }));
        col.addView(settingsRow("🔄 " + S(Str.UPDATE) + "："
                + S(Str.CURRENT_VERSION, appVersionName()),
                new View.OnClickListener() {
            public void onClick(View v) { showUpdateScreen(); }
        }));
        col.addView(settingsRow("☕ " + S(Str.SUPPORT_KOFI),
                new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse(UpdateConfig.KOFI_URL)));
                } catch (Exception ignored) {
                    // No browser available; nothing else to do.
                }
            }
        }));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(spacer);
        LinearLayout row = bar();
        row.addView(btn(S(Str.BACK), new View.OnClickListener() {
            public void onClick(View v) { showCameraScreen(); }
        }));
        col.addView(row);
        finishScreen(col);
    }

    private void showHelpScreen() {
        LinearLayout col = screenColumn(SCREEN_HELP, "📖 " + S(Str.HELP));
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        TextView body = label(S(Str.HELP_BODY), 16);
        body.setLineSpacing(0, 1.25f);
        body.setPadding(dp(16), dp(8), dp(16), dp(16));
        scroll.addView(body);
        col.addView(scroll);
        LinearLayout row = bar();
        row.addView(btn(S(Str.BACK), new View.OnClickListener() {
            public void onClick(View v) { showSettingsScreen(); }
        }));
        col.addView(row);
        finishScreen(col);
    }

    private void showUpdateScreen() {
        LinearLayout col = screenColumn(SCREEN_UPDATE,
                "🔄 " + S(Str.UPDATE));
        col.addView(label(S(Str.CURRENT_VERSION, appVersionName()), 17));
        col.addView(label("GitHub: " + UpdateConfig.GITHUB_OWNER + "/"
                + UpdateConfig.GITHUB_REPO, 15));
        // Manual (default) / auto-check toggle, remembered.
        LinearLayout modeRow = bar();
        updateManualBtn = btn(S(Str.UPDATE_MANUAL),
                new View.OnClickListener() {
            public void onClick(View v) { setUpdateAuto(false); }
        });
        updateAutoBtn = btn(S(Str.UPDATE_AUTO),
                new View.OnClickListener() {
            public void onClick(View v) { setUpdateAuto(true); }
        });
        modeRow.addView(updateManualBtn);
        modeRow.addView(updateAutoBtn);
        col.addView(modeRow);
        updateHintView = label("", 15);
        updateHintView.setLineSpacing(0, 1.25f);
        col.addView(updateHintView);
        refreshUpdateModeUi();
        col.addView(settingsRow(S(Str.CHECK_UPDATE),
                new View.OnClickListener() {
            public void onClick(View v) { checkForUpdates(true); }
        }));
        updateStatusView = label("", 15);
        updateStatusView.setLineSpacing(0, 1.25f);
        col.addView(updateStatusView);
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(spacer);
        LinearLayout row = bar();
        row.addView(btn(S(Str.BACK), new View.OnClickListener() {
            public void onClick(View v) { showSettingsScreen(); }
        }));
        col.addView(row);
        finishScreen(col);
    }

    private boolean updateAuto() {
        return getSharedPreferences("docscan", MODE_PRIVATE)
                .getBoolean("updateAuto", false);
    }

    private void setUpdateAuto(boolean auto) {
        getSharedPreferences("docscan", MODE_PRIVATE).edit()
                .putBoolean("updateAuto", auto).apply();
        refreshUpdateModeUi();
    }

    private void refreshUpdateModeUi() {
        boolean auto = updateAuto();
        if (updateManualBtn != null) styleButton(updateManualBtn, !auto);
        if (updateAutoBtn != null) styleButton(updateAutoBtn, auto);
        if (updateHintView != null)
            updateHintView.setText(S(auto
                    ? Str.UPDATE_AUTO_HINT : Str.UPDATE_MANUAL_HINT));
    }

    private void setUpdateStatus(String msg) {
        if (updateStatusView != null) updateStatusView.setText(msg);
        else if (msg != null && msg.length() > 0) toast(msg);
    }

    /** Checks GitHub Releases for a newer version (v1.8). Manual
     *  checks report every outcome; the opt-in launch auto-check
     *  stays silent unless a newer version exists and never
     *  downloads or installs by itself. While the repo is private
     *  or has no public release the API answers 404, reported as
     *  "no public release yet", not a crash. */
    private void checkForUpdates(final boolean manual) {
        if (updateBusy) return;
        updateBusy = true;
        if (manual) setUpdateStatus(S(Str.UPDATE_CHECKING));
        final String current = appVersionName();
        new Thread(new Runnable() {
            public void run() {
                String latest = null, apkUrl = null;
                long apkSize = -1;
                boolean noRelease = false, failed = false;
                java.net.HttpURLConnection conn = null;
                try {
                    java.net.URL url = new java.net.URL(
                            UpdateConfig.latestReleaseApiUrl());
                    conn = (java.net.HttpURLConnection)
                            url.openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(15000);
                    conn.setRequestProperty("Accept",
                            "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent",
                            "DocScan/" + current);
                    int code = conn.getResponseCode();
                    if (code == 404) {
                        noRelease = true;
                    } else if (code != 200) {
                        failed = true;
                    } else {
                        StringBuilder body = new StringBuilder();
                        BufferedReader reader = new BufferedReader(
                                new InputStreamReader(
                                        conn.getInputStream(), "UTF-8"));
                        String line;
                        while ((line = reader.readLine()) != null)
                            body.append(line);
                        reader.close();
                        JSONObject release =
                                new JSONObject(body.toString());
                        latest = UpdateLogic.normalize(
                                release.optString("tag_name", ""));
                        JSONArray assets =
                                release.optJSONArray("assets");
                        if (assets != null) {
                            for (int i = 0; i < assets.length(); i++) {
                                JSONObject asset =
                                        assets.optJSONObject(i);
                                if (asset == null) continue;
                                String name =
                                        asset.optString("name", "");
                                if (name.toLowerCase(Locale.US)
                                        .endsWith(".apk")) {
                                    apkUrl = asset.optString(
                                            "browser_download_url", null);
                                    apkSize = asset.optLong("size", -1);
                                    break;
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    failed = true;
                } finally {
                    if (conn != null) conn.disconnect();
                }
                final String fLatest = latest, fApkUrl = apkUrl;
                final long fApkSize = apkSize;
                final boolean fNoRelease = noRelease, fFailed = failed;
                runOnUiThread(new Runnable() {
                    public void run() {
                        updateBusy = false;
                        if (isFinishing()) return;
                        if (fNoRelease) {
                            if (manual) setUpdateStatus(
                                    S(Str.UPDATE_NO_RELEASE));
                            return;
                        }
                        if (fFailed || fLatest == null
                                || fLatest.isEmpty()) {
                            if (manual) setUpdateStatus(
                                    S(Str.UPDATE_FAILED));
                            return;
                        }
                        if (!UpdateLogic.isNewer(current, fLatest)) {
                            if (manual) setUpdateStatus(
                                    S(Str.UPDATE_UP_TO_DATE, current));
                            return;
                        }
                        if (fApkUrl == null || fApkUrl.isEmpty()) {
                            setUpdateStatus(S(Str.UPDATE_NO_APK));
                            return;
                        }
                        setUpdateStatus(S(Str.UPDATE_NEW_TITLE)
                                + ": " + fLatest);
                        AlertDialog dlg = new AlertDialog.Builder(
                                MainActivity.this)
                                .setTitle(S(Str.UPDATE_NEW_TITLE))
                                .setMessage(S(Str.UPDATE_NEW_MSG,
                                        current, fLatest))
                                .setPositiveButton(S(Str.UPDATE_DOWNLOAD),
                                        new DialogInterface
                                                .OnClickListener() {
                                    public void onClick(
                                            DialogInterface d, int w) {
                                        downloadUpdate(fLatest, fApkUrl,
                                                fApkSize);
                                    }
                                })
                                .setNegativeButton(S(Str.UPDATE_LATER),
                                        null)
                                .create();
                        dlg.show();
                        styleDialogButtons(dlg);
                    }
                });
            }
        }, "docscan-update-check").start();
    }

    private void downloadUpdate(final String version,
            final String apkUrl, final long expectedSize) {
        if (updateBusy) return;
        updateBusy = true;
        updateDownloadCancelled = false;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(4));
        final ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        box.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        final TextView percent = label("0%", 14);
        percent.setGravity(Gravity.CENTER);
        box.addView(percent);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(S(Str.UPDATE_DOWNLOADING))
                .setView(box)
                .setCancelable(false)
                .setNegativeButton(S(Str.CANCEL),
                        new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        updateDownloadCancelled = true;
                    }
                })
                .create();
        dialog.show();
        styleDialogButtons(dialog);
        new Thread(new Runnable() {
            public void run() {
                File apkFile = null;
                boolean ok = false;
                java.net.HttpURLConnection conn = null;
                try {
                    File dir = new File(getCacheDir(), "updates");
                    if (!dir.exists()) dir.mkdirs();
                    apkFile = new File(dir,
                            "DocScan-" + version + ".apk");
                    File tmp = new File(dir, apkFile.getName() + ".tmp");
                    String url = apkUrl;
                    for (int hop = 0; hop < 6; hop++) {
                        conn = (java.net.HttpURLConnection)
                                new java.net.URL(url).openConnection();
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(30000);
                        conn.setInstanceFollowRedirects(false);
                        conn.setRequestProperty("User-Agent",
                                "DocScan/" + appVersionName());
                        int code = conn.getResponseCode();
                        if (code >= 300 && code < 400) {
                            String location =
                                    conn.getHeaderField("Location");
                            conn.disconnect();
                            conn = null;
                            if (location == null) break;
                            url = location;
                            continue;
                        }
                        if (code != 200) break;
                        long total = conn.getContentLengthLong();
                        if (total <= 0) total = expectedSize;
                        long done = 0;
                        int lastPercent = -1;
                        InputStream in = conn.getInputStream();
                        FileOutputStream out = new FileOutputStream(tmp);
                        byte[] buffer = new byte[65536];
                        int read;
                        while ((read = in.read(buffer)) > 0) {
                            if (updateDownloadCancelled) break;
                            out.write(buffer, 0, read);
                            done += read;
                            if (total > 0) {
                                final int pct = (int) Math.min(100,
                                        done * 100 / total);
                                if (pct != lastPercent) {
                                    lastPercent = pct;
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            bar.setProgress(pct);
                                            percent.setText(pct + "%");
                                        }
                                    });
                                }
                            }
                        }
                        in.close();
                        out.close();
                        if (!updateDownloadCancelled && done > 0
                                && (total <= 0 || done >= total)) {
                            if (apkFile.exists()) apkFile.delete();
                            ok = tmp.renameTo(apkFile);
                        } else {
                            tmp.delete();
                        }
                        break;
                    }
                } catch (Exception e) {
                    ok = false;
                } finally {
                    if (conn != null) conn.disconnect();
                }
                final boolean fOk = ok;
                final File fApk = apkFile;
                runOnUiThread(new Runnable() {
                    public void run() {
                        updateBusy = false;
                        dialog.dismiss();
                        if (isFinishing()) return;
                        if (updateDownloadCancelled) {
                            setUpdateStatus("");
                            return;
                        }
                        if (!fOk || fApk == null || !fApk.isFile()) {
                            setUpdateStatus(
                                    S(Str.UPDATE_DOWNLOAD_FAILED));
                            return;
                        }
                        installUpdate(fApk);
                    }
                });
            }
        }, "docscan-update-download").start();
    }

    private void installUpdate(final File apk) {
        if (!getPackageManager().canRequestPackageInstalls()) {
            pendingInstallApk = apk;
            AlertDialog dlg = new AlertDialog.Builder(this)
                    .setTitle(S(Str.UPDATE_INSTALL_PERM_TITLE))
                    .setMessage(S(Str.UPDATE_INSTALL_PERM_MSG))
                    .setPositiveButton(S(Str.UPDATE_OPEN_SETTINGS),
                            new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            try {
                                Intent intent = new Intent(
                                        android.provider.Settings
                                        .ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:"
                                                + getPackageName()));
                                startActivity(intent);
                            } catch (Exception e) {
                                setUpdateStatus(
                                        S(Str.UPDATE_DOWNLOAD_FAILED));
                            }
                        }
                    })
                    .setNegativeButton(S(Str.UPDATE_LATER),
                            new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            pendingInstallApk = null;
                        }
                    })
                    .create();
            dlg.show();
            styleDialogButtons(dlg);
            return;
        }
        launchInstall(apk);
    }

    private void launchInstall(File apk) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(ApkProvider.uriFor(apk),
                    "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            setUpdateStatus(S(Str.UPDATE_DOWNLOAD_FAILED));
        }
    }

    // ---------------- camera screen ----------------
    private void showCameraScreen() {
        currentScreen = SCREEN_CAMERA;
        closeCamera();
        root.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.BLACK);

        statusText = label(S(Str.STATUS_HINT), 17);
        liveFoundShown = false;
        col.addView(statusText);

        previewHolder = new FrameLayout(this);
        previewHolder.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        textureView = new TextureView(this);
        overlayView = new OverlayView(this);
        // Preview + overlay are sized to the aspect-fit area (see
        // fitPreviewToHolder) so the overlay quad maps 1:1 onto the
        // displayed preview with no stretch/crop mismatch.
        previewHolder.addView(textureView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER));
        previewHolder.addView(overlayView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER));
        previewHolder.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b,
                    int ol, int ot, int orr, int ob) {
                fitPreviewToHolder();
            }
        });
        col.addView(previewHolder);

        // Normal / continuous mode switch (v1.4): selected pill is accent.
        LinearLayout rowMode = bar();
        final Button[] modeSwitch = new Button[2];
        String[] modeNames = {S(Str.MODE_NORMAL), S(Str.MODE_BURST)};
        for (int i = 0; i < 2; i++) {
            final boolean burst = i == 1;
            modeSwitch[i] = btn(modeNames[i], new View.OnClickListener() {
                public void onClick(View v) {
                    burstMode = burst;
                    getSharedPreferences("docscan", MODE_PRIVATE).edit()
                            .putBoolean("burstMode", burstMode).apply();
                    markBurstMode(modeSwitch);
                }
            });
            rowMode.addView(modeSwitch[i]);
        }
        markBurstMode(modeSwitch);
        col.addView(rowMode);

        // Capture row (v1.6): flash pill left, large round icon-only
        // capture button centre, gallery pill right. Side pills share
        // the remaining width so long labels cannot squeeze the circle.
        LinearLayout row1 = bar();
        row1.setGravity(Gravity.CENTER_VERTICAL);
        flashBtn = btn(S(Str.FLASH_OFF), new View.OnClickListener() {
            public void onClick(View v) { toggleTorch(); }
        });
        flashBtn.setMinWidth(0);
        flashBtn.setSingleLine(true);
        row1.addView(flashBtn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int heightDp = (int) (getResources().getDisplayMetrics().heightPixels
                / getResources().getDisplayMetrics().density);
        int capDp = Core.captureButtonDp(heightDp);
        CaptureButton captureBtn = new CaptureButton(this);
        captureBtn.setContentDescription(S(Str.CAPTURE_CD));
        captureBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { capture(); }
        });
        LinearLayout.LayoutParams capLp = new LinearLayout.LayoutParams(
                dp(capDp), dp(capDp));
        capLp.setMargins(dp(6), dp(2), dp(6), dp(2));
        row1.addView(captureBtn, capLp);
        Button galleryBtn = btn(S(Str.GALLERY), new View.OnClickListener() {
            public void onClick(View v) { pickImage(); }
        });
        galleryBtn.setMinWidth(0);
        galleryBtn.setSingleLine(true);
        row1.addView(galleryBtn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(row1);

        LinearLayout row2 = bar();
        row2.addView(btn("⚙ " + S(Str.SETTINGS), new View.OnClickListener() {
            public void onClick(View v) { showSettingsScreen(); }
        }));
        pagesBtn = btn(pagesLabel(), new View.OnClickListener() {
            public void onClick(View v) { showPagesScreen(); }
        });
        row2.addView(pagesBtn);
        col.addView(row2);

        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (!hasCameraPermission()) {
            statusText.setText(S(Str.NEED_PERM));
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        } else {
            startCamera();
        }
    }

    private String pagesLabel() { return S(Str.PAGES_BTN, pages.size()); }

    private void markBurstMode(Button[] btns) {
        for (int i = 0; i < btns.length; i++) {
            boolean sel = (i == 1) == burstMode;
            styleButton(btns[i], sel);
            btns[i].setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    /** Size TextureView + overlay to the largest aspect-fit rect inside the
     *  holder (letterbox, whole frame visible, no distortion). The overlay
     *  normalized quad then maps exactly onto the displayed preview. */
    private void fitPreviewToHolder() {
        if (previewHolder == null || textureView == null || overlayView == null) return;
        int hw = previewHolder.getWidth(), hh = previewHolder.getHeight();
        if (hw <= 0 || hh <= 0) return;
        boolean swap = sensorOrientation == 90 || sensorOrientation == 270;
        int pw = swap ? previewSize.getHeight() : previewSize.getWidth();
        int ph = swap ? previewSize.getWidth() : previewSize.getHeight();
        float scale = Math.min((float) hw / pw, (float) hh / ph);
        int vw = Math.max(1, Math.round(pw * scale));
        int vh = Math.max(1, Math.round(ph * scale));
        ViewGroup.LayoutParams lp = textureView.getLayoutParams();
        if (lp.width == vw && lp.height == vh) return;
        textureView.setLayoutParams(new FrameLayout.LayoutParams(vw, vh, Gravity.CENTER));
        overlayView.setLayoutParams(new FrameLayout.LayoutParams(vw, vh, Gravity.CENTER));
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == REQ_CAMERA) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) {
                statusText.setText(S(Str.STATUS_HINT));
                startCamera();
            } else {
                statusText.setText(S(Str.PERM_DENIED_STATUS));
                toast(S(Str.PERM_DENIED_TOAST));
            }
        }
    }

    private void pickImage() {
        pendingSeedNorm = null; // gallery image has no live-preview seed
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, REQ_PICK);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if ((code == REQ_TREE_IMG || code == REQ_TREE_PDF)
                && result == RESULT_OK && data != null && data.getData() != null) {
            Uri tree = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(tree,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (SecurityException ignored) {}
            boolean isPdf = code == REQ_TREE_PDF;
            if (isPdf) { pdfTreeUri = tree.toString(); pdfLoc = Core.LOC_CUSTOM; }
            else { imgTreeUri = tree.toString(); imgLoc = Core.LOC_CUSTOM; }
            getSharedPreferences("docscan", MODE_PRIVATE).edit()
                    .putString(isPdf ? "pdfTreeUri" : "imgTreeUri", tree.toString())
                    .putInt(isPdf ? "pdfLoc" : "imgLoc", Core.LOC_CUSTOM)
                    .apply();
            toast(S(Str.LOCATION_SET, treeDisplay(tree.toString())));
            showPagesScreen();
            return;
        }
        if (code == REQ_PICK && result == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            busy(S(Str.READING_IMAGE), new Runnable() {
                public void run() {
                    try {
                        InputStream in = getContentResolver().openInputStream(uri);
                        Bitmap bmp = decodeSampled(in, 3200);
                        if (in != null) in.close();
                        if (bmp == null) throw new Exception(S(Str.CANNOT_READ_IMAGE));
                        sourceBmp = bmp;
                        sourceFocalPx = decodedFocalPx; // EXIF, may be 0
                    } catch (Exception e) { throw new RuntimeException(e.getMessage()); }
                }
            }, new Runnable() { public void run() {
                if (sourceBmp != null) showCropScreen(); }});
        }
    }

    private Bitmap decodeSampled(InputStream in, int maxDim) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[65536]; int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        byte[] bytes = bos.toByteArray();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= maxDim) sample *= 2;
        // Also cap very large images even below threshold steps.
        while (Math.max(o.outWidth, o.outHeight) / sample > maxDim) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o2);
        decodedFocalPx = 0;
        // Honour EXIF orientation if present; also derive focal length
        // in decoded-bitmap pixels for perspective aspect (v1.5).
        try {
            android.media.ExifInterface exif = new android.media.ExifInterface(
                    new java.io.ByteArrayInputStream(bytes));
            int orient = exif.getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL);
            int deg = orient == android.media.ExifInterface.ORIENTATION_ROTATE_90 ? 90
                    : orient == android.media.ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : orient == android.media.ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            if (deg != 0 && bmp != null) bmp = rotate(bmp, deg);
            if (bmp != null) {
                int origW = exif.getAttributeInt(
                        android.media.ExifInterface.TAG_PIXEL_X_DIMENSION, o.outWidth);
                int origH = exif.getAttributeInt(
                        android.media.ExifInterface.TAG_PIXEL_Y_DIMENSION, o.outHeight);
                double origLong = Math.max(origW, origH);
                double bmpLong = Math.max(bmp.getWidth(), bmp.getHeight());
                double fOrig = 0;
                int equiv35 = exif.getAttributeInt(
                        android.media.ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0);
                if (equiv35 > 0 && origLong > 0) {
                    // 35mm-equivalent: f_px = equiv / 36mm * long side px.
                    fOrig = equiv35 * origLong / 36.0;
                } else {
                    double focalMm = exif.getAttributeDouble(
                            android.media.ExifInterface.TAG_FOCAL_LENGTH, 0);
                    double res = exif.getAttributeDouble(
                            android.media.ExifInterface.TAG_FOCAL_PLANE_X_RESOLUTION, 0);
                    int unit = exif.getAttributeInt(
                            android.media.ExifInterface.TAG_FOCAL_PLANE_RESOLUTION_UNIT, 0);
                    double mmPerUnit = unit == 2 ? 25.4 : unit == 3 ? 10.0
                            : unit == 4 ? 1.0 : unit == 5 ? 0.001 : 0;
                    if (focalMm > 0 && res > 0 && mmPerUnit > 0)
                        fOrig = focalMm * res / mmPerUnit;
                }
                if (fOrig > 0 && origLong > 0)
                    decodedFocalPx = fOrig * bmpLong / origLong;
            }
        } catch (Exception ignored) {}
        return bmp;
    }

    private Bitmap rotate(Bitmap b, int deg) {
        Matrix m = new Matrix(); m.postRotate(deg);
        Bitmap out = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        if (out != b) b.recycle();
        return out;
    }

    // ---------------- Camera2 ----------------
    private void startCamera() {
        if (camera != null || textureView == null) return;
        if (camThread == null) {
            camThread = new HandlerThread("camera");
            camThread.start();
            camHandler = new Handler(camThread.getLooper());
        }
        if (analysisThread == null) {
            analysisThread = new HandlerThread("edge-analysis");
            analysisThread.start();
            analysisHandler = new Handler(analysisThread.getLooper());
        }
        if (textureView.isAvailable()) openCamera();
        else textureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) { openCamera(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture st) {}
        });
    }

    private void openCamera() {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            cameraId = null;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    cameraId = id;
                    Integer so = ch.get(CameraCharacteristics.SENSOR_ORIENTATION);
                    sensorOrientation = so != null ? so : 90;
                    Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    hasFlash = flash != null && flash;
                    // Focal length + sensor size for perspective aspect (v1.5).
                    float[] focals = ch.get(
                            CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                    cameraFocalMm = (focals != null && focals.length > 0)
                            ? focals[0] : 0;
                    android.util.SizeF phys = ch.get(
                            CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
                    sensorWmm = phys != null ? phys.getWidth() : 0;
                    StreamConfigurationMap map = ch.get(
                            CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                    if (map != null) {
                        Size[] jpegSizes = map.getOutputSizes(ImageFormat.JPEG);
                        Size best = null;
                        for (Size s : jpegSizes) {
                            long px = (long) s.getWidth() * s.getHeight();
                            if (px <= 4200L * 3200L
                                    && (best == null || px > (long) best.getWidth() * best.getHeight()))
                                best = s;
                        }
                        if (best == null && jpegSizes.length > 0) best = jpegSizes[0];
                        captureJpegW = best.getWidth();
                        captureJpegH = best.getHeight();
                        imageReader = ImageReader.newInstance(
                                best.getWidth(), best.getHeight(), ImageFormat.JPEG, 2);
                        double jpegAspect = (double) best.getWidth() / best.getHeight();
                        // Preview: aspect close to capture (so the live quad
                        // seeds the captured image well), prefer larger.
                        Size[] prev = map.getOutputSizes(SurfaceTexture.class);
                        Size bp = null; double bpScore = -1e9;
                        for (Size s : prev) {
                            if (s.getWidth() > 1920 || s.getHeight() > 1920) continue;
                            double aspect = (double) s.getWidth() / s.getHeight();
                            double score = -Math.abs(Math.log(aspect / jpegAspect)) * 3.0
                                    + Math.log((double) s.getWidth() * s.getHeight()) / 10.0;
                            if (score > bpScore) { bpScore = score; bp = s; }
                        }
                        if (bp != null) previewSize = bp;
                        // Analysis (YUV): ~640px wide, aspect close to preview.
                        double prevAspect = (double) previewSize.getWidth()
                                / previewSize.getHeight();
                        Size[] yuvSizes = map.getOutputSizes(ImageFormat.YUV_420_888);
                        Size ba = null; double baScore = -1e9;
                        if (yuvSizes != null) for (Size s : yuvSizes) {
                            if (s.getWidth() > 1280) continue;
                            double aspect = (double) s.getWidth() / s.getHeight();
                            double score = -Math.abs(Math.log(aspect / prevAspect)) * 3.0
                                    - Math.abs(Math.log(s.getWidth() / 640.0));
                            if (score > baScore) { baScore = score; ba = s; }
                        }
                        if (ba == null) ba = new Size(640, 480);
                        analysisReader = ImageReader.newInstance(
                                ba.getWidth(), ba.getHeight(),
                                ImageFormat.YUV_420_888, 2);
                        analysisReader.setOnImageAvailableListener(
                                new ImageReader.OnImageAvailableListener() {
                            public void onImageAvailable(ImageReader reader) {
                                onAnalysisFrame(reader);
                            }
                        }, analysisHandler);
                        runOnUiThread(new Runnable() {
                            public void run() { fitPreviewToHolder(); } });
                    }
                    break;
                }
            }
            if (cameraId == null) { toast(S(Str.NO_BACK_CAMERA)); return; }
            imageReader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                public void onImageAvailable(ImageReader reader) {
                    Image img = reader.acquireLatestImage();
                    if (img == null) return;
                    try {
                        ByteBuffer buf = img.getPlanes()[0].getBuffer();
                        byte[] bytes = new byte[buf.remaining()];
                        buf.get(bytes);
                        Bitmap bmp = decodeSampled(
                                new java.io.ByteArrayInputStream(bytes), 3200);
                        if (bmp != null) {
                            // EXIF in captured JPEG carries orientation; decodeSampled
                            // already applied it. If still landscape in portrait use,
                            // leave as-is: crop screen handles any orientation.
                            sourceBmp = bmp;
                            double cf = cameraFocalPxFor(bmp);
                            sourceFocalPx = cf > 0 ? cf : decodedFocalPx;
                        }
                    } catch (Exception e) {
                        runOnUiThread(new Runnable() { public void run() {
                            toast(S(Str.CAPTURE_READ_FAIL)); }});
                    } finally { img.close(); capturing = false; }
                    if (sourceBmp != null) runOnUiThread(new Runnable() {
                        public void run() { showCropScreen(); }});
                }
            }, camHandler);
            cm.openCamera(cameraId, new CameraDevice.StateCallback() {
                public void onOpened(CameraDevice dev) { camera = dev; createSession(); }
                public void onDisconnected(CameraDevice dev) { dev.close(); camera = null; }
                public void onError(CameraDevice dev, int err) {
                    dev.close(); camera = null;
                    runOnUiThread(new Runnable() { public void run() {
                        toast(S(Str.CAMERA_OPEN_FAIL, err)); }});
                }
            }, camHandler);
        } catch (CameraAccessException | SecurityException e) {
            toast(S(Str.CANNOT_OPEN_CAMERA, e.getMessage()));
        }
    }

    /** Focal length in sourceBmp pixels from CameraCharacteristics:
     *  f_px(full JPEG) = focalMm / sensorWidthMm * jpegWidth, scaled
     *  by the decode sampling factor (rotation swaps which bitmap side
     *  corresponds to the JPEG width; focal itself is isotropic).
     *  Returns 0 when characteristics are unavailable. */
    private double cameraFocalPxFor(Bitmap bmp) {
        if (cameraFocalMm <= 0 || sensorWmm <= 0 || captureJpegW <= 0)
            return 0;
        double fFull = cameraFocalMm / sensorWmm * captureJpegW;
        boolean swapped = (bmp.getWidth() > bmp.getHeight())
                != (captureJpegW > captureJpegH);
        double scale = (swapped ? bmp.getHeight() : bmp.getWidth())
                / (double) captureJpegW;
        return fFull * scale;
    }

    private void createSession() {
        try {
            SurfaceTexture st = textureView.getSurfaceTexture();
            if (st == null) return;
            st.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
            previewSurface = new Surface(st);
            java.util.List<Surface> surfaces = new ArrayList<Surface>();
            surfaces.add(previewSurface);
            surfaces.add(imageReader.getSurface());
            if (analysisReader != null) surfaces.add(analysisReader.getSurface());
            camera.createCaptureSession(surfaces,
                    new CameraCaptureSession.StateCallback() {
                        public void onConfigured(CameraCaptureSession s) {
                            session = s; startPreview();
                        }
                        public void onConfigureFailed(CameraCaptureSession s) {
                            runOnUiThread(new Runnable() { public void run() {
                                toast(S(Str.PREVIEW_FAIL)); }});
                        }
                    }, camHandler);
        } catch (CameraAccessException e) { toast(S(Str.CAMERA_ERROR, e.getMessage())); }
    }

    private void startPreview() {
        if (camera == null || session == null) return;
        try {
            CaptureRequest.Builder b = camera.createCaptureRequest(
                    CameraDevice.TEMPLATE_PREVIEW);
            if (previewSurface == null)
                previewSurface = new Surface(textureView.getSurfaceTexture());
            b.addTarget(previewSurface);
            if (analysisReader != null) b.addTarget(analysisReader.getSurface());
            b.set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            if (torchOn && hasFlash)
                b.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
            session.setRepeatingRequest(b.build(), null, camHandler);
        } catch (CameraAccessException e) { /* preview will just stay dark */ }
    }

    // ---------------- live edge preview ----------------
    /** Analysis-stream callback (background thread). Throttled to ~5/sec
     *  and drops frames while busy, so preview never janks. */
    private void onAnalysisFrame(ImageReader reader) {
        long now = System.currentTimeMillis();
        if (reader != analysisReader || now - lastAnalysisMs < 200
                || !analysisBusy.compareAndSet(false, true)) {
            Image drop = null;
            try { drop = reader.acquireLatestImage(); } catch (Exception ignored) {}
            if (drop != null) drop.close();
            return;
        }
        lastAnalysisMs = now;
        Image img = null;
        try {
            img = reader.acquireLatestImage();
            if (img == null) return;
            int[] dims = new int[2];
            int[][] ga = extractUpright(img, 320, dims);
            float[] q = Core.detectQuadPlausibleColor(ga[0], ga[1], dims[0], dims[1]);
            float[] show = null;
            int alpha = 255;
            synchronized (liveLock) {
                if (q != null) {
                    float[] norm = new float[8];
                    for (int i = 0; i < 4; i++) {
                        norm[i * 2] = q[i * 2] / dims[0];
                        norm[i * 2 + 1] = q[i * 2 + 1] / dims[1];
                    }
                    if (smoothedQuadNorm == null
                            || maxCornerDist(smoothedQuadNorm, norm) > 0.18f) {
                        smoothedQuadNorm = norm;
                    } else {
                        // EMA smoothing against jitter.
                        for (int i = 0; i < 8; i++)
                            smoothedQuadNorm[i] += (norm[i] - smoothedQuadNorm[i]) * 0.55f;
                    }
                    liveMissCount = 0;
                    lastLiveMs = System.currentTimeMillis();
                } else {
                    liveMissCount++;
                    if (liveMissCount >= 3) smoothedQuadNorm = null; // hide, don't lie
                }
                if (smoothedQuadNorm != null) {
                    show = smoothedQuadNorm.clone();
                    alpha = liveMissCount == 0 ? 255 : 130; // fade while unsure
                }
            }
            final float[] showQ = show;
            final int showAlpha = alpha;
            final OverlayView ov = overlayView;
            final TextView st = statusText;
            runOnUiThread(new Runnable() {
                public void run() {
                    if (ov == null || ov != overlayView) return;
                    ov.setQuad(showQ, showAlpha);
                    boolean found = showQ != null;
                    if (found != liveFoundShown && st != null && st == statusText) {
                        liveFoundShown = found;
                        st.setText(found
                                ? S(Str.EDGE_FOUND)
                                : S(Str.STATUS_HINT));
                    }
                }
            });
        } catch (Exception ignored) {
            // A bad frame must never kill the preview.
        } finally {
            if (img != null) img.close();
            analysisBusy.set(false);
        }
    }

    private static float maxCornerDist(float[] a, float[] b) {
        float m = 0;
        for (int i = 0; i < 4; i++) {
            float d = (float) Math.hypot(a[i * 2] - b[i * 2],
                    a[i * 2 + 1] - b[i * 2 + 1]);
            if (d > m) m = d;
        }
        return m;
    }

    /** YUV -> upright {gray, argb} of given width (rotation applied by
     *  inverse mapping, nearest sampling). dimsOut = {w,h}. Colour is
     *  kept (v1.4) so detection can separate a dark saturated document
     *  from a warm background; falls back to gray-as-colour if the
     *  chroma planes are unavailable. */
    private int[][] extractUpright(Image img, int targetW, int[] dimsOut) {
        Image.Plane[] planes = img.getPlanes();
        Image.Plane plane = planes[0];
        ByteBuffer buf = plane.getBuffer();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        boolean hasChroma = planes.length >= 3;
        ByteBuffer uBuf = hasChroma ? planes[1].getBuffer() : null;
        ByteBuffer vBuf = hasChroma ? planes[2].getBuffer() : null;
        int uRow = hasChroma ? planes[1].getRowStride() : 0;
        int uPix = hasChroma ? planes[1].getPixelStride() : 1;
        int vRow = hasChroma ? planes[2].getRowStride() : 0;
        int vPix = hasChroma ? planes[2].getPixelStride() : 1;
        int W = img.getWidth(), H = img.getHeight();
        int deg = jpegOrientation();
        boolean swap = deg == 90 || deg == 270;
        int upW = swap ? H : W, upH = swap ? W : H;
        int uw = targetW;
        int uh = Math.max(160, Math.min(640, Math.round(targetW * (float) upH / upW)));
        dimsOut[0] = uw; dimsOut[1] = uh;
        int[] gray = new int[uw * uh];
        int[] argb = new int[uw * uh];
        int cap = buf.capacity();
        int uCap = hasChroma ? uBuf.capacity() : 0;
        int vCap = hasChroma ? vBuf.capacity() : 0;
        for (int y = 0; y < uh; y++) {
            double v = (y + 0.5) / uh;
            for (int x = 0; x < uw; x++) {
                double u = (x + 0.5) / uw;
                double su, sv;
                switch (deg) {
                    case 90:  su = v;     sv = 1 - u; break;
                    case 180: su = 1 - u; sv = 1 - v; break;
                    case 270: su = 1 - v; sv = u;     break;
                    default:  su = u;     sv = v;     break;
                }
                int sx = Math.min(W - 1, (int) (su * W));
                int sy = Math.min(H - 1, (int) (sv * H));
                int idx = sy * rowStride + sx * pixelStride;
                int lum = idx < cap ? (buf.get(idx) & 0xFF) : 0;
                gray[y * uw + x] = lum;
                int r = lum, g = lum, b = lum;
                if (hasChroma) {
                    int cx = sx / 2, cy = sy / 2;
                    int ui = cy * uRow + cx * uPix;
                    int vi = cy * vRow + cx * vPix;
                    int uu = ui < uCap ? (uBuf.get(ui) & 0xFF) - 128 : 0;
                    int vv = vi < vCap ? (vBuf.get(vi) & 0xFF) - 128 : 0;
                    double yy = 1.164 * (lum - 16);
                    r = clamp255((int) Math.round(yy + 1.596 * vv));
                    g = clamp255((int) Math.round(yy - 0.813 * vv - 0.391 * uu));
                    b = clamp255((int) Math.round(yy + 2.018 * uu));
                }
                argb[y * uw + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        return new int[][]{gray, argb};
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : v > 255 ? 255 : v;
    }

    private void toggleTorch() {
        if (!hasFlash) { toast(S(Str.NO_FLASH)); return; }
        torchOn = !torchOn;
        flashBtn.setText(torchOn ? S(Str.FLASH_ON) : S(Str.FLASH_OFF));
        startPreview();
    }

    private int jpegOrientation() {
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        int degrees = rotation == Surface.ROTATION_0 ? 0
                : rotation == Surface.ROTATION_90 ? 90
                : rotation == Surface.ROTATION_180 ? 180 : 270;
        return (sensorOrientation - degrees + 360) % 360;
    }

    private void capture() {
        if (camera == null || session == null) {
            if (!hasCameraPermission()) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
            } else toast(S(Str.CAMERA_NOT_READY));
            return;
        }
        if (capturing) return;
        capturing = true;
        // Snapshot the live quad as a seed for the post-capture corner
        // screen (only if it was plausible and recent).
        synchronized (liveLock) {
            pendingSeedNorm = (smoothedQuadNorm != null && liveMissCount < 3
                    && System.currentTimeMillis() - lastLiveMs < 2000)
                    ? smoothedQuadNorm.clone() : null;
        }
        try {
            CaptureRequest.Builder b = camera.createCaptureRequest(
                    CameraDevice.TEMPLATE_STILL_CAPTURE);
            b.addTarget(imageReader.getSurface());
            b.set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            b.set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation());
            if (torchOn && hasFlash)
                b.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
            session.capture(b.build(), new CameraCaptureSession.CaptureCallback() {
                public void onCaptureFailed(CameraCaptureSession s,
                        CaptureRequest r, android.hardware.camera2.CaptureFailure f) {
                    capturing = false;
                    runOnUiThread(new Runnable() { public void run() {
                        toast(S(Str.CAPTURE_FAIL)); }});
                }
            }, camHandler);
        } catch (CameraAccessException e) {
            capturing = false; toast(S(Str.CAPTURE_FAIL_DETAIL, e.getMessage()));
        }
    }

    private void closeCamera() {
        try { if (session != null) session.close(); } catch (Exception ignored) {}
        session = null;
        try { if (camera != null) camera.close(); } catch (Exception ignored) {}
        camera = null;
        try { if (imageReader != null) imageReader.close(); } catch (Exception ignored) {}
        imageReader = null;
        try { if (analysisReader != null) analysisReader.close(); } catch (Exception ignored) {}
        analysisReader = null;
        if (analysisThread != null) {
            analysisThread.quitSafely();
            analysisThread = null;
            analysisHandler = null;
        }
        previewSurface = null;
        synchronized (liveLock) {
            smoothedQuadNorm = null;
            liveMissCount = 0;
        }
        torchOn = false;
    }

    // ---------------- crop screen ----------------
    private void showCropScreen() {
        currentScreen = SCREEN_CROP;
        closeCamera();
        textureView = null;
        overlayView = null;
        root.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.BLACK);
        col.addView(label(S(Str.CROP_TITLE), 17));

        final CropView crop = new CropView(this);
        crop.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(crop);

        LinearLayout row = bar();
        row.addView(btn(S(Str.CANCEL), new View.OnClickListener() {
            public void onClick(View v) { showCameraScreen(); }
        }));
        row.addView(btn(S(Str.RESET_FRAME), new View.OnClickListener() {
            public void onClick(View v) {
                if (detectedQuad != null) crop.setQuad(detectedQuad);
            }
        }));
        row.addView(btn(S(Str.NEXT_WARP), new View.OnClickListener() {
            public void onClick(View v) { warpAndShow(crop.getQuad()); }
        }));
        col.addView(row);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Detect on a downscaled copy, then scale quad back up.
        busy(S(Str.DETECTING), new Runnable() {
            public void run() {
                int sw = sourceBmp.getWidth(), sh = sourceBmp.getHeight();
                int maxDim = 480;
                double s = Math.min(1.0, (double) maxDim / Math.max(sw, sh));
                int dw = Math.max(20, (int) (sw * s)), dh = Math.max(20, (int) (sh * s));
                Bitmap small = Bitmap.createScaledBitmap(sourceBmp, dw, dh, true);
                int[] px = new int[dw * dh];
                small.getPixels(px, 0, dw, 0, 0, dw, dh);
                int[] gray = new int[dw * dh];
                for (int i = 0; i < px.length; i++) {
                    int c = px[i];
                    gray[i] = (int) (0.299 * ((c >> 16) & 0xFF)
                            + 0.587 * ((c >> 8) & 0xFF) + 0.114 * (c & 0xFF));
                }
                float[] q = Core.detectQuadColor(gray, px, dw, dh);
                // If we have a live-preview seed, snap it onto the captured
                // image's edges and keep whichever quad scores better.
                if (pendingSeedNorm != null) {
                    float[] seed = new float[8];
                    for (int i = 0; i < 4; i++) {
                        seed[i * 2] = pendingSeedNorm[i * 2] * dw;
                        seed[i * 2 + 1] = pendingSeedNorm[i * 2 + 1] * dh;
                    }
                    float[] refined = Core.refineQuadColor(gray, px, dw, dh, seed);
                    if (refined != null
                            && Core.quadScoreColor(gray, px, dw, dh, refined)
                               > Core.quadScoreColor(gray, px, dw, dh, q)) {
                        q = refined;
                    }
                    pendingSeedNorm = null;
                }
                float[] full = new float[8];
                for (int i = 0; i < 4; i++) {
                    full[i * 2] = (float) (q[i * 2] / s);
                    full[i * 2 + 1] = (float) (q[i * 2 + 1] / s);
                }
                detectedQuad = full;
                if (small != sourceBmp) small.recycle();
            }
        }, new Runnable() { public void run() {
            crop.setImage(sourceBmp, detectedQuad);
        }});
    }

    private void warpAndShow(final float[] quad) {
        lastQuad = quad.clone();
        rotateSteps = 0;
        busy(S(Str.WARPING), new Runnable() {
            public void run() { doWarp(quad); }
        }, new Runnable() { public void run() { showEnhanceScreen(); }});
    }

    /** Warp sourceBmp from quad into correctedBmp + enhancedBmp.
     *  Aspect: perspective estimate when enabled and focal is known
     *  and passes Core's confidence gates, else edge-length size.
     *  Rotation steps are re-applied so re-warping (aspect toggle)
     *  does not lose a rotation JS already chose. Background thread. */
    private void doWarp(float[] quad) {
        int sw = sourceBmp.getWidth(), sh = sourceBmp.getHeight();
        int[] src = new int[sw * sh];
        sourceBmp.getPixels(src, 0, sw, 0, 0, sw, sh);
        int[] size = null;
        perspApplied = false;
        if (aspectPersp && sourceFocalPx > 0) {
            double asp = Core.perspectiveAspect(quad, sw, sh, sourceFocalPx);
            if (!Double.isNaN(asp)) {
                size = Core.warpSizeAspect(quad, 2480, asp);
                perspApplied = true;
            }
        }
        if (size == null) size = Core.warpSize(quad, 2480);
        int[] out = Core.warp(src, sw, sh, quad, size[0], size[1]);
        correctedBmp = Bitmap.createBitmap(size[0], size[1],
                Bitmap.Config.ARGB_8888);
        correctedBmp.setPixels(out, 0, size[0], 0, 0, size[0], size[1]);
        for (int i = 0; i < rotateSteps; i++)
            correctedBmp = rotate(correctedBmp, 90);
        enhancedBmp = Enhance.apply(correctedBmp, enhanceMode, sharpenLevel);
    }

    // ---------------- enhance screen ----------------
    private void showEnhanceScreen() {
        currentScreen = SCREEN_ENHANCE;
        root.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.BLACK);
        col.addView(label(S(Str.ENHANCE_TITLE), 17));

        final ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageBitmap(enhancedBmp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(iv);

        final TextView dims = label("", 15);
        dims.setGravity(Gravity.CENTER);
        col.addView(dims);

        LinearLayout modes = bar();
        final Button[] modeBtns = new Button[3];
        String[] names = {S(Str.MODE_COLOR), S(Str.MODE_GRAY), S(Str.MODE_BW)};
        // Sharpen + aspect buttons are created first so every callback
        // can refresh the whole row set through refreshEnhanceUi.
        final Button sharpBtn = btnFlex("", new View.OnClickListener() {
            public void onClick(View v) {
                sharpenLevel = (sharpenLevel + 1) % 4;
                getSharedPreferences("docscan", MODE_PRIVATE).edit()
                        .putInt("sharpen", sharpenLevel).apply();
                busy(S(Str.APPLYING), new Runnable() {
                    public void run() {
                        enhancedBmp = Enhance.apply(correctedBmp,
                                enhanceMode, sharpenLevel);
                    }
                }, new Runnable() { public void run() {
                    refreshEnhanceUi(iv, dims, modeBtns, sharpBtnRef[0], aspectBtnRef[0]);
                }});
            }
        });
        final Button aspectBtn = btnFlex("", new View.OnClickListener() {
            public void onClick(View v) {
                if (sourceFocalPx <= 0) { toast(S(Str.NO_FOCAL)); return; }
                aspectPersp = !aspectPersp;
                getSharedPreferences("docscan", MODE_PRIVATE).edit()
                        .putBoolean("aspectPersp", aspectPersp).apply();
                busy(S(Str.WARPING), new Runnable() {
                    public void run() { doWarp(lastQuad); }
                }, new Runnable() { public void run() {
                    refreshEnhanceUi(iv, dims, modeBtns, sharpBtn, aspectBtnRef[0]);
                    if (aspectPersp && !perspApplied)
                        toast(S(Str.ASPECT_FALLBACK));
                }});
            }
        });
        aspectBtnRef[0] = aspectBtn;
        sharpBtnRef[0] = sharpBtn;
        for (int i = 0; i < 3; i++) {
            final int mode = i;
            modeBtns[i] = btnFlex(names[i], new View.OnClickListener() {
                public void onClick(View v) {
                    enhanceMode = mode;
                    busy(S(Str.APPLYING), new Runnable() {
                        public void run() {
                            enhancedBmp = Enhance.apply(correctedBmp,
                                    enhanceMode, sharpenLevel);
                        }
                    }, new Runnable() { public void run() {
                        refreshEnhanceUi(iv, dims, modeBtns, sharpBtn, aspectBtn);
                    }});
                }
            });
            modes.addView(modeBtns[i]);
        }
        modes.addView(btnFlex(S(Str.ROTATE), new View.OnClickListener() {
            public void onClick(View v) {
                rotateSteps = (rotateSteps + 1) % 4;
                busy(S(Str.ROTATING), new Runnable() {
                    public void run() {
                        correctedBmp = rotate(correctedBmp, 90);
                        enhancedBmp = Enhance.apply(correctedBmp,
                                enhanceMode, sharpenLevel);
                    }
                }, new Runnable() { public void run() {
                    refreshEnhanceUi(iv, dims, modeBtns, sharpBtn, aspectBtn);
                }});
            }
        }));
        col.addView(modes);

        LinearLayout opts = bar();
        opts.addView(sharpBtn);
        opts.addView(aspectBtn);
        col.addView(opts);

        LinearLayout row = bar();
        row.addView(btnFlex(S(Str.ADJUST_EDGES), new View.OnClickListener() {
            public void onClick(View v) { showCropScreen(); }
        }));
        row.addView(btnFlex(S(Str.ADD_PAGE), new View.OnClickListener() {
            public void onClick(View v) {
                busy(S(Str.ADDING), new Runnable() {
                    public void run() {
                        Page p = new Page();
                        ByteArrayOutputStream bos = new ByteArrayOutputStream();
                        enhancedBmp.compress(Bitmap.CompressFormat.JPEG, 92, bos);
                        p.jpeg = bos.toByteArray();
                        p.w = enhancedBmp.getWidth(); p.h = enhancedBmp.getHeight();
                        pages.add(p);
                    }
                }, new Runnable() { public void run() {
                    toast(S(Str.ADDED_PAGE, pages.size()));
                    // Continuous mode: straight back to the camera for the
                    // next page; normal mode: pages list (v1.4).
                    if (burstMode) showCameraScreen();
                    else showPagesScreen();
                }});
            }
        }));
        col.addView(row);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        refreshEnhanceUi(iv, dims, modeBtns, sharpBtn, aspectBtn);
    }

    // Hold the current sharpen/aspect buttons so callbacks created
    // before them can refresh the whole row set.
    private final Button[] aspectBtnRef = new Button[1];
    private final Button[] sharpBtnRef = new Button[1];

    private void refreshEnhanceUi(ImageView iv, TextView dims,
                                  Button[] modeBtns, Button sharpBtn,
                                  Button aspectBtn) {
        iv.setImageBitmap(enhancedBmp);
        dims.setText(S(Str.OUTPUT_SIZE,
                enhancedBmp.getWidth(), enhancedBmp.getHeight()));
        int[] levelKeys = {Str.SHARP_OFF, Str.SHARP_WEAK,
                Str.SHARP_MED, Str.SHARP_STRONG};
        sharpBtn.setText(S(Str.SHARPEN) + ": " + S(levelKeys[sharpenLevel]));
        styleButton(sharpBtn, sharpenLevel > 0);
        sharpBtn.setTypeface(sharpenLevel > 0
                ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        aspectBtn.setText(S(Str.ASPECT) + ": "
                + S(perspApplied ? Str.ASPECT_PERSP : Str.ASPECT_EDGE));
        styleButton(aspectBtn, perspApplied);
        aspectBtn.setTypeface(perspApplied
                ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        markMode(modeBtns);
    }

    private void markMode(Button[] btns) {
        for (int i = 0; i < btns.length; i++) {
            boolean sel = i == enhanceMode;
            styleButton(btns[i], sel);
            btns[i].setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    // ---------------- pages screen ----------------
    private void showPagesScreen() {
        currentScreen = SCREEN_PAGES;
        closeCamera();
        textureView = null;
        overlayView = null;
        root.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.BLACK);
        col.addView(label(S(Str.PAGES_TITLE, pages.size()), 17));

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        if (pages.isEmpty()) list.addView(label(S(Str.NO_PAGES_HINT), 15));
        for (int i = 0; i < pages.size(); i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(10), dp(6), dp(10), dp(6));
            ImageView thumb = new ImageView(this);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 8;
            thumb.setImageBitmap(BitmapFactory.decodeByteArray(
                    pages.get(i).jpeg, 0, pages.get(i).jpeg.length, o));
            thumb.setLayoutParams(new LinearLayout.LayoutParams(dp(84), dp(110)));
            thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
            thumb.setBackgroundColor(Color.DKGRAY);
            item.addView(thumb);
            TextView info = label(S(Str.PAGE_INFO, i + 1) + "\n"
                    + pages.get(i).w + "×" + pages.get(i).h, 15);
            info.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            item.addView(info);
            item.addView(btn(S(Str.DELETE), new View.OnClickListener() {
                public void onClick(View v) {
                    AlertDialog delDlg = new AlertDialog.Builder(MainActivity.this)
                            .setMessage(S(Str.DELETE_CONFIRM, idx + 1))
                            .setPositiveButton(S(Str.DELETE), new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int w) {
                                    pages.remove(idx); showPagesScreen();
                                }
                            })
                            .setNegativeButton(S(Str.CANCEL), null).create();
                    delDlg.show(); styleDialogButtons(delDlg);
                }
            }));
            list.addView(item);
        }
        scroll.addView(list);
        col.addView(scroll);

        LinearLayout row1 = bar();
        row1.addView(btn(S(Str.CONTINUE_SCAN), new View.OnClickListener() {
            public void onClick(View v) { showCameraScreen(); }
        }));
        row1.addView(btn(S(Str.SAVE_JPG), new View.OnClickListener() {
            public void onClick(View v) { saveImages(); }
        }));
        row1.addView(btn(S(Str.SAVE_PDF), new View.OnClickListener() {
            public void onClick(View v) { savePdf(); }
        }));
        col.addView(row1);
        LinearLayout row2 = bar();
        row2.addView(btn(S(Str.CLEAR_ALL), new View.OnClickListener() {
            public void onClick(View v) {
                if (pages.isEmpty()) { toast(S(Str.NO_PAGES_YET)); return; }
                AlertDialog clearDlg = new AlertDialog.Builder(MainActivity.this)
                        .setMessage(S(Str.CLEAR_CONFIRM, pages.size()))
                        .setPositiveButton(S(Str.CLEAR), new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                pages.clear(); showPagesScreen();
                            }
                        })
                        .setNegativeButton(S(Str.CANCEL), null).create();
                clearDlg.show(); styleDialogButtons(clearDlg);
            }
        }));
        col.addView(row2);
        col.addView(locationRow(false));
        col.addView(locationRow(true));
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // ---------------- saving ----------------
    private String stamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    }

    /** Insert a new file at a preset location (MediaStore RELATIVE_PATH,
     *  API 29+). Collection choice matters: MediaStore only allows
     *  certain primary directories per collection (Images: DCIM/Pictures,
     *  Downloads: Download), so Download presets go through the Downloads
     *  collection (that is how a JPG/PDF can land in the Download root
     *  without any SAF grant), Pictures images through Images, and the
     *  rest through the generic Files collection. Each candidate is
     *  tried in turn; if every insert is rejected the caller falls back
     *  to the default location and tells the user.
     *  API 26-28 has no RELATIVE_PATH/scoped-storage write to public
     *  folders without a storage permission (which this app does not
     *  request), so presets fall back to the app-specific external
     *  folder there instead of crashing. Target device is API 33. */
    private Uri insertMedia(boolean isPdf, String name, int loc) throws Exception {
        if (Build.VERSION.SDK_INT < 29) {
            File dir = new File(getExternalFilesDir(isPdf
                    ? Environment.DIRECTORY_DOCUMENTS
                    : Environment.DIRECTORY_PICTURES), "DocScan");
            if (!dir.exists()) dir.mkdirs();
            return Uri.fromFile(new File(dir, name));
        }
        String rel = Core.presetRelativePath(loc, isPdf);
        List<Uri> collections = new ArrayList<Uri>();
        if (rel.startsWith(Environment.DIRECTORY_DOWNLOADS)) {
            collections.add(MediaStore.Downloads.getContentUri(
                    MediaStore.VOLUME_EXTERNAL_PRIMARY));
            collections.add(MediaStore.Files.getContentUri("external"));
        } else if (rel.startsWith(Environment.DIRECTORY_PICTURES) && !isPdf) {
            collections.add(MediaStore.Images.Media.getContentUri(
                    MediaStore.VOLUME_EXTERNAL_PRIMARY));
            collections.add(MediaStore.Files.getContentUri("external"));
        } else {
            collections.add(MediaStore.Files.getContentUri("external"));
            collections.add(MediaStore.Downloads.getContentUri(
                    MediaStore.VOLUME_EXTERNAL_PRIMARY));
        }
        Exception last = null;
        for (Uri collection : collections) {
            try {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                cv.put(MediaStore.MediaColumns.MIME_TYPE,
                        isPdf ? "application/pdf" : "image/jpeg");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
                cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri uri = getContentResolver().insert(collection, cv);
                if (uri != null) return uri;
                last = new Exception(S(Str.CANNOT_CREATE_FILE));
            } catch (Exception e) {
                last = e; // directory not allowed for this collection: try next
            }
        }
        throw last != null ? last : new Exception(S(Str.CANNOT_CREATE_FILE));
    }

    /** Insert at the chosen preset; if MediaStore rejects that preset
     *  outright, save to the default location instead and flag it so the
     *  success message shows where the file actually went. */
    private Uri insertPreset(boolean isPdf, String name, int loc,
            boolean[] fellBack, String[] dest) throws Exception {
        try {
            return insertMedia(isPdf, name, loc);
        } catch (Exception e) {
            if (loc == Core.LOC_DEFAULT) throw e;
            fellBack[0] = true;
            dest[0] = defaultDisplay(isPdf);
            return insertMedia(isPdf, name, Core.LOC_DEFAULT);
        }
    }

    private void finishMedia(Uri uri) {
        if (Build.VERSION.SDK_INT < 29
                || !"content".equals(uri.getScheme())) return;
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
        getContentResolver().update(uri, cv, null, null);
    }

    // ---- remembered save locations (v1.3): images and PDF separately ----
    // Each type remembers a Core.LOC_* choice across restarts: a preset
    // (written via MediaStore, no SAF grant needed -- this is what makes
    // the Download root reachable, since Android 11+ blocks the SAF tree
    // picker from granting it) or CUSTOM (a SAF tree folder with
    // persistable permission, as in v1.2).

    private String defaultDisplay(boolean isPdf) {
        return Core.presetRelativePath(Core.LOC_DEFAULT, isPdf);
    }

    /** Human-readable folder name/path for a tree URI. */
    private String treeDisplay(String treeUriStr) {
        try {
            String docId = DocumentsContract.getTreeDocumentId(Uri.parse(treeUriStr));
            int colon = docId.indexOf(':');
            String path = colon >= 0 ? docId.substring(colon + 1) : docId;
            return path.isEmpty() ? docId : path;
        } catch (Exception e) {
            return treeUriStr;
        }
    }

    private int locOf(boolean isPdf) { return isPdf ? pdfLoc : imgLoc; }

    /** Preset name as shown in the chooser and the current-location row. */
    private String presetLabel(int loc, boolean isPdf) {
        switch (loc) {
            case Core.LOC_DOWNLOAD:
                return S(Str.DOWNLOAD_ROOT);
            case Core.LOC_DOWNLOAD_DOCSCAN:
                return "Download/DocScan";
            case Core.LOC_PICTURES_DOCSCAN:
                return "Pictures/DocScan";
            case Core.LOC_DOCUMENTS_DOCSCAN:
                return "Documents/DocScan";
            case Core.LOC_CUSTOM:
                return S(Str.CUSTOM_FOLDER);
            case Core.LOC_DEFAULT:
            default:
                return S(Str.DEFAULT_WORD) + " (" + defaultDisplay(isPdf) + ")";
        }
    }

    private String locationDisplay(boolean isPdf) {
        int loc = locOf(isPdf);
        if (loc == Core.LOC_CUSTOM) {
            String tree = isPdf ? pdfTreeUri : imgTreeUri;
            return tree != null ? treeDisplay(tree)
                    : defaultDisplay(isPdf) + " (" + S(Str.DEFAULT_WORD) + ")";
        }
        if (loc == Core.LOC_DEFAULT) return presetLabel(loc, isPdf);
        // Named presets read as their folder (e.g. Download), not a raw path.
        return loc == Core.LOC_DOWNLOAD ? "Download"
                : Core.presetRelativePath(loc, isPdf);
    }

    /** Where a save will actually land, for the success message.
     *  On API 26-28 presets write to the app-specific folder (see
     *  insertMedia), so report that real path there. */
    private String effectiveDest(boolean isPdf, String tree) {
        if (tree != null) return treeDisplay(tree);
        if (Build.VERSION.SDK_INT < 29) {
            File dir = getExternalFilesDir(isPdf
                    ? Environment.DIRECTORY_DOCUMENTS
                    : Environment.DIRECTORY_PICTURES);
            return (dir != null ? dir.getAbsolutePath() : "") + "/DocScan";
        }
        return locationDisplay(isPdf);
    }

    private void setLocation(boolean isPdf, int loc) {
        if (isPdf) pdfLoc = loc; else imgLoc = loc;
        getSharedPreferences("docscan", MODE_PRIVATE).edit()
                .putInt(isPdf ? "pdfLoc" : "imgLoc", loc).apply();
    }

    /** One row on the pages screen: current location + Change, which
     *  opens the preset/custom chooser. */
    private LinearLayout locationRow(final boolean isPdf) {
        LinearLayout row = bar();
        TextView t = label(S(isPdf ? Str.PDF_LOCATION : Str.IMG_LOCATION,
                locationDisplay(isPdf)), 13);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        row.addView(btn(S(Str.CHANGE), new View.OnClickListener() {
            public void onClick(View v) { showLocationChooser(isPdf); }
        }));
        return row;
    }

    /** Location chooser: presets first (no SAF picker, so Download root
     *  works), then Custom Folder which opens the SAF tree picker after
     *  a hint. Current choice is checked; choice is remembered. */
    private void showLocationChooser(final boolean isPdf) {
        final AlertDialog dlg = new AlertDialog.Builder(this).create();
        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.rgb(32, 32, 32));
        col.setPadding(dp(12), dp(8), dp(12), dp(12));
        col.addView(label(S(Str.CHOOSE_LOCATION) + " — "
                + S(isPdf ? Str.PDF_LOCATION : Str.IMG_LOCATION,
                        locationDisplay(isPdf)), 16));
        int[] presets = {Core.LOC_DEFAULT, Core.LOC_DOWNLOAD,
                Core.LOC_DOWNLOAD_DOCSCAN, Core.LOC_PICTURES_DOCSCAN,
                Core.LOC_DOCUMENTS_DOCSCAN};
        for (int i = 0; i < presets.length; i++) {
            final int loc = presets[i];
            Button b = btn((locOf(isPdf) == loc ? "✓ " : "")
                    + presetLabel(loc, isPdf), new View.OnClickListener() {
                public void onClick(View v) {
                    setLocation(isPdf, loc);
                    dlg.dismiss();
                    toast(S(Str.LOCATION_SET, locationDisplay(isPdf)));
                    showPagesScreen();
                }
            });
            styleButton(b, locOf(isPdf) == loc);
            col.addView(b);
        }
        String tree = isPdf ? pdfTreeUri : imgTreeUri;
        Button custom = btn((locOf(isPdf) == Core.LOC_CUSTOM ? "✓ " : "")
                + presetLabel(Core.LOC_CUSTOM, isPdf)
                + (tree != null ? " (" + treeDisplay(tree) + ")" : ""),
                new View.OnClickListener() {
            public void onClick(View v) {
                dlg.dismiss();
                showSafHint(isPdf);
            }
        });
        styleButton(custom, locOf(isPdf) == Core.LOC_CUSTOM);
        col.addView(custom);
        col.addView(btn(S(Str.CANCEL), new View.OnClickListener() {
            public void onClick(View v) { dlg.dismiss(); }
        }));
        scroll.addView(col);
        dlg.setView(scroll);
        dlg.show();
    }

    /** Brief hint before the SAF picker: the system blocks selecting
     *  the Download/storage root there, so point at subfolders and at
     *  the preset Download option. Continue opens the picker. */
    private void showSafHint(final boolean isPdf) {
        AlertDialog hint = new AlertDialog.Builder(this)
                .setMessage(S(Str.SAF_HINT))
                .setPositiveButton(S(Str.CONTINUE_WORD),
                        new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        pickFolder(isPdf);
                    }
                })
                .setNegativeButton(S(Str.CANCEL), null).create();
        hint.show(); styleDialogButtons(hint);
    }

    private void pickFolder(boolean isPdf) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        String cur = isPdf ? pdfTreeUri : imgTreeUri;
        if (cur != null) {
            try {
                i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(cur));
            } catch (Exception ignored) {}
        }
        startActivityForResult(i, isPdf ? REQ_TREE_PDF : REQ_TREE_IMG);
    }

    /** Forget the custom folder and revert that type to the default
     *  preset (used when a remembered folder becomes invalid). */
    private void clearTree(boolean isPdf) {
        if (isPdf) { pdfTreeUri = null; pdfLoc = Core.LOC_DEFAULT; }
        else { imgTreeUri = null; imgLoc = Core.LOC_DEFAULT; }
        getSharedPreferences("docscan", MODE_PRIVATE).edit()
                .remove(isPdf ? "pdfTreeUri" : "imgTreeUri")
                .putInt(isPdf ? "pdfLoc" : "imgLoc", Core.LOC_DEFAULT)
                .apply();
    }

    /** True if the remembered folder still exists and we still hold a
     *  persisted write permission for it. */
    private boolean validTree(String treeUriStr) {
        try {
            Uri tree = Uri.parse(treeUriStr);
            boolean permitted = false;
            for (UriPermission perm
                    : getContentResolver().getPersistedUriPermissions()) {
                if (perm.getUri().equals(tree) && perm.isWritePermission()) {
                    permitted = true; break;
                }
            }
            if (!permitted) return false;
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(
                    tree, DocumentsContract.getTreeDocumentId(tree));
            Cursor c = getContentResolver().query(children,
                    new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID},
                    null, null, null);
            if (c == null) return false;
            c.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Resolve the custom folder to save into, when CUSTOM is the
     *  remembered location. Returns the tree URI string, or null when a
     *  preset location applies. A remembered custom folder that has
     *  become invalid is cleared, the location reverts to the default
     *  preset, and fellBack[0] reports it. */
    private String resolveTree(boolean isPdf, boolean[] fellBack) {
        if (locOf(isPdf) != Core.LOC_CUSTOM) return null;
        String tree = isPdf ? pdfTreeUri : imgTreeUri;
        if (tree != null && validTree(tree)) return tree;
        clearTree(isPdf);
        fellBack[0] = true;
        return null;
    }

    /** Create a file in a SAF tree folder; returns its Uri. */
    private Uri createInTree(String treeUriStr, boolean isPdf, String name)
            throws Exception {
        Uri tree = Uri.parse(treeUriStr);
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(
                tree, DocumentsContract.getTreeDocumentId(tree));
        Uri uri = DocumentsContract.createDocument(getContentResolver(), parent,
                isPdf ? "application/pdf" : "image/jpeg", name);
        if (uri == null) throw new Exception(S(Str.CANNOT_CREATE_FILE));
        return uri;
    }

    private void saveImages() {
        if (pages.isEmpty()) { toast(S(Str.NO_PAGES_TO_SAVE)); return; }
        final String base = "DocScan_" + stamp();
        final int[] saved = {0};
        final String[] dest = {locationDisplay(false)};
        final boolean[] fellBack = {false};
        busy(S(Str.SAVING_IMAGES), new Runnable() {
            public void run() {
                String tree = resolveTree(false, fellBack);
                int loc = locOf(false);
                dest[0] = effectiveDest(false, tree);
                for (int i = 0; i < pages.size(); i++) {
                    try {
                        String name = base + "_p" + (i + 1) + ".jpg";
                        Uri uri = tree != null ? createInTree(tree, false, name)
                                : insertPreset(false, name, loc, fellBack, dest);
                        OutputStream out = getContentResolver().openOutputStream(uri);
                        out.write(pages.get(i).jpeg); out.close();
                        if (tree == null) finishMedia(uri);
                        saved[0]++;
                    } catch (Exception e) { throw new RuntimeException(e.getMessage()); }
                }
            }
        }, new Runnable() { public void run() {
            if (fellBack[0]) toast(S(Str.LOCATION_INVALID));
            toast(S(Str.SAVED_IMAGES_TO, saved[0], dest[0], base));
            if (fellBack[0]) showPagesScreen();
        }});
    }

    private void savePdf() {
        if (pages.isEmpty()) { toast(S(Str.NO_PAGES_TO_SAVE)); return; }
        final String name = "DocScan_" + stamp() + ".pdf";
        final String[] dest = {locationDisplay(true)};
        final boolean[] fellBack = {false};
        busy(S(Str.GENERATING_PDF), new Runnable() {
            public void run() {
                String tree = resolveTree(true, fellBack);
                int loc = locOf(true);
                dest[0] = effectiveDest(true, tree);
                PdfDocument doc = new PdfDocument();
                try {
                    int pageW = 595, pageH = 842; // A4 in points
                    for (Page p : pages) {
                        BitmapFactory.Options o = new BitmapFactory.Options();
                        o.inSampleSize = Math.max(1, p.w / 1654);
                        Bitmap bmp = BitmapFactory.decodeByteArray(p.jpeg, 0, p.jpeg.length, o);
                        PdfDocument.PageInfo info =
                                new PdfDocument.PageInfo.Builder(pageW, pageH, 1).create();
                        PdfDocument.Page page = doc.startPage(info);
                        Canvas c = page.getCanvas();
                        c.drawColor(Color.WHITE);
                        float sc = Math.min((float) pageW / bmp.getWidth(),
                                           (float) pageH / bmp.getHeight());
                        float dw = bmp.getWidth() * sc, dh = bmp.getHeight() * sc;
                        RectF dst = new RectF((pageW - dw) / 2, (pageH - dh) / 2,
                                (pageW + dw) / 2, (pageH + dh) / 2);
                        c.drawBitmap(bmp, null, dst, new Paint(Paint.FILTER_BITMAP_FLAG));
                        doc.finishPage(page);
                        bmp.recycle();
                    }
                    Uri uri = tree != null ? createInTree(tree, true, name)
                            : insertPreset(true, name, loc, fellBack, dest);
                    OutputStream out = getContentResolver().openOutputStream(uri);
                    doc.writeTo(out); out.close();
                    if (tree == null) finishMedia(uri);
                } catch (Exception e) { throw new RuntimeException(e.getMessage()); }
                finally { doc.close(); }
            }
        }, new Runnable() { public void run() {
            if (fellBack[0]) toast(S(Str.LOCATION_INVALID));
            toast(S(Str.SAVED_PDF_TO, dest[0], name));
            if (fellBack[0]) showPagesScreen();
        }});
    }

}
