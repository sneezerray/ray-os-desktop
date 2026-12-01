package com.sneezerray.rayosdesktop;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
import android.os.Build;

public class NotificationBridge extends NotificationListenerService {
    static NotificationBridge instance;
    static NotificationStore.Listener listener;

    public static void setListener(NotificationStore.Listener l) { listener = l; }
    public static NotificationBridge get() { return instance; }

    @Override public void onListenerConnected() { instance = this; pushSnapshot(); }
    @Override public void onListenerDisconnected() { instance = null; }
    @Override public void onNotificationPosted(StatusBarNotification sbn) { pushSnapshot(); }
    @Override public void onNotificationRemoved(StatusBarNotification sbn) { pushSnapshot(); }

    private void pushSnapshot() {
        if (listener == null) return;
        try {
            StatusBarNotification[] all = getActiveNotifications();
            java.util.List<NotificationStore.Item> items = new java.util.ArrayList<>();
            if (all != null) {
                for (StatusBarNotification sbn : all) {
                    Notification n = sbn.getNotification();
                    if (n == null) continue;
                    CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE);
                    CharSequence text = n.extras.getCharSequence(Notification.EXTRA_TEXT);
                    if (title == null && text == null) continue;
                    items.add(new NotificationStore.Item(sbn.getPackageName(),
                            title == null ? sbn.getPackageName() : title.toString(),
                            text == null ? "" : text.toString(),
                            sbn.getPostTime(), sbn.getKey()));
                }
            }
            listener.onChanged(items);
        } catch (Exception ignored) {}
    }

    public void dismissKey(String key) { try { cancelNotification(key); } catch (Exception ignored) {} }
    public void dismissAllSafe() { try { cancelAllNotifications(); } catch (Exception ignored) {} }
}
