package com.sneezerray.rayosdesktop;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;

import java.util.ArrayList;
import java.util.List;

public final class InputDiscovery {
    public static final class InputInfo {
        public final String name, id, kind, note;
        public final Intent handoff;
        public final boolean tunable;
        InputInfo(String name, String id, String kind, String note, Intent handoff, boolean tunable) {
            this.name = name; this.id = id; this.kind = kind; this.note = note;
            this.handoff = handoff; this.tunable = tunable;
        }
    }

    private InputDiscovery() {}

    public static List<InputInfo> detect(Context c) {
        List<InputInfo> out = new ArrayList<>();
        PackageManager pm = c.getPackageManager();

        try {
            TvInputManager tm = (TvInputManager) c.getSystemService(Context.TV_INPUT_SERVICE);
            if (tm != null) {
                for (TvInputInfo info : tm.getTvInputList()) {
                    String label;
                    try { label = info.loadLabel(c).toString(); }
                    catch (Exception e) { label = info.getId(); }
                    if (label == null || label.isEmpty()) label = info.getId();
                    out.add(new InputInfo(label, info.getId(), "Android TV input",
                            "Exposed by the Android TV Input framework", null, true));
                }
            }
        } catch (Throwable ignored) {}

        Intent selector = null;
        for (String[] cand : new String[][]{
                {"com.hisilicon.tvsetting", "com.hisilicon.tvsetting.main.QuickSourceActivity"},
                {"com.smart.tvsetting", "com.hisilicon.tvsetting.main.QuickSourceActivity"}}) {
            Intent i = new Intent().setClassName(cand[0], cand[1]);
            if (i.resolveActivity(pm) != null) { selector = i; break; }
        }
        if (selector == null) {
            Intent i = new Intent("com.hisilicon.action.PLAY_ATV");
            if (i.resolveActivity(pm) != null) selector = i;
        }
        if (selector == null) {
            ResolveInfo r = pm.resolveActivity(new Intent().setClassName(
                    "com.hisilicon.tvui", "com.hisilicon.tvui.MainActivity"), 0);
            if (r != null) selector = r.activityInfo != null
                    ? new Intent().setClassName(r.activityInfo.packageName, r.activityInfo.name) : null;
        }
        if (selector != null) {
            selector.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            out.add(new InputInfo("Firmware source selector", "firmware", "Firmware source control",
                    "HDMI / AV / VGA / TV sources are controlled by the TV firmware. "
                            + "Status and live previews are not exposed to third-party apps.",
                    selector, false));
        }
        if (out.isEmpty()) {
            out.add(new InputInfo("No TV inputs available", "none", "Unavailable",
                    "This device does not expose TV inputs through supported Android APIs.",
                    null, false));
        }
        return out;
    }

    public static boolean handoff(Context c, InputInfo in) {
        if (in.handoff == null) return false;
        try { c.startActivity(in.handoff); return true; }
        catch (Exception e) { return false; }
    }
}
