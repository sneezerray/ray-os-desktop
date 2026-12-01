package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AppDiscovery {
    public static final class AppInfo {
        public final String label, pkg, category;
        public final Drawable icon;
        public final Intent intent;
        AppInfo(String label, String pkg, Drawable icon, Intent intent) {
            this.label = label; this.pkg = pkg; this.icon = icon; this.intent = intent;
            this.category = categoryOf(pkg, label);
        }
        private static String categoryOf(String p, String l) {
            String x = (p + " " + l).toLowerCase();
            if (x.contains("youtube") || x.contains("netflix") || x.contains("spotify")
                    || x.contains("apple tv") || x.contains("orchard") || x.contains("sporty")
                    || x.contains("video") || x.contains("music")) return "Entertainment";
            if (x.contains("browser") || x.contains("chrome") || x.contains("web")) return "Web";
            if (x.contains("file") || x.contains("gallery") || x.contains("photo")) return "Files";
            if (x.contains("setting")) return "System";
            if (x.contains("launcher") || x.contains("tvos")) return "System";
            return "Other";
        }
    }

    private AppDiscovery() {}

    public static List<AppInfo> all(Context c) {
        PackageManager pm = c.getPackageManager();
        Set<String> seen = new HashSet<>();
        List<AppInfo> out = new ArrayList<>();
        for (String cat : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
                String pkg = ri.activityInfo.packageName;
                if (seen.contains(pkg)) continue;
                if (pkg.equals(c.getPackageName()) || pkg.equals("android")
                        || pkg.startsWith("com.android.internal")) continue;
                Intent launch = new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(pkg, ri.activityInfo.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    String label = ri.loadLabel(pm).toString();
                    Drawable icon = ri.loadIcon(pm);
                    seen.add(pkg);
                    out.add(new AppInfo(label, pkg, icon, launch));
                } catch (Exception ignored) {}
            }
        }
        out.sort((a, b) -> a.label.compareToIgnoreCase(b.label));
        return out;
    }

    public static AppInfo find(Context c, String pkg) {
        for (AppInfo a : all(c)) if (a.pkg.equals(pkg)) return a;
        return null;
    }

    public static boolean launch(Context c, AppInfo app) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(app.pkg);
            if (i == null) i = app.intent;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
