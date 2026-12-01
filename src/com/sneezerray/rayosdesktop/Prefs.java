package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class Prefs {
    private static final String NAME = "rayosdesktop_prefs";
    public static final String LEGAL_VERSION = "1.0";
    private final SharedPreferences p;

    public Prefs(Context c) { p = c.getSharedPreferences(NAME, Context.MODE_PRIVATE); }

    public String get(String key, String def) { return p.getString(key, def); }
    public void put(String key, String v) { p.edit().putString(key, v).apply(); }
    public boolean getBool(String key, boolean def) { return p.getBoolean(key, def); }
    public void putBool(String key, boolean v) { p.edit().putBoolean(key, v).apply(); }
    public int getInt(String key, int def) { return p.getInt(key, def); }
    public void putInt(String key, int v) { p.edit().putInt(key, v).apply(); }
    public long getLong(String key, long def) { return p.getLong(key, def); }
    public void putLong(String key, long v) { p.edit().putLong(key, v).apply(); }

    public boolean isFirstRun() { return !getBool("wizard_done", false); }
    public void setFirstRunDone() { putBool("wizard_done", true); }

    public boolean legalAccepted() { return LEGAL_VERSION.equals(get("legal_version", "")); }
    public void acceptLegal() { put("legal_version", LEGAL_VERSION); putLong("legal_accepted_at", System.currentTimeMillis()); }
    public long legalAcceptedAt() { return getLong("legal_accepted_at", 0L); }

    public int wallpaper() { return getInt("wallpaper", 0); }
    public void wallpaper(int v) { putInt("wallpaper", v); }
    public int wallpaperBrightness() { return getInt("wallpaper_brightness", 78); }
    public void wallpaperBrightness(int v) { putInt("wallpaper_brightness", v); }
    public boolean reducedMotion() { return getBool("reduced_motion", false); }
    public void reducedMotion(boolean v) { putBool("reduced_motion", v); }
    public boolean transparency() { return getBool("transparency", true); }
    public void transparency(boolean v) { putBool("transparency", v); }

    public int theme() { return getInt("theme", 0); } // 0 dark, 1 light
    public void theme(int v) { putInt("theme", v); }
    public int accent() { return getInt("accent", 0); }
    public void accent(int v) { putInt("accent", v); }

    public boolean clock24() { return getBool("clock24", true); }
    public void clock24(boolean v) { putBool("clock24", v); }
    public boolean showDate() { return getBool("show_date", true); }
    public void showDate(boolean v) { putBool("show_date", v); }
    public int taskbarPos() { return getInt("taskbar_pos", 0); } // 0 bottom,1 top
    public void taskbarPos(int v) { putInt("taskbar_pos", v); }

    public boolean autoStart() { return getBool("autostart", false); }
    public void autoStart(boolean v) { putBool("autostart", v); }

    public String weatherCity() { return get("weather_city", "Nairobi"); }
    public void weatherCity(String v) { put("weather_city", v); }
    public int weatherTemp() { return getInt("weather_temp", 22); }
    public void weatherTemp(int v) { putInt("weather_temp", v); }
    public String weatherCondition() { return get("weather_condition", "Partly cloudy"); }
    public void weatherCondition(String v) { put("weather_condition", v); }
    public boolean weatherAuto() { return getBool("weather_auto", true); }
    public void weatherAuto(boolean v) { putBool("weather_auto", v); }

    public Set<String> pinned() {
        String s = get("pinned", "");
        Set<String> out = new LinkedHashSet<>();
        if (!s.isEmpty()) for (String x : s.split("\\|")) if (!x.isEmpty()) out.add(x);
        return out;
    }
    public void pinned(Set<String> v) { put("pinned", String.join("|", v)); }

    public java.util.List<String> desktopShortcuts() {
        String s = get("desktop_shortcuts", "");
        java.util.List<String> out = new java.util.ArrayList<>();
        if (!s.isEmpty()) for (String x : s.split("\\|")) if (!x.isEmpty() && !out.contains(x)) out.add(x);
        return out;
    }
    public void desktopShortcuts(java.util.List<String> v) { put("desktop_order", String.join("|", v)); }

    public List<String> recent() {
        String s = get("recent", "");
        List<String> out = new ArrayList<>();
        if (!s.isEmpty()) for (String x : s.split("\\|")) if (!x.isEmpty()) out.add(x);
        return out;
    }
    public void recent(List<String> v) {
        List<String> trim = new ArrayList<>(v);
        if (trim.size() > 12) trim = trim.subList(0, 12);
        put("recent", String.join("|", trim));
    }
    public void addRecent(String pkg) {
        List<String> r = recent(); r.remove(pkg); r.add(0, pkg); recent(r);
    }
}
