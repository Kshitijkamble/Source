package tv.itachi.home;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Independent preview launcher: no services, network permissions, or package-state changes. */
public final class MainActivity extends Activity {
    private static final String[] DOCK = {"com.mediatek.wwtv.tvcenter", "com.netflix.ninja",
            "com.amazon.amazonvideo.livingroom", "com.google.android.youtube.tv"};
    private static final String[] DOCK_LABELS = {"Live TV", "Netflix", "Prime Video", "YouTube"};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<App> apps = new ArrayList<>();
    private final List<View> tiles = new ArrayList<>();
    private final List<View> topButtons = new ArrayList<>();
    private FrameLayout root, content;
    private ScrollView scroll;
    private SceneView scene;
    private RollingClock clock;
    private ValueAnimator launchAnimator;
    private Intent pendingLaunch;
    private boolean active, wakePending = true, receiverRegistered;
    private int lastTile, wallpaperIndex = -1;
    private long wallpaperEpoch;
    private float sx, sy;
    private AlertDialog dialog;
    private final Rect rect = new Rect();
    private final Runnable rotation = () -> {
        if (!active) return;
        updateWallpaper(); scheduleRotation();
    };
    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                wakePending = true;
                if (scene != null) scene.setActive(false);
                if (clock != null) clock.setActive(false);
                handler.removeCallbacks(rotation);
            } else if (Intent.ACTION_SCREEN_ON.equals(intent.getAction()) && active) {
                resumeEffects();
            }
        }
    };

    private static final class App {
        final String pkg, label;
        final Intent intent;
        App(String pkg, String label, Intent intent) { this.pkg = pkg; this.label = label; this.intent = intent; }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        // Wallpaper sequence survives activity recreation and app switching, using a monotonic clock.
        long saved = getPreferences(0).getLong("wallpaper_epoch", -1);
        long now = SystemClock.elapsedRealtime();
        wallpaperEpoch = saved >= 0 && saved <= now ? saved : now;
        getPreferences(0).edit().putLong("wallpaper_epoch", wallpaperEpoch).apply();
        lastTile = state == null ? getPreferences(0).getInt("last_tile", 0) : state.getInt("last_tile", 0);
        loadApps();
        root = new FrameLayout(this); root.setBackgroundColor(Color.BLACK); setContentView(root);
        scene = new SceneView(this); root.addView(scene, new FrameLayout.LayoutParams(-1, -1));
        content = new FrameLayout(this); root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        root.post(() -> { buildUi(); if (active) resumeEffects(); });
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF); filter.addAction(Intent.ACTION_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screen, filter);
        receiverRegistered = true;
    }

    @SuppressWarnings("deprecation")
    private void loadApps() {
        PackageManager pm = getPackageManager();
        Map<String, App> found = new HashMap<>();
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo info : pm.queryIntentActivities(query, 0)) {
                String pkg = info.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || pkg.equals("com.gathin.tvhome")
                        || pkg.contains("factory") || pkg.contains(".fac.") || pkg.contains("hkcfac")
                        || pkg.equals("com.mediatek.testpq") || pkg.equals("com.smartdevice.common.demonow")
                        || pkg.startsWith("com.at.") || pkg.startsWith("fusion.android.tv.demo")
                        || pkg.equals("com.google.android.tvlauncher") || found.containsKey(pkg)) continue;
                Intent open = new Intent(Intent.ACTION_MAIN).addCategory(category)
                        .setClassName(pkg, info.activityInfo.name);
                found.put(pkg, new App(pkg, info.loadLabel(pm).toString(), open));
            }
        }
        for (int i = 0; i < DOCK.length; i++) {
            App app = found.remove(DOCK[i]);
            Intent intent = app == null ? pm.getLeanbackLaunchIntentForPackage(DOCK[i]) : app.intent;
            if (intent == null) intent = pm.getLaunchIntentForPackage(DOCK[i]);
            if (intent == null && i == 0) intent = new Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI)
                    .setPackage(DOCK[i]);
            // Keep all four dock positions stable, even when an app is unavailable.
            apps.add(new App(DOCK[i], DOCK_LABELS[i], intent));
        }
        List<App> rest = new ArrayList<>(found.values());
        rest.sort(Comparator.comparing(a -> a.label.toLowerCase(java.util.Locale.ROOT)));
        apps.addAll(rest);
    }

    private int x(float value) { return Math.round(value * sx); }
    private int y(float value) { return Math.round(value * sy); }
    private void place(View view, int width, int height, int left, int top) {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(x(width), y(height));
        params.leftMargin = x(left); params.topMargin = y(top); content.addView(view, params);
    }
    private TextView text(String value, float size) {
        TextView view = new TextView(this); view.setText(value); view.setTextColor(Color.WHITE);
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, y(size));
        view.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        view.setGravity(Gravity.CENTER); return view;
    }

    private void buildUi() {
        sx = Math.max(1, root.getWidth()) / 1280f; sy = Math.max(1, root.getHeight()) / 720f;
        clock = new RollingClock(this); place(clock, 410, 125, 65, 40);
        String[] labels = {"Inputs", "Wi-Fi", "Settings"};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView button = text(labels[i], 20); button.setFocusable(true); button.setId(View.generateViewId());
            button.setContentDescription(labels[i]);
            place(button, 145, 52, 735 + i * 158, 57); topButtons.add(button);
            button.setOnFocusChangeListener((v, focus) -> {
                GradientDrawable background = new GradientDrawable(); background.setCornerRadius(y(26));
                background.setColor(focus ? 0x44FFFFFF : 0x22000000);
                background.setStroke(y(1), focus ? Color.WHITE : 0x55FFFFFF); v.setBackground(background);
                if (focus) follow(v);
            });
            button.setBackground(pill());
            button.setOnClickListener(v -> {
                if (index == 0) showInputs();
                else openSystem(new Intent(index == 1 ? Settings.ACTION_WIFI_SETTINGS : Settings.ACTION_SETTINGS));
            });
            button.setOnKeyListener((v, key, event) -> {
                if (key < KeyEvent.KEYCODE_DPAD_UP || key > KeyEvent.KEYCODE_DPAD_RIGHT) return false;
                if (event.getAction() != KeyEvent.ACTION_DOWN) return true;
                if (key == KeyEvent.KEYCODE_DPAD_DOWN && !tiles.isEmpty()) tiles.get(lastTile).requestFocus();
                else if (key == KeyEvent.KEYCODE_DPAD_LEFT && index > 0) topButtons.get(index - 1).requestFocus();
                else if (key == KeyEvent.KEYCODE_DPAD_RIGHT && index < 2) topButtons.get(index + 1).requestFocus();
                return true;
            });
        }
        scroll = new ScrollView(this); scroll.setFillViewport(false); scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false); scroll.setSmoothScrollingEnabled(true);
        scroll.setClipToPadding(false); scroll.setPadding(0, y(20), 0, y(15));
        place(scroll, 1200, 285, 40, 435);
        LinearLayout rows = new LinearLayout(this); rows.setOrientation(LinearLayout.VERTICAL);
        rows.setClipChildren(false); rows.setClipToPadding(false);
        scroll.addView(rows, new ScrollView.LayoutParams(-1, -2));
        for (int start = 0; start < apps.size(); start += 4) {
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            row.setClipChildren(false); row.setClipToPadding(false);
            rows.addView(row, new LinearLayout.LayoutParams(-1, y(170)));
            for (int c = 0; c < 4; c++) {
                final int position = start + c;
                if (position >= apps.size()) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1)); continue;
                }
                App app = apps.get(position);
                FrameLayout tile = new FrameLayout(this); tile.setFocusable(true); tile.setClickable(true);
                tile.setId(View.generateViewId()); tile.setContentDescription(app.label);
                tile.setClipChildren(false); tile.setClipToPadding(false);
                row.addView(tile, new LinearLayout.LayoutParams(0, y(165), 1));
                LogoView logo = new LogoView(this, app.pkg, app.label);
                FrameLayout.LayoutParams imageParams = new FrameLayout.LayoutParams(x(210), y(98), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                imageParams.topMargin = y(12); tile.addView(logo, imageParams);
                TextView name = text(app.label, 18); name.setMaxLines(1); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                name.setAlpha(0); FrameLayout.LayoutParams nameParams = new FrameLayout.LayoutParams(-1, y(32), Gravity.TOP);
                nameParams.topMargin = y(122); tile.addView(name, nameParams);
                tiles.add(tile);
                tile.setOnFocusChangeListener((v, focus) -> {
                    logo.animate().scaleX(focus ? 1.16f : 1).scaleY(focus ? 1.16f : 1).setDuration(170).start();
                    name.animate().alpha(focus ? 1 : 0).setDuration(140).start();
                    if (focus) {
                        lastTile = position; tile.post(() -> follow(tile));
                        getPreferences(0).edit().putInt("last_tile", position).apply();
                    }
                });
                tile.setOnClickListener(v -> launch(app.intent));
                tile.setOnKeyListener((v, key, event) -> {
                    int direction;
                    switch (key) {
                        case KeyEvent.KEYCODE_DPAD_LEFT: direction = 0; break;
                        case KeyEvent.KEYCODE_DPAD_RIGHT: direction = 1; break;
                        case KeyEvent.KEYCODE_DPAD_UP: direction = 2; break;
                        case KeyEvent.KEYCODE_DPAD_DOWN: direction = 3; break;
                        default: return false;
                    }
                    if (event.getAction() != KeyEvent.ACTION_DOWN) return true;
                    int next = SceneMath.neighbor(position, direction, tiles.size());
                    if (next < 0) topButtons.get(Math.min(2, position)).requestFocus();
                    else tiles.get(next).requestFocus();
                    return true;
                });
            }
        }
        scroll.getViewTreeObserver().addOnScrollChangedListener(() -> {
            View focused = getCurrentFocus(); if (focused != null) follow(focused);
        });
        lastTile = Math.max(0, Math.min(lastTile, tiles.size() - 1));
        tiles.get(lastTile).requestFocus();
        updateWallpaper();
    }

    private GradientDrawable pill() {
        GradientDrawable background = new GradientDrawable(); background.setColor(0x33000000);
        background.setCornerRadius(y(26)); background.setStroke(y(1), 0x66FFFFFF); return background;
    }
    private void follow(View view) {
        if (scene == null || !view.isAttachedToWindow()) return;
        rect.set(0, 0, view.getWidth(), view.getHeight()); root.offsetDescendantRectToMyCoords(view, rect);
        scene.focus(rect.exactCenterX(), rect.exactCenterY() - (tiles.contains(view) ? y(25) : 0));
    }
    private void launch(Intent intent) {
        if (!active || pendingLaunch != null) return;
        if (intent == null) { Toast.makeText(this, "App is unavailable", Toast.LENGTH_SHORT).show(); return; }
        pendingLaunch = intent;
        launchAnimator = ValueAnimator.ofFloat(0, 1); launchAnimator.setDuration(180);
        launchAnimator.setInterpolator(new DecelerateInterpolator());
        View tile = getCurrentFocus();
        launchAnimator.addUpdateListener(animator -> {
            float value = (float) animator.getAnimatedValue();
            scene.setLaunchZoom(1 + value * .045f); content.setAlpha(1 - value * .65f);
            if (tile != null) { tile.setScaleX(1 + value * .12f); tile.setScaleY(1 + value * .12f); }
        });
        launchAnimator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                Intent open = pendingLaunch; pendingLaunch = null;
                if (open == null || !active) return;
                try { startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (ActivityNotFoundException | SecurityException error) {
                    Toast.makeText(MainActivity.this, "This app cannot be opened", Toast.LENGTH_LONG).show();
                    resetLaunch();
                }
            }
        });
        launchAnimator.start();
    }
    private void resetLaunch() {
        pendingLaunch = null;
        if (launchAnimator != null) { launchAnimator.cancel(); launchAnimator = null; }
        if (scene != null) scene.setLaunchZoom(1);
        if (content != null) content.setAlpha(1);
        for (View tile : tiles) { tile.setScaleX(1); tile.setScaleY(1); }
    }
    private void openSystem(Intent intent) {
        try { startActivity(intent); }
        catch (ActivityNotFoundException | SecurityException error) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS).setPackage("com.android.tv.settings")); }
            catch (ActivityNotFoundException | SecurityException unavailable) {
                Toast.makeText(this, "Use the remote's Settings button", Toast.LENGTH_LONG).show();
            }
        }
    }
    private void showInputs() {
        List<String> labels = new ArrayList<>(); List<Intent> targets = new ArrayList<>();
        TvInputManager manager = (TvInputManager) getSystemService(TV_INPUT_SERVICE);
        try {
            if (manager != null) for (TvInputInfo input : manager.getTvInputList()) {
                if (!input.isPassthroughInput()) continue;
                CharSequence custom = input.loadCustomLabel(this);
                labels.add((custom == null ? input.loadLabel(this) : custom).toString());
                targets.add(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.getId())));
            }
        } catch (SecurityException error) { android.util.Log.w("ItachiHome", "Inputs are restricted by firmware", error); }
        labels.add("Live TV"); targets.add(apps.get(0).intent);
        dialog = new AlertDialog.Builder(this).setTitle("Inputs")
                .setItems(labels.toArray(new String[0]), (d, which) -> launch(targets.get(which)))
                .setNegativeButton("Cancel", null).create();
        dialog.show();
    }
    private void updateWallpaper() {
        int next = SceneMath.wallpaper(SystemClock.elapsedRealtime() - wallpaperEpoch);
        if (next != wallpaperIndex) { wallpaperIndex = next; scene.load(next); }
    }
    private void scheduleRotation() {
        handler.removeCallbacks(rotation);
        long elapsed = Math.max(0, SystemClock.elapsedRealtime() - wallpaperEpoch);
        handler.postDelayed(rotation, SceneMath.ROTATION_MS - elapsed % SceneMath.ROTATION_MS);
    }
    private void resumeEffects() {
        if (clock == null) return;
        scene.setActive(true); clock.setActive(true); updateWallpaper(); scheduleRotation();
        if (wakePending) { scene.wakeSpin(); wakePending = false; }
    }
    @Override protected void onResume() {
        super.onResume(); active = true; resetLaunch(); resumeEffects();
    }
    @Override protected void onPause() {
        active = false; resetLaunch(); handler.removeCallbacks(rotation);
        if (scene != null) scene.setActive(false);
        if (clock != null) clock.setActive(false);
        if (dialog != null) { dialog.dismiss(); dialog = null; }
        super.onPause();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent); setIntent(intent);
        if (!tiles.isEmpty()) tiles.get(lastTile).requestFocus();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("last_tile", lastTile); super.onSaveInstanceState(state);
    }
    @Override public void onBackPressed() {
        if (scroll != null) scroll.smoothScrollTo(0, 0);
        if (!tiles.isEmpty()) tiles.get(Math.min(lastTile, 3)).requestFocus();
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (receiverRegistered) unregisterReceiver(screen);
        if (scene != null) scene.dispose();
        super.onDestroy();
    }
}
