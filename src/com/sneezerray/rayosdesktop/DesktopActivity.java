package com.sneezerray.rayosdesktop;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DesktopActivity extends Activity {
    private Prefs prefs;
    private FrameLayout root, windowLayer, panelLayer;
    private WallpaperView wallpaper;
    private Hud hud;
    private final List<AppWindow> windows = new ArrayList<>();
    private final List<AppWindow> minimized = new ArrayList<>();
    private FrameLayout startMenu, notifPanel, quickPanel, searchPanel;
    private TextView clock, date, weather, wifiLabel;
    private LinearLayout notifList, taskbarPinned;
    private DesktopNewsWidget desktopNewsWidget;
    private List<String> notifications = new ArrayList<>();
    private List<AppDiscovery.AppInfo> apps = new ArrayList<>();
    private final Handler handler = new Handler();
    private final Runnable wallpaperRotate = new Runnable() { @Override public void run() { fetchDynamicWallpaper(); handler.postDelayed(this, 60_000); } };
    private boolean dynamicWallpaperEnabled = false;
    private ScreensaverView screensaver; private final Runnable idleSaver = new Runnable(){@Override public void run(){ showScreensaver(); }}; private long idleMs = 120000;
    private final android.content.BroadcastReceiver pkgReceiver = new android.content.BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refreshApps(); rebuildDesktop(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        apps = AppDiscovery.all(this);
        notifications = new ArrayList<>(Arrays.asList(
                "Welcome to RAY OS Desktop",
                "Inputs are available from the Inputs button",
                "Open Settings to personalize your desktop"));

        root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg(this));
        setContentView(root);
        applyImmersive();

        wallpaper = new WallpaperView(this);
        root.addView(wallpaper, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        applyWallpaper();

        root.addView(buildDesktopIcons(), new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        desktopNewsWidget = new DesktopNewsWidget(this);
        FrameLayout.LayoutParams nwLp = new FrameLayout.LayoutParams(Theme.dp(this, 360), FrameLayout.LayoutParams.WRAP_CONTENT);
        nwLp.gravity = Gravity.TOP | Gravity.RIGHT;
        nwLp.topMargin = Theme.dp(this, 20);
        nwLp.rightMargin = Theme.dp(this, 20);
        nwLp.bottomMargin = Theme.dp(this, 80);
        desktopNewsWidget.setLayoutParams(nwLp);
        root.addView(desktopNewsWidget);

        windowLayer = new FrameLayout(this);
        root.addView(windowLayer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        panelLayer = new FrameLayout(this);
        root.addView(panelLayer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        hud = new Hud(this, this);
        root.addView(hud.getView());

        FrameLayout taskbarLayer = new FrameLayout(this);
        root.addView(taskbarLayer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        taskbarLayer.addView(buildTaskbar());

        startMenu = buildStartMenu();
        notifPanel = buildNotificationCenter();
        quickPanel = buildQuickSettings();
        searchPanel = buildSearch();
        for (FrameLayout p : new FrameLayout[]{startMenu, notifPanel, quickPanel,
                searchPanel}) {
            p.setVisibility(View.GONE);
            panelLayer.addView(p, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }

        handler.postDelayed(this::tickClock, 0);
        handler.postDelayed(this::tickClock, 30000);
        if (prefs.isFirstRun() || !prefs.getBool("dynamic_wallpaper_set", false)) {
            prefs.putBool("dynamic_wallpaper", true); prefs.putBool("dynamic_wallpaper_set", true);
        }
        if (prefs.getBool("dynamic_wallpaper", true)) startDynamicWallpaper();
        resetIdleTimer();

        IntentFilter pf = new IntentFilter(); pf.addAction(Intent.ACTION_PACKAGE_ADDED); pf.addAction(Intent.ACTION_PACKAGE_REMOVED); pf.addAction(Intent.ACTION_PACKAGE_CHANGED); pf.addDataScheme("package"); registerReceiver(pkgReceiver, pf);
        SoundFx.init(this);
        if (prefs.isFirstRun() || !prefs.legalAccepted()) showWizard();
    }

    private View buildDesktopIcons() {
        FrameLayer icons = new FrameLayer(this);
        ScrollView sv = new ScrollView(this);
        FrameLayout.LayoutParams svlp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        svlp.bottomMargin = Theme.dp(this, 70);
        sv.setLayoutParams(svlp);
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.HORIZONTAL);
        outer.setGravity(Gravity.TOP | Gravity.LEFT);
        outer.setPadding(Theme.dp(this, 20), Theme.dp(this, 20), Theme.dp(this, 20), Theme.dp(this, 20));

        List<IconItem> items = new ArrayList<>();
        java.util.List<String> order = prefs.desktopShortcuts();
        java.util.LinkedHashSet<String> wanted = new java.util.LinkedHashSet<>();
        wanted.add("sys:thispc"); wanted.add("sys:files"); wanted.add("sys:settings"); wanted.add("sys:search");
        for (AppDiscovery.AppInfo a : apps) wanted.add("app:"+a.pkg);
        if (order.isEmpty()) order.addAll(wanted);
        else { for (String w : wanted) if (!order.contains(w)) order.add(w); }
        // remove stale apps
        java.util.Iterator<String> it = order.iterator();
        while (it.hasNext()) { String k = it.next(); if (k.startsWith("app:") && AppDiscovery.find(this, k.substring(4))==null) it.remove(); }
        prefs.desktopShortcuts(order);
        for (String key : order) {
            if (key.equals("sys:thispc")) {
                items.add(new IconItem("This PC", resolveSystemIcon("com.android.documentsui", "com.android.tv.settings"), GlyphView.MONITOR, Theme.BLUE, v -> openFileExplorer(), key));
            } else if (key.equals("sys:files")) {
                items.add(new IconItem("File Explorer", resolveSystemIcon("com.android.documentsui", "com.google.android.documentsui", "com.android.tv.documentsui"), GlyphView.FOLDER, Theme.YELLOW, v -> openFileExplorer(), key));
            } else if (key.equals("sys:settings")) {
                AppDiscovery.AppInfo sapp = AppDiscovery.find(this, "com.android.tv.settings");
                items.add(new IconItem("Settings", sapp!=null?sapp.icon:resolveSystemIcon("com.android.settings"), GlyphView.GEAR, Theme.BLUE, v -> openSettings(), key));
            } else if (key.equals("sys:search")) {
                AppDiscovery.AppInfo sapp=AppDiscovery.find(this,"com.sneezerray.search");
                if(sapp!=null) items.add(new IconItem("Search", sapp.icon, v -> openSearchApp(), key));
                else items.add(new IconItem("Search", resolveSystemIcon("com.android.quicksearchbox","com.google.android.katniss"), GlyphView.SEARCH, Theme.BLUE, v -> openSearchApp(), key));
            } else if (key.startsWith("app:")) {
                AppDiscovery.AppInfo app = AppDiscovery.find(this, key.substring(4));
                if (app != null) items.add(new IconItem(app.label, app.icon, v -> launchApp(app), key));
            }
        }
        int cols = 4;
        int colW = Theme.dp(this, 110);
        int rows = (int)Math.ceil(items.size()/(double)cols);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int ccol=0; ccol<cols; ccol++) {
                int i = r*cols + ccol;
                if (i >= items.size()) break;
                View tile = iconTile(items.get(i));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(colW, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = Theme.dp(this, 18); lp.bottomMargin = Theme.dp(this, 14);
                tile.setLayoutParams(lp); row.addView(tile);
            }
            outer.addView(row);
        }
        outer.setOrientation(LinearLayout.VERTICAL);
        sv.addView(outer); icons.addView(sv);
        return icons;
    }

    private static class FrameLayer extends FrameLayout {
        FrameLayer(Context c) { super(c); }
    }

    private static class IconItem {
        final String label; final Integer glyph; final android.graphics.drawable.Drawable icon;
        final int color; final View.OnClickListener click; final String key;
        IconItem(String label, int glyph, int color, View.OnClickListener click, String key) {
            this.label = label; this.glyph = glyph; this.color = color; this.click = click; this.icon = null; this.key = key;
        }
        IconItem(String label, android.graphics.drawable.Drawable icon, View.OnClickListener click, String key) {
            this.label = label; this.icon = icon; this.glyph = null; this.color = 0; this.click = click; this.key = key;
        }
        IconItem(String label, android.graphics.drawable.Drawable icon, Integer glyph, int color, View.OnClickListener click, String key) {
            this.label = label; this.icon = icon; this.glyph = glyph; this.color = color; this.click = click; this.key = key;
        }
    }

    private View iconTile(IconItem item) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(Theme.rounded(this,0x00000000,8));
        tile.setPadding(0, Theme.dp(this, 9), 0, Theme.dp(this, 7));
        tile.setFocusable(true); tile.setClickable(true); tile.setLongClickable(true);
        int s = Theme.dp(this, 52);
        if (item.icon != null) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(item.icon);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tile.addView(iv, new LinearLayout.LayoutParams(s, s));
        } else {
            FrameLayout box = new FrameLayout(this);
            box.setLayoutParams(new FrameLayout.LayoutParams(s, s));
            box.setBackground(Theme.rounded(this, item.color == 0 ? Theme.BLUE : item.color, 14));
            GlyphView g = new GlyphView(this);
            g.glyph(item.glyph).tint(Color.WHITE);
            box.addView(g, new FrameLayout.LayoutParams(s, s));
            tile.addView(box);
        }
        TextView t = Theme.text(this, item.label, 10, Theme.text(this), 0);
        t.setSingleLine(false); t.setMaxLines(2); t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Theme.dp(this, 7);
        t.setLayoutParams(tp);
        tile.addView(t);
        tile.setOnClickListener(item.click);
        tile.setOnLongClickListener(v -> { showDesktopMenu(item); return true; });
        tile.setOnFocusChangeListener((v, f) -> {
            tile.setBackground(Theme.rounded(this, f?(Theme.isDark(this)?0x33FFFFFF:0x220067C0):0x00000000, 8));
            tile.animate().scaleX(f ? 1.07f : 1f).scaleY(f ? 1.07f : 1f).setDuration(130).start();
        });
        return tile;
    }

    private void showDesktopMenu(IconItem item) {
        java.util.ArrayList<String> opts = new java.util.ArrayList<>();
        opts.add("Open");
        opts.add("Move left"); opts.add("Move right");
        if (item.icon != null) { opts.add("Pin to taskbar / Unpin"); opts.add("Remove from desktop"); opts.add("App info"); }
        opts.add("Refresh"); opts.add("Personalize"); opts.add("Display settings");
        new android.app.AlertDialog.Builder(this).setTitle(item.label).setItems(opts.toArray(new String[0]), (d,w)->{
            String c = opts.get(w);
            if (c.equals("Open")) item.click.onClick(null);
            else if (c.equals("Move left")) moveDesktopItem(item.key, -1);
            else if (c.equals("Move right")) moveDesktopItem(item.key, 1);
            else if (c.startsWith("Pin")) { AppDiscovery.AppInfo app=findAppByLabel(item.label); if(app!=null) showAppMenu(app); }
            else if (c.equals("Remove from desktop")) { java.util.List<String> ds=prefs.desktopShortcuts(); ds.remove(item.key); prefs.desktopShortcuts(ds); rebuildDesktop(); }
            else if (c.equals("App info")) { AppDiscovery.AppInfo app=findAppByLabel(item.label); if(app!=null){ try{ Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS); i.setData(android.net.Uri.parse("package:"+app.pkg)); startActivity(i);}catch(Exception e){toast("Unable to open app info");} } }
            else if (c.equals("Refresh")) rebuildDesktop();
            else if (c.equals("Personalize")) openSettings();
            else if (c.equals("Display settings")) { try{ startActivity(new Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)); }catch(Exception e){ openSettings(); } }
        }).show();
    }

    private void moveDesktopItem(String key, int dir) {
        java.util.List<String> ds = prefs.desktopShortcuts();
        int i = ds.indexOf(key); if (i < 0) return;
        int j = i + dir; if (j < 0 || j >= ds.size()) return;
        java.util.Collections.swap(ds, i, j); prefs.desktopShortcuts(ds); rebuildDesktop();
    }


    private android.graphics.drawable.Drawable resolveSystemIcon(String... pkgs) {
        for (String pkg : pkgs) {
            try { return getPackageManager().getApplicationIcon(pkg); } catch (Exception ignored) {}
            AppDiscovery.AppInfo a = AppDiscovery.find(this, pkg);
            if (a != null && a.icon != null) return a.icon;
        }
        return null;
    }
    private AppDiscovery.AppInfo findAppByLabel(String label){ for(AppDiscovery.AppInfo a:apps) if(a.label.equals(label)) return a; return null; }
    private void rebuildDesktop() {
        // rebuild desktop icons in place
        for (int i=0;i<root.getChildCount();i++) {
            View v = root.getChildAt(i);
            if (v instanceof FrameLayout && v != windowLayer && v != panelLayer) { /* wallpaper - leave */ }
        }
        // simplest safe rebuild
        try { recreate(); } catch (Exception ignored) { refreshApps(); }
    }

    private View buildTaskbar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL); bar.setGravity(Gravity.CENTER);
        bar.setBackground(Theme.rounded(this, Theme.isDark(this)?0xCC1E232B:0xE6FFFFFF, 18)); bar.setBackgroundTintList(null);
        bar.setElevation(Theme.dp(this, 16));
        bar.setPadding(Theme.dp(this,10), Theme.dp(this,4), Theme.dp(this,10), Theme.dp(this,4));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, Theme.dp(this, 56));
        lp.gravity = (prefs.taskbarPos()==1?Gravity.TOP:Gravity.BOTTOM) | Gravity.CENTER_HORIZONTAL;
        lp.bottomMargin = Theme.dp(this, 8); lp.topMargin = Theme.dp(this,8);
        bar.setLayoutParams(lp);

        bar.addView(taskButton(GlyphView.START, v -> toggle(startMenu), Theme.text(this)));
        bar.addView(taskButton(GlyphView.SEARCH, v -> openSearchApp(), Theme.text2(this)));
        taskbarPinned = new LinearLayout(this); taskbarPinned.setOrientation(LinearLayout.HORIZONTAL); taskbarPinned.setGravity(Gravity.CENTER);
        bar.addView(taskbarPinned);
        ensureDefaultPins();
        refreshTaskbar();
        return bar;
    }

    private void ensureDefaultPins() {
        java.util.Set<String> p = prefs.pinned();
        if (p.isEmpty()) {
            // defaults: YouTube, App Store placeholder (Play Store/settings), Files, Search handled separately
            String[] defaults = {"com.android.vending","com.android.tv.settings","com.google.android.youtube.tv"};
            for (String d : defaults) { if (AppDiscovery.find(this,d)!=null) p.add(d); }
            prefs.pinned(p);
        }
    }

    private View separator() {
        View s = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(1, Theme.dp(this, 26));
        lp.leftMargin = Theme.dp(this, 6);
        lp.rightMargin = Theme.dp(this, 6);
        s.setLayoutParams(lp);
        s.setBackgroundColor(Theme.stroke(this));
        return s;
    }

    private View taskButton(int glyph, View.OnClickListener l, int color) {
        FrameLayout b = new FrameLayout(this);
        int s = Theme.dp(this, 42);
        b.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        if (glyph == GlyphView.START) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(R.drawable.rayos_app_icon);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int p = Theme.dp(this, 6);
            iv.setPadding(p,p,p,p);
            b.addView(iv, new FrameLayout.LayoutParams(s, s));
        } else {
            GlyphView g = new GlyphView(this);
            g.glyph(glyph).tint(color);
            b.addView(g, new FrameLayout.LayoutParams(s, s));
        }
        b.setBackground(Theme.rounded(this,0x00000000,10));
        b.setFocusable(true); b.setClickable(true);
        b.setOnClickListener(l);
        b.setOnFocusChangeListener((v, f) -> { v.setBackground(Theme.rounded(this,f?(Theme.isDark(this)?0x33FFFFFF:0x22000000):0x00000000,10)); v.animate().scaleX(f?1.06f:1f).scaleY(f?1.06f:1f).setDuration(100).start(); });
        return b;
    }

    public void refreshTaskbar() {
        if (taskbarPinned == null) return;
        taskbarPinned.removeAllViews();
        java.util.Set<String> running = runningPackages();
        java.util.LinkedHashSet<String> shown = new java.util.LinkedHashSet<>(prefs.pinned());
        // add running package apps not pinned
        for (AppDiscovery.AppInfo a : apps) if (running.contains(a.pkg)) shown.add(a.pkg);
        for (String pkg : shown) {
            AppDiscovery.AppInfo app = AppDiscovery.find(this, pkg);
            if (app == null) continue;
            boolean isPinned = prefs.pinned().contains(pkg);
            boolean isRunning = running.contains(pkg);
            LinearLayout wrap = new LinearLayout(this); wrap.setOrientation(LinearLayout.VERTICAL); wrap.setGravity(Gravity.CENTER);
            FrameLayout b = new FrameLayout(this); int s = Theme.dp(this, 40); b.setLayoutParams(new LinearLayout.LayoutParams(s,s));
            b.setBackground(Theme.rounded(this,isPinned?0x22FFFFFF:0x18FFFFFF,12));
            ImageView iv = new ImageView(this); iv.setImageDrawable(app.icon); int p=Theme.dp(this,6); iv.setPadding(p,p,p,p);
            b.addView(iv, new FrameLayout.LayoutParams(-1,-1));
            b.setFocusable(true); b.setClickable(true);
            b.setOnClickListener(v -> launchApp(app));
            b.setOnLongClickListener(v -> { showAppMenu(app); return true; });
            b.setOnFocusChangeListener((v,f)->{ b.setBackground(Theme.rounded(this,f?0x44FFFFFF:(isPinned?0x22FFFFFF:0x18FFFFFF),12)); v.animate().scaleX(f?1.08f:1f).scaleY(f?1.08f:1f).setDuration(120).start(); });
            wrap.addView(b);
            View dot = new View(this); int dw = isRunning?Theme.dp(this,14):Theme.dp(this,4);
            LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(dw,Theme.dp(this,3)); dlp.topMargin=Theme.dp(this,4);
            dot.setLayoutParams(dlp); dot.setBackground(Theme.rounded(this, isRunning?Theme.WIN_BLUE:Theme.text3(this),2));
            wrap.addView(dot);
            LinearLayout.LayoutParams wlp=new LinearLayout.LayoutParams(-2,-2); wlp.rightMargin=Theme.dp(this,4); wrap.setLayoutParams(wlp);
            taskbarPinned.addView(wrap);
        }
        // running/minimized internal windows
        java.util.ArrayList<AppWindow> allWins = new java.util.ArrayList<>(windows);
        for (AppWindow mw : minimized) if (!allWins.contains(mw)) allWins.add(mw);
        if (!allWins.isEmpty()) {
            View sep = separator(); taskbarPinned.addView(sep);
            for (AppWindow w : allWins) {
                boolean isMin = minimized.contains(w);
                TextView t = Theme.text(this, (isMin?"▢ ":"") + w.title(), 10, Theme.text2(this), 0);
                t.setBackground(Theme.rounded(this, isMin?(Theme.isDark(this)?0x44FFFFFF:0x22000000):(Theme.isDark(this)?0x332A3342:0x11000000), 8));
                t.setPadding(Theme.dp(this,10),Theme.dp(this,7),Theme.dp(this,10),Theme.dp(this,7));
                t.setFocusable(true); t.setClickable(true);
                t.setOnClickListener(v->{ if(minimized.contains(w)){ minimized.remove(w); w.restore(); } w.focus(); refreshTaskbar(); });
                t.setOnLongClickListener(v->{ minimized.remove(w); w.close(); refreshTaskbar(); return true; });
                t.setOnFocusChangeListener((v,f)->t.setBackground(Theme.rounded(this, f?Theme.WIN_BLUE:(isMin?(Theme.isDark(this)?0x44FFFFFF:0x22000000):(Theme.isDark(this)?0x332A3342:0x11000000)),8)));
                LinearLayout.LayoutParams lp2=new LinearLayout.LayoutParams(-2,-2); lp2.rightMargin=Theme.dp(this,4); t.setLayoutParams(lp2);
                taskbarPinned.addView(t);
            }
        }
    }


    private java.util.Set<String> runningPackages() {
        java.util.Set<String> out = new java.util.HashSet<>();
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            for (android.app.ActivityManager.RunningAppProcessInfo p : am.getRunningAppProcesses()) {
                if (p.pkgList != null) for (String pkg : p.pkgList) out.add(pkg);
            }
        } catch (Exception ignored) {}
        return out;
    }

    private void showAppMenu(AppDiscovery.AppInfo app) {
        java.util.ArrayList<String> pinList = new java.util.ArrayList<>(prefs.pinned());
        boolean pinned = pinList.contains(app.pkg);
        java.util.ArrayList<String> opts = new java.util.ArrayList<>();
        opts.add(pinned?"Unpin from taskbar":"Pin to taskbar");
        if (pinned) { opts.add("Move left"); opts.add("Move right"); }
        opts.add("Open"); opts.add("App info");
        new android.app.AlertDialog.Builder(this).setTitle(app.label).setItems(opts.toArray(new String[0]), (d,w)->{
            String choice = opts.get(w);
            if (choice.startsWith("Pin")) { pinList.add(app.pkg); prefs.pinned(new java.util.LinkedHashSet<>(pinList)); refreshTaskbar(); SoundFx.play(this,"confirm"); }
            else if (choice.startsWith("Unpin")) { pinList.remove(app.pkg); prefs.pinned(new java.util.LinkedHashSet<>(pinList)); refreshTaskbar(); SoundFx.play(this,"confirm"); }
            else if (choice.equals("Move left")) { int i=pinList.indexOf(app.pkg); if(i>0){ java.util.Collections.swap(pinList,i,i-1); prefs.pinned(new java.util.LinkedHashSet<>(pinList)); refreshTaskbar(); } }
            else if (choice.equals("Move right")) { int i=pinList.indexOf(app.pkg); if(i>=0 && i<pinList.size()-1){ java.util.Collections.swap(pinList,i,i+1); prefs.pinned(new java.util.LinkedHashSet<>(pinList)); refreshTaskbar(); } }
            else if (choice.equals("Open")) launchApp(app);
            else if (choice.equals("App info")) { try{ Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS); i.setData(android.net.Uri.parse("package:"+app.pkg)); startActivity(i);}catch(Exception e){toast("Unable to open app info");} }
        }).show();
    }

    private FrameLayout buildStartMenu() {
        FrameLayout dim = dim();
        int pw = Math.min(Theme.dp(this, 940), getResources().getDisplayMetrics().widthPixels - 50);
        int ph = Math.min(Theme.dp(this, 590), getResources().getDisplayMetrics().heightPixels - 110);
        LinearLayout sheet = sheet(pw, ph, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, Theme.dp(this, 76));
        sheet.setBackground(Theme.rounded(this, Theme.isDark(this)?0xF2222833:0xF7F3F3F3, 16));
        sheet.setPadding(Theme.dp(this,22),Theme.dp(this,20),Theme.dp(this,22),Theme.dp(this,16));

        TextView searchBtn = Theme.text(this, "Search apps, settings, files", 12, Theme.text3(this), 0);
        searchBtn.setTextColor(Theme.text3(this)); searchBtn.setBackground(Theme.rounded(this,Theme.isDark(this)?0xCC232B38:0xFFFFFFFF,18)); searchBtn.setPadding(Theme.dp(this,16),Theme.dp(this,12),Theme.dp(this,16),Theme.dp(this,12));
        searchBtn.setFocusable(true); searchBtn.setOnClickListener(v->{ closeAllPanels(); openSearchApp(); });
        searchBtn.setOnFocusChangeListener((v,f)->v.setBackground(Theme.rounded(this,f?(Theme.isDark(this)?0xFF2F3949:0xFFE5E5E5):(Theme.isDark(this)?0xCC232B38:0xFFFFFFFF),18)));
        sheet.addView(searchBtn);

        LinearLayout cols = new LinearLayout(this); cols.setOrientation(LinearLayout.HORIZONTAL);
        cols.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));

        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL); left.setLayoutParams(new LinearLayout.LayoutParams(0,-1,1.25f));
        LinearLayout pinHead = new LinearLayout(this); pinHead.setOrientation(LinearLayout.HORIZONTAL); pinHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView pinnedT = Theme.text(this, "Pinned", 13, Theme.text(this), Typeface.BOLD); pinnedT.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f)); pinHead.addView(pinnedT);
        TextView allBtn = Theme.text(this, "All apps >", 10, Theme.text2(this), Typeface.BOLD); allBtn.setBackground(Theme.rounded(this,Theme.isDark(this)?0x332A3342:0xFFE5E5E5,10)); allBtn.setPadding(Theme.dp(this,10),Theme.dp(this,6),Theme.dp(this,10),Theme.dp(this,6));
        pinHead.addView(allBtn); left.addView(pinHead);

        ScrollView pinSv = new ScrollView(this); pinSv.setLayoutParams(new LinearLayout.LayoutParams(-1,Theme.dp(this,250)));
        GridLayout grid = new GridLayout(this); grid.setColumnCount(6);
        java.util.Set<String> pinned = prefs.pinned();
        for (AppDiscovery.AppInfo app : apps) {
            if (pinned.isEmpty() || pinned.contains(app.pkg) || "File Explorer".equals(app.label) || "Settings".equals(app.label)) {
                if (grid.getChildCount() >= 12) break;
                grid.addView(startApp(app.label, app.icon, () -> launchApp(app)));
            }
        }
        if (grid.getChildCount()==0) { grid.addView(startApp("File Explorer", GlyphView.FOLDER, Theme.YELLOW, this::openFileExplorer)); grid.addView(startApp("Settings", GlyphView.GEAR, Theme.BLUE, this::openSettings)); }
        pinSv.addView(grid); left.addView(pinSv);

        TextView recT = Theme.text(this, "Recommended", 13, Theme.text(this), Typeface.BOLD); LinearLayout.LayoutParams recLp=new LinearLayout.LayoutParams(-2,-2); recLp.topMargin=Theme.dp(this,8); recT.setLayoutParams(recLp); left.addView(recT);
        LinearLayout rec = new LinearLayout(this); rec.setOrientation(LinearLayout.VERTICAL);
        for (String pkg : prefs.recent()) { AppDiscovery.AppInfo app = AppDiscovery.find(this, pkg); if (app!=null) rec.addView(resultRow(app.label, app.icon, GlyphView.APPS, Theme.BLUE, ()->{ closeAllPanels(); launchApp(app);})); if(rec.getChildCount()>=4) break; }
        if (rec.getChildCount()==0) rec.addView(Theme.text(this, "Recent apps will appear here.", 11, Theme.text3(this), 0));
        left.addView(rec);
        cols.addView(left);

        View div=new View(this); LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(1,-1); dlp.leftMargin=Theme.dp(this,14); dlp.rightMargin=Theme.dp(this,14); div.setLayoutParams(dlp); div.setBackgroundColor(Theme.stroke(this)); cols.addView(div);

        LinearLayout right = new LinearLayout(this); right.setOrientation(LinearLayout.VERTICAL); right.setLayoutParams(new LinearLayout.LayoutParams(0,-1,0.95f));
        TextView notifT = Theme.text(this, "Notifications", 13, Theme.text(this), Typeface.BOLD); right.addView(notifT);
        LinearLayout notifWrap = new LinearLayout(this); notifWrap.setOrientation(LinearLayout.VERTICAL); notifWrap.setBackground(Theme.rounded(this,Theme.isDark(this)?0xFF232B38:0xFFFFFFFF,12));
        notifWrap.setPadding(Theme.dp(this,8),Theme.dp(this,8),Theme.dp(this,8),Theme.dp(this,8));
        LinearLayout.LayoutParams nwp=new LinearLayout.LayoutParams(-1,Theme.dp(this,90)); nwp.bottomMargin=Theme.dp(this,8); notifWrap.setLayoutParams(nwp);
        if (notifications.isEmpty()) notifWrap.addView(Theme.text(this,"No new notifications",10,Theme.text3(this),0));
        else for (int ni=0; ni<Math.min(2,notifications.size()); ni++) { TextView nt=Theme.text(this,notifications.get(ni),10,Theme.text2(this),0); nt.setSingleLine(false); nt.setMaxLines(2); notifWrap.addView(nt); }
        right.addView(notifWrap);
        TextView newsT = Theme.text(this, "News", 13, Theme.text(this), Typeface.BOLD); right.addView(newsT);
        NewsPanelView newsPanel = new NewsPanelView(this); LinearLayout.LayoutParams npLp=new LinearLayout.LayoutParams(-1,Theme.dp(this,150)); npLp.bottomMargin=Theme.dp(this,8); newsPanel.setLayoutParams(npLp); right.addView(newsPanel);
        right.addView(Theme.text(this, "All apps", 13, Theme.text(this), Typeface.BOLD));
        ScrollView sv = new ScrollView(this); sv.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout all = new LinearLayout(this); all.setOrientation(LinearLayout.VERTICAL);
        String lastLetter = "";
        for (AppDiscovery.AppInfo app : apps) {
            String l = app.label.isEmpty()?"#":app.label.substring(0,1).toUpperCase();
            if (!Character.isLetter(l.charAt(0))) l = "#";
            if (!l.equals(lastLetter)) { lastLetter=l; TextView hdr=Theme.text(this,l,12,Theme.text3(this),Typeface.BOLD); LinearLayout.LayoutParams hlp=new LinearLayout.LayoutParams(-2,-2); hlp.topMargin=Theme.dp(this,8); hlp.bottomMargin=Theme.dp(this,4); hdr.setLayoutParams(hlp); all.addView(hdr); }
            View row = resultRow(app.label, app.icon, GlyphView.APPS, Theme.BLUE, ()->{ closeAllPanels(); launchApp(app);});
            row.setOnLongClickListener(v->{ showAppMenu(app); return true; });
            all.addView(row);
        }
        sv.addView(all); right.addView(sv);
        allBtn.setOnClickListener(v-> sv.requestFocus());
        cols.addView(right); sheet.addView(cols);

        LinearLayout foot = new LinearLayout(this); foot.setOrientation(LinearLayout.HORIZONTAL); foot.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams flp=new LinearLayout.LayoutParams(-1,-2); flp.topMargin=Theme.dp(this,10); foot.setLayoutParams(flp);
        ImageView user = new ImageView(this); user.setImageResource(R.drawable.rayos_app_icon); foot.addView(user,new LinearLayout.LayoutParams(Theme.dp(this,28),Theme.dp(this,28)));
        TextView un = Theme.text(this, "Sneezer Ray\nDeveloped by Sneezer Ray", 10, Theme.text2(this), 0); un.setSingleLine(false); un.setMaxLines(2); un.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f)); foot.addView(un);
        TextView pwr = Theme.text(this, "Power", 11, Theme.TXT, Typeface.BOLD); pwr.setBackground(Theme.rounded(this,0xFF3A2020,12)); pwr.setPadding(Theme.dp(this,14),Theme.dp(this,9),Theme.dp(this,14),Theme.dp(this,9));
        pwr.setFocusable(true); pwr.setOnClickListener(v->showPowerMenu()); pwr.setOnFocusChangeListener((v,f)->v.setBackground(Theme.rounded(this,f?0xFF5A3030:0xFF3A2020,12))); foot.addView(pwr);
        sheet.addView(foot);
        dim.addView(sheet);
        return dim;
    }

    private View startApp(String label, android.graphics.drawable.Drawable icon, Runnable r) {
        return startApp(label, icon, null, 0, r);
    }
    private View startApp(String label, Integer glyph, int color, Runnable r) {
        return startApp(label, null, glyph, color, r);
    }
    private View startApp(String label, android.graphics.drawable.Drawable icon,
                          Integer glyph, int color, Runnable r) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = Theme.dp(this, 92); lp.height = Theme.dp(this, 86);
        item.setLayoutParams(lp);
        FrameLayout box = new FrameLayout(this);
        int s = Theme.dp(this, 40);
        box.setLayoutParams(new FrameLayout.LayoutParams(s, s));
        if (icon != null) {
            box.setBackground(Theme.rounded(this, Theme.isDark(this)?0xFF383838:0xFFEAEAEA, 10));
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(icon);
            box.addView(iv, new FrameLayout.LayoutParams(s, s));
        } else {
            box.setBackground(Theme.rounded(this, color, 14));
            GlyphView g = new GlyphView(this);
            g.glyph(glyph).tint(Color.WHITE);
            box.addView(g, new FrameLayout.LayoutParams(s, s));
        }
        item.addView(box);
        TextView t = Theme.text(this, label, 10, Theme.text2(this), 0);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Theme.dp(this, 6);
        t.setLayoutParams(tp);
        item.addView(t);
        item.setOnClickListener(v -> { closeAllPanels(); r.run(); });
        item.setOnFocusChangeListener((v, f) -> item.animate().scaleX(f ? 1.1f : 1f)
                .scaleY(f ? 1.1f : 1f).setDuration(120).start());
        return item;
    }

    private View recentCard(AppDiscovery.AppInfo app) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setBackground(Theme.rounded(this, 0xFF232733, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Theme.dp(this, 150), LinearLayout.LayoutParams.MATCH_PARENT);
        lp.rightMargin = Theme.dp(this, 8);
        c.setLayoutParams(lp);
        ImageView iv = new ImageView(this);
        int s = Theme.dp(this, 24);
        iv.setImageDrawable(app.icon);
        c.addView(iv, new LinearLayout.LayoutParams(s, s));
        c.addView(Theme.text(this, app.label, 9, Theme.TXT2, 0));
        c.setOnClickListener(v -> { closeAllPanels(); launchApp(app); });
        return c;
    }

    private FrameLayout buildNotificationCenter() {
        FrameLayout dim = dim();
        LinearLayout sheet = sideSheet();
        TextView h = Theme.text(this, "Notification center", 16, Theme.text(this), Typeface.BOLD);
        sheet.addView(h);
        sheet.addView(dateBox());
        weather = Theme.text(this, weatherText(), 12, Theme.text2(this), 0);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wp.topMargin = Theme.dp(this, 6);
        weather.setLayoutParams(wp);
        sheet.addView(weather);
        sheet.addView(quickTileGrid());
        sheet.addView(quickSlider("Volume", volumePercent(), GlyphView.VOLUME));
        sheet.addView(quickSlider("Wi-Fi", wifiStrength(), GlyphView.WIFI));
        TextView nh = Theme.text(this, "Recent notifications", 12, Theme.text2(this), Typeface.BOLD);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        np.topMargin = Theme.dp(this, 14);
        nh.setLayoutParams(np);
        sheet.addView(nh);
        notifList = new LinearLayout(this);
        notifList.setOrientation(LinearLayout.VERTICAL);
        ScrollView sc = new ScrollView(this);
        sc.addView(notifList, new ScrollView.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        sc.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        sheet.addView(sc);
        renderNotifications();
        sheet.addView(smallAction("Clear notifications", v -> clearNotifications()));
        dim.addView(sheet);
        return dim;
    }

    private View dateBox() {
        TextView t = Theme.text(this, "", 12, Theme.TXT2, 0);
        t.setTag("panelclock");
        return t;
    }

    private FrameLayout buildQuickSettings() {
        FrameLayout dim = dim();
        LinearLayout sheet = sideSheet();
        sheet.setBackground(Theme.rounded(this,Theme.isDark(this)?0xF22B2F36:0xF2FFFFFF,20));
        sheet.addView(Theme.text(this, "Quick settings", 16, Theme.text(this), Typeface.BOLD));
        sheet.addView(quickTileGrid());
        sheet.addView(quickSlider("Volume", volumePercent(), GlyphView.VOLUME));
        sheet.addView(quickSlider("Brightness", prefs.wallpaperBrightness(), GlyphView.BRIGHT));
        sheet.addView(smallAction("All settings", v -> openSettings()));
        dim.addView(sheet);
        return dim;
    }

    private LinearLayout sideSheet() {
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(Theme.rounded(this, Theme.isDark(this)?0xF22C2C2C:0xF2FFFFFF, 8)); sheet.setPadding(Theme.dp(this,20),Theme.dp(this,18),Theme.dp(this,20),Theme.dp(this,18));
        sheet.setElevation(Theme.dp(this, 26));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Theme.dp(this, 360),
                LinearLayout.LayoutParams.MATCH_PARENT);
        lp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        sheet.setLayoutParams(lp);
        sheet.setPadding(Theme.dp(this, 20), Theme.dp(this, 22), Theme.dp(this, 20),
                Theme.dp(this, 86));
        return sheet;
    }

    private View quickTileGrid() {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        grid.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        String[] names = {"Wi-Fi","Bluetooth","Airplane","Battery saver","Focus","Accessibility","Volume","Brightness"};
        int[] glyphs = {GlyphView.WIFI,GlyphView.BLUETOOTH,GlyphView.SIGNAL,GlyphView.BATTERY,GlyphView.NOTIF,GlyphView.USER,GlyphView.VOLUME,GlyphView.BRIGHT};
        for (int i=0;i<names.length;i++) {
            LinearLayout tile = new LinearLayout(this); tile.setOrientation(LinearLayout.VERTICAL); tile.setGravity(Gravity.CENTER);
            tile.setBackground(Theme.rounded(this,Theme.isDark(this)?0xFF383838:0xFFF3F3F3,10)); tile.setFocusable(true); tile.setClickable(true);
            GridLayout.LayoutParams tp=new GridLayout.LayoutParams(); tp.width=Theme.dp(this,96); tp.height=Theme.dp(this,74); tp.setMargins(0,0,Theme.dp(this,8),Theme.dp(this,8)); tile.setLayoutParams(tp);
            GlyphView g=new GlyphView(this); g.glyph(glyphs[i]).tint(Theme.text(this)); int gs=Theme.dp(this,22); g.setLayoutParams(new LinearLayout.LayoutParams(gs,gs)); tile.addView(g);
            TextView t=Theme.text(this,names[i],9,Theme.text2(this),0); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2); lp.topMargin=Theme.dp(this,6); t.setLayoutParams(lp); tile.addView(t);
            final int idx=i;
            tile.setOnClickListener(v -> {
                if(idx==0) try{ startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)); }catch(Exception e){toast("Unavailable");}
                else if(idx==1) try{ startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)); }catch(Exception e){toast("Unavailable");}
                else if(idx==2) try{ startActivity(new Intent(android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS)); }catch(Exception e){toast("Unavailable");}
                else if(idx==3) try{ startActivity(new Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS)); }catch(Exception e){toast("Unavailable");}
                else if(idx==4) toggle(notifPanel);
                else if(idx==5) try{ startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)); }catch(Exception e){toast("Unavailable");}
                else if(idx==6) showHud(GlyphView.VOLUME, volumePercent());
                else if(idx==7) try{ startActivity(new Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)); }catch(Exception e){toast("Unavailable");}
            });
            tile.setOnFocusChangeListener((v,f)->tile.setBackground(Theme.rounded(this,f?(Theme.isDark(this)?0xFF4A4A4A:0xFFE5E5E5):(Theme.isDark(this)?0xFF383838:0xFFF3F3F3),10)));
            grid.addView(tile);
        }
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gp.topMargin = Theme.dp(this, 14);
        grid.setLayoutParams(gp);
        return grid;
    }

    private View quickSlider(String name, int value, int glyph) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackground(Theme.rounded(this, Theme.isDark(this)?0xFF1C2029:0xFFF3F3F3, 16));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.bottomMargin = Theme.dp(this, 8);
        row.setLayoutParams(rp);
        row.setPadding(Theme.dp(this, 14), Theme.dp(this, 10), Theme.dp(this, 14), Theme.dp(this, 10));
        row.addView(Theme.text(this, name + "   " + value + "%", 12, Theme.text(this), 0));
        LinearLayout bar = new LinearLayout(this);
        bar.setBackground(Theme.rounded(this, Theme.isDark(this)?0xFF2A2F39:0xFFD9D9D9, 8));
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Theme.dp(this, 8)));
        View fill = new View(this);
        fill.setBackground(Theme.rgb(this, 8));
        bar.addView(fill, new LinearLayout.LayoutParams(
                Math.round(Theme.dp(this, 280) * value / 100f), LinearLayout.LayoutParams.MATCH_PARENT));
        row.addView(bar);
        row.setOnClickListener(v -> showHud(glyph, value));
        return row;
    }

    private View smallAction(String text, View.OnClickListener l) {
        TextView t = Theme.text(this, text, 11, Theme.TXT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Theme.rounded(this, Theme.WIN_BLUE, 6));
        t.setPadding(Theme.dp(this, 14), Theme.dp(this, 8), Theme.dp(this, 14), Theme.dp(this, 8));
        t.setOnClickListener(l);
        return t;
    }

    private FrameLayout buildSearch() {
        FrameLayout dim = dim();
        int pw = Math.min(Theme.dp(this, 640), getResources().getDisplayMetrics().widthPixels - 80);
        LinearLayout sheet = sheet(pw, LinearLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL, Theme.dp(this, 60));
        sheet.addView(Theme.text(this, "Search", 18, Theme.text(this), Typeface.BOLD));
        android.widget.EditText et = new android.widget.EditText(this);
        et.setHint("Search apps, inputs and settings");
        et.setHintTextColor(Theme.text3(this));
        et.setTextColor(Theme.text(this));
        et.setSingleLine(true);
        et.setBackground(Theme.rounded(this, Theme.isDark(this)?0xFF232733:0xFFFFFFFF, 18));
        et.setPadding(Theme.dp(this, 14), Theme.dp(this, 10), Theme.dp(this, 14), Theme.dp(this, 10));
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ep.topMargin = Theme.dp(this, 12);
        et.setLayoutParams(ep);
        sheet.addView(et);
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = Theme.dp(this, 10);
        results.setLayoutParams(rp);
        sheet.addView(results);
        et.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int d) { searchResults(results, s.toString()); }
            public void afterTextChanged(android.text.Editable s) {}
        });
        searchResults(results, "");
        dim.addView(sheet);
        return dim;
    }

    private void searchResults(LinearLayout results, String q) {
        results.removeAllViews();
        String query = q.toLowerCase().trim();
        for (AppDiscovery.AppInfo app : apps) {
            if (app.label.toLowerCase().contains(query)) {
                results.addView(resultRow(app.label, app.icon, GlyphView.GRID, Theme.BLUE,
                        () -> { closeAllPanels(); launchApp(app); }));
            }
        }
        for (String s : new String[]{"Personalization", "Taskbar", "Applications", "About"}) {
            if (s.toLowerCase().contains(query)) {
                results.addView(resultRow(s, null, GlyphView.GEAR, Theme.WIN_BLUE,
                        () -> { closeAllPanels(); openSettings(); }));
            }
        }
    }

    private View resultRow(String label, android.graphics.drawable.Drawable icon,
                           int glyph, int color, Runnable r) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Theme.rounded(this, Theme.isDark(this)?0xFF383838:0xFFF3F3F3, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dp(this, 6);
        row.setLayoutParams(lp);
        row.setPadding(Theme.dp(this, 12), Theme.dp(this, 9), Theme.dp(this, 12), Theme.dp(this, 9));
        if (icon != null) {
            ImageView iv = new ImageView(this);
            int s = Theme.dp(this, 24);
            iv.setImageDrawable(icon);
            row.addView(iv, new LinearLayout.LayoutParams(s, s));
        } else {
            GlyphView g = new GlyphView(this);
            g.glyph(glyph).tint(color);
            int s = Theme.dp(this, 24);
            row.addView(g, new LinearLayout.LayoutParams(s, s));
        }
        TextView t = Theme.text(this, label, 12, Theme.TXT, 0);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = Theme.dp(this, 12);
        t.setLayoutParams(tp);
        row.addView(t);
        row.setFocusable(true);
        row.setOnClickListener(v -> r.run());
        row.setOnFocusChangeListener((v,f)->row.setBackground(Theme.rounded(this, f?(Theme.isDark(this)?0xFF4A4A4A:0xFFE5E5E5):(Theme.isDark(this)?0xFF383838:0xFFF3F3F3), 8))); 
        return row;
    }

    private View switchCard(String label, android.graphics.drawable.Drawable icon, Runnable r) {
        return switchCard(label, icon, null, 0, r);
    }
    private View switchCard(String label, Integer glyph, int color, Runnable r) {
        return switchCard(label, null, glyph, color, r);
    }
    private View switchCard(String label, android.graphics.drawable.Drawable icon,
                            Integer glyph, int color, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setBackground(Theme.rounded(this, 0xFF232733, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Theme.dp(this, 130), Theme.dp(this, 120));
        lp.rightMargin = Theme.dp(this, 8);
        c.setLayoutParams(lp);
        if (icon != null) {
            ImageView iv = new ImageView(this);
            int s = Theme.dp(this, 34);
            iv.setImageDrawable(icon);
            c.addView(iv, new LinearLayout.LayoutParams(s, s));
        } else {
            GlyphView g = new GlyphView(this);
            g.glyph(glyph).tint(color);
            int s = Theme.dp(this, 34);
            c.addView(g, new LinearLayout.LayoutParams(s, s));
        }
        TextView t = Theme.text(this, label, 10, Theme.text2(this), 0);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Theme.dp(this, 8);
        t.setLayoutParams(tp);
        c.addView(t);
        c.setOnClickListener(v -> r.run());
        return c;
    }

    private FrameLayout dim() {
        FrameLayout d = new FrameLayout(this);
        d.setBackgroundColor(0x33000000);
        d.setOnClickListener(v -> closeAllPanels());
        return d;
    }

    private LinearLayout sheet(int w, int h, int gravity, int margin) {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.VERTICAL);
        s.setBackgroundResource(R.drawable.glass_sheet);
        s.setElevation(Theme.dp(this, 28));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h);
        lp.gravity = gravity;
        lp.bottomMargin = margin; lp.topMargin = margin;
        s.setLayoutParams(lp);
        int p = Theme.dp(this, 20);
        s.setPadding(p, p, p, p);
        return s;
    }

    private View infoChip(String label, String value, int color) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(Theme.rounded(this, 0xFF232733, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(this, 8);
        chip.setLayoutParams(lp);
        chip.setPadding(Theme.dp(this, 12), Theme.dp(this, 6), Theme.dp(this, 12), Theme.dp(this, 6));
        View dot = new View(this);
        int d = Theme.dp(this, 7);
        dot.setBackground(Theme.rounded(this, color, 4));
        chip.addView(dot, new LinearLayout.LayoutParams(d, d));
        TextView t = Theme.text(this, label + ": " + value, 11, Theme.TXT2, 0);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = Theme.dp(this, 8);
        chip.addView(t, tp);
        return chip;
    }

    private TextView actionBtn(String text, int color, View.OnClickListener l) {
        TextView b = Theme.text(this, text, 12, Theme.TXT, Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Theme.rounded(this, color, 20));
        b.setPadding(Theme.dp(this, 16), Theme.dp(this, 10), Theme.dp(this, 16), Theme.dp(this, 10));
        b.setOnClickListener(l);
        return b;
    }

    public boolean launchApp(AppDiscovery.AppInfo app) {
        boolean ok = AppDiscovery.launch(this, app);
        if (ok) {
            prefs.addRecent(app.pkg);
            toast("Launched " + app.label + " · use Android Recents to return");
        } else toast("Could not launch " + app.label);
        return ok;
    }

    public void openFileExplorer() {
        closeAllPanels();
        AppWindow win = new AppWindow(this, this, "File Explorer", GlyphView.FOLDER, Theme.YELLOW);
        win.setContent(new FileExplorerApp(this, this).build());
        int w = Math.min(Theme.dp(this, 980), getResources().getDisplayMetrics().widthPixels - 60);
        int h = Math.min(Theme.dp(this, 620), getResources().getDisplayMetrics().heightPixels - 120);
        win.show(w, h); windows.add(win); refreshTaskbar();
    }

    public void openBrowser(String url) {
        closeAllPanels();
        AppWindow win = new AppWindow(this, this, "Browser", GlyphView.SEARCH, Theme.BLUE);
        win.setContent(new BrowserApp(this, url).build());
        int w = Math.min(Theme.dp(this, 1020), getResources().getDisplayMetrics().widthPixels - 40);
        int h = Math.min(Theme.dp(this, 660), getResources().getDisplayMetrics().heightPixels - 90);
        win.show(w, h); windows.add(win); refreshTaskbar();
    }

    public void openSearchApp() {
        closeAllPanels();
        AppWindow win = new AppWindow(this, this, "Search", GlyphView.SEARCH, Theme.BLUE);
        win.setContent(new SearchMiniApp(this, this).build());
        int w = Math.min(Theme.dp(this, 980), getResources().getDisplayMetrics().widthPixels - 60);
        int h = Math.min(Theme.dp(this, 620), getResources().getDisplayMetrics().heightPixels - 100);
        win.show(w, h); windows.add(win); refreshTaskbar();
    }

    public void openSettings() { openSettings(0); }
    private SetupServer webSetupServer;
    public void showWebSetup() {
        if (webSetupServer == null) webSetupServer = new SetupServer(this, prefs, this::onWebSetupApplied);
        if (!webSetupServer.isRunning()) webSetupServer.start();
        String url = "http://" + SetupServer.localIp() + ":8765";
        toast("Web setup: " + url);
        closeAllPanels();
        AppWindow win = new AppWindow(this, this, "Web Setup", GlyphView.GEAR, Theme.WIN_BLUE);
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(Theme.dp(this,20),Theme.dp(this,20),Theme.dp(this,20),Theme.dp(this,20));
        l.setBackgroundColor(Theme.bg(this));
        TextView h = Theme.text(this, "Local web setup", 22, Theme.text(this), Typeface.BOLD); l.addView(h);
        TextView sub = Theme.text(this, "Open this address on a phone or PC on the same network to change all Ray OS Desktop settings.", 12, Theme.text3(this), 0); sub.setSingleLine(false); sub.setMaxLines(3);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2); slp.topMargin=Theme.dp(this,8); slp.bottomMargin=Theme.dp(this,16); sub.setLayoutParams(slp); l.addView(sub);
        TextView u = Theme.text(this, url, 18, Theme.WIN_BLUE, Typeface.BOLD); u.setSingleLine(false); l.addView(u);
        ImageView qr = new ImageView(this); qr.setImageBitmap(QrUtil.make(url, Theme.dp(this,220)));
        LinearLayout.LayoutParams qlp=new LinearLayout.LayoutParams(Theme.dp(this,220),Theme.dp(this,220)); qlp.topMargin=Theme.dp(this,16); qr.setLayoutParams(qlp); l.addView(qr);
        win.setContent(l);
        int w = Math.min(Theme.dp(this, 560), getResources().getDisplayMetrics().widthPixels - 80);
        int hh = Math.min(Theme.dp(this, 460), getResources().getDisplayMetrics().heightPixels - 120);
        win.show(w, hh); windows.add(win); refreshTaskbar();
    }
    public void openSettings(int page) {
        closeAllPanels();
        AppWindow win = new AppWindow(this, this, "Settings", GlyphView.GEAR, Theme.BLUE);
        win.setContent(new SettingsApp(this, this, page).build());
        int w = Math.min(Theme.dp(this, 980), getResources().getDisplayMetrics().widthPixels - 40);
        int h = Math.min(Theme.dp(this, 640), getResources().getDisplayMetrics().heightPixels - 100);
        win.show(w, h);
        windows.add(win);
        refreshTaskbar();
    }

    private void toggle(FrameLayout panel) {
        boolean show = panel.getVisibility() != View.VISIBLE;
        closeAllPanels();
        if (show) {
            panel.setVisibility(View.VISIBLE);
            panel.setAlpha(0f);
            panel.animate().alpha(1f).setDuration(200).start();
            View sheet = panel.getChildAt(panel.getChildCount() - 1);
            sheet.setScaleX(0.94f); sheet.setScaleY(0.94f);
            sheet.animate().scaleX(1f).scaleY(1f).setDuration(230)
                    .setInterpolator(new DecelerateInterpolator(1.4f)).start();
            if (panel == notifPanel) {
                View c = findViewByTag(panel, "panelclock");
                if (c instanceof TextView) ((TextView) c).setText(longDate());
            }
        }
    }

    private View findViewByTag(View v, String tag) {
        if (tag.equals(v.getTag())) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findViewByTag(g.getChildAt(i), tag);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void closeAllPanels() {
        for (FrameLayout p : new FrameLayout[]{startMenu, notifPanel, quickPanel,
                searchPanel}) {
            if (p != null) p.setVisibility(View.GONE);
        }
    }

    private boolean closeTop() {
        if (startMenu.getVisibility() == View.VISIBLE || notifPanel.getVisibility() == View.VISIBLE
                || quickPanel.getVisibility() == View.VISIBLE || searchPanel.getVisibility() == View.VISIBLE) {
            closeAllPanels(); return true;
        }
        if (!windows.isEmpty()) {
            AppWindow w = windows.remove(windows.size() - 1);
            w.close(); refreshTaskbar(); return true;
        }
        return false;
    }

    @Override public void onBackPressed() {
        if (!closeTop()) super.onBackPressed();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshApps();
        refreshWeatherFromNetwork();
        SoundFx.init(this);
        applyImmersive();
    }
    @Override protected void onDestroy() { try{ unregisterReceiver(pkgReceiver);}catch(Exception ignored){} try{ if(webSetupServer!=null) webSetupServer.stop(); }catch(Exception ignored){} handler.removeCallbacks(wallpaperRotate); super.onDestroy(); }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersive();
    }
    @Override public void onUserInteraction(){ super.onUserInteraction(); resetIdleTimer(); if(screensaver!=null && screensaver.getVisibility()==View.VISIBLE) hideScreensaver(); }
    private void resetIdleTimer(){ handler.removeCallbacks(idleSaver); if(prefs.getBool("screensaver_enabled",true)) handler.postDelayed(idleSaver, prefs.getInt("screensaver_minutes",2)*60_000L); }
    private void showScreensaver(){ if(screensaver==null){ screensaver=new ScreensaverView(this); root.addView(screensaver,new FrameLayout.LayoutParams(-1,-1)); } screensaver.start(); screensaver.setVisibility(View.VISIBLE); screensaver.bringToFront(); }
    private void hideScreensaver(){ if(screensaver!=null){ screensaver.stop(); screensaver.setVisibility(View.GONE); } }

    private void applyImmersive() {
        try {
            View decor = getWindow().getDecorView();
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN);
        } catch (Exception ignored) {}
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_ESCAPE) {
            closeTop(); return true;
        }
        return super.dispatchKeyEvent(e);
    }

    public void addWindow(View v, FrameLayout.LayoutParams lp) { windowLayer.addView(v, lp); }
    public void removeWindow(View v) { windowLayer.removeView(v); windows.removeIf(wobj -> wobj.getCard()==v); minimized.removeIf(wobj -> wobj.getCard()==v); refreshTaskbar(); }
    public void onWindowMinimized(AppWindow w) {
        if (!minimized.contains(w)) minimized.add(w);
        toast("Window minimized");
    }
    public void showHud(int glyph, int value) { hud.show(glyph, value); }
    public void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    public void applyWallpaper() { wallpaper.apply(prefs.wallpaper(), prefs.wallpaperBrightness()); }
    public void startDynamicWallpaper() { dynamicWallpaperEnabled=true; handler.removeCallbacks(wallpaperRotate); fetchDynamicWallpaper(); handler.postDelayed(wallpaperRotate, 60_000); }
    public void stopDynamicWallpaper() { dynamicWallpaperEnabled=false; handler.removeCallbacks(wallpaperRotate); applyWallpaper(); }
    private void fetchDynamicWallpaper() {
        WallpaperService.fetchRandom((bmp, source) -> {
            if (!dynamicWallpaperEnabled) return;
            if (bmp != null) { wallpaper.setDynamicBitmap(bmp); }
            else { applyWallpaper(); }
        });
    }
    public void onWizardComplete() { closeAllPanels(); refreshApps(); SoundFx.play(this, "success"); toast("Ray OS Desktop ready"); }
    public void onWebSetupApplied() { runOnUiThread(() -> { applyWallpaper(); refreshWeatherFromNetwork(); refreshClock(); toast("Settings updated from web setup"); recreate(); }); }

    public void refreshApps() {
        apps = AppDiscovery.all(this);
        if (taskbarPinned != null) refreshTaskbar();
    }

    public void showPowerMenu() {
        closeAllPanels();
        String[] opts = {"Sleep", "Restart", "Shut down", "Return to TV launcher", "Cancel"};
        new android.app.AlertDialog.Builder(this)
                .setTitle("Power")
                .setItems(opts, (d, w) -> {
                    try {
                        if (w == 0) {
                            try { startActivity(new Intent("android.intent.action.ACTION_REQUEST_SLEEP")); }
                            catch (Exception e) { startActivity(new Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)); }
                        } else if (w == 1) {
                            try { java.lang.Process p = Runtime.getRuntime().exec(new String[]{"su","-c","reboot"}); p.waitFor(); }
                            catch (Exception e) { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); toast("Restart requires system support; opened settings."); }
                        } else if (w == 2) {
                            try { Intent i = new Intent("android.intent.action.ACTION_REQUEST_SHUTDOWN"); i.putExtra("android.intent.extra.KEY_CONFIRM", true); startActivity(i); }
                            catch (Exception e) { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); toast("Shut down requires system support; opened settings."); }
                        } else if (w == 3) {
                            Intent i = new Intent(Intent.ACTION_MAIN); i.addCategory(Intent.CATEGORY_HOME); i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i);
                        }
                    } catch (Exception e) { toast("Power action unavailable: " + e.getMessage()); }
                }).show();
    }

    public void refreshClock() { tickClock(); }
    public void refreshWeather() {
        if (weather != null) weather.setText(weatherText());
    }
    public void clearNotifications() {
        notifications.clear(); renderNotifications();
    }
    public void showWizard() {
        if (findViewByTag(root, "wizard") == null) {
            Wizard w = new Wizard(this, this, prefs);
            w.setTag("wizard");
            root.addView(w, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
    }

    public void showLegalDoc(String name) {
        closeAllPanels();
        AppWindow win = new AppWindow(this, this, name, GlyphView.INFO, Theme.BLUE);
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(this, 16); body.setPadding(pad,pad,pad,pad);
        TextView h = Theme.text(this, name, 18, Theme.TXT, Typeface.BOLD); body.addView(h);
        TextView t = Theme.text(this, LegalDocs.get(name), 12, Theme.TXT2, 0);
        t.setSingleLine(false); t.setMaxLines(500);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.topMargin=Theme.dp(this,10); t.setLayoutParams(lp);
        body.addView(t);
        TextView credit = Theme.text(this, "Developed by Sneezer Ray", 11, Theme.TXT3, 0);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1,-2); clp.topMargin=Theme.dp(this,16); credit.setLayoutParams(clp); body.addView(credit);
        sv.addView(body);
        win.setContent(sv);
        int w = Math.min(Theme.dp(this, 860), getResources().getDisplayMetrics().widthPixels - 80);
        int h2 = Math.min(Theme.dp(this, 560), getResources().getDisplayMetrics().heightPixels - 120);
        win.show(w, h2); windows.add(win);
    }

    private void renderNotifications() {
        if (notifList == null) return;
        notifList.removeAllViews();
        for (String n : notifications) notifList.addView(notifCard(n));
    }

    private View notifCard(String text) {
        LinearLayout n = new LinearLayout(this);
        n.setOrientation(LinearLayout.HORIZONTAL);
        n.setGravity(Gravity.CENTER_VERTICAL);
        n.setBackground(Theme.rounded(this, Theme.isDark(this)?0xFF383838:0xFFF3F3F3, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dp(this, 6);
        n.setLayoutParams(lp);
        n.setPadding(Theme.dp(this, 12), Theme.dp(this, 10), Theme.dp(this, 12), Theme.dp(this, 10));
        View dot = new View(this);
        int d = Theme.dp(this, 8);
        dot.setBackground(Theme.rounded(this, Theme.WIN_BLUE, 4));
        n.addView(dot, new LinearLayout.LayoutParams(d, d));
        TextView t = Theme.text(this, text, 11, Theme.text(this), 0);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        n.addView(t);
        return n;
    }

    private void tickClock() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int min = cal.get(java.util.Calendar.MINUTE);
        if (clock != null) clock.setText(prefs.clock24()
                ? String.format("%02d:%02d", hour, min)
                : String.format("%02d:%02d %s", hour % 12 == 0 ? 12 : hour % 12, min,
                        hour < 12 ? "AM" : "PM"));
        if (date != null) {
            date.setText(prefs.showDate() ? longDate() : "");
        }
        View c = findViewByTag(panelLayer, "panelclock");
        if (c instanceof TextView) ((TextView) c).setText(longDate() + " · " + weatherText());
        if (weather != null) weather.setText(weatherText());
    }

    private String longDate() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        return new java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault())
                .format(cal.getTime());
    }

    private String weatherText() {
        String city = prefs.weatherCity();
        String cond = prefs.weatherCondition();
        return (cond.isEmpty()?"Conditions":cond) + " " + prefs.weatherTemp() + "°C" + (city.isEmpty()?"":" · " + city);
    }

    private void refreshWeatherFromNetwork() {
        if (!prefs.weatherAuto()) { refreshWeather(); return; }
        WeatherService.fetch(prefs.weatherCity(), (ok, city, temp, cond) -> {
            if (ok) { prefs.weatherCity(city); prefs.weatherTemp(temp); prefs.weatherCondition(cond); }
            refreshWeather();
        });
    }

    private int wifiStrength() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm == null || wm.getConnectionInfo() == null) return 0;
            return WifiManager.calculateSignalLevel(wm.getConnectionInfo().getRssi(), 100);
        } catch (Exception e) { return 0; }
    }

    private int volumePercent() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            return Math.round(am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100f / max);
        } catch (Exception e) { return 40; }
    }
}
