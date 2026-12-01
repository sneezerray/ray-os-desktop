package com.sneezerray.rayosdesktop;

import android.app.role.RoleManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;

public final class SystemAccess {
    private SystemAccess() {}

    public static boolean hasNotificationAccess(Context c) {
        String flat = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(flat)) return false;
        String me = new ComponentName(c, NotificationBridge.class).flattenToString();
        String meShort = c.getPackageName() + "/" + NotificationBridge.class.getName();
        return flat.contains(me) || flat.contains(meShort) || flat.contains(c.getPackageName());
    }

    public static boolean isDefaultHome(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = c.getSystemService(RoleManager.class);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && rm.isRoleHeld(RoleManager.ROLE_HOME)) return true;
            }
        } catch (Exception ignored) {}
        try {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            android.content.pm.ResolveInfo ri = c.getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
            return ri != null && ri.activityInfo != null && c.getPackageName().equals(ri.activityInfo.packageName);
        } catch (Exception ignored) {}
        return false;
    }

    public static boolean hasStorageRead(Context c) {
        if (Build.VERSION.SDK_INT >= 33) {
            return c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
                    || c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
                    || c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED;
        }
        return c.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    public static Intent homeRequestIntent(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = c.getSystemService(RoleManager.class);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    return rm.createRequestRoleIntent(RoleManager.ROLE_HOME);
                }
            }
        } catch (Exception ignored) {}
        try { return new Intent(Settings.ACTION_HOME_SETTINGS); } catch (Exception ignored) {}
        return new Intent(Settings.ACTION_SETTINGS);
    }

    public static Intent notificationAccessIntent() { return new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS); }
}
