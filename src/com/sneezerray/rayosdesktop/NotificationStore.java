package com.sneezerray.rayosdesktop;
import java.util.*;
public final class NotificationStore {
    public static final class Item {
        public final String pkg, title, text, key; public final long time;
        public Item(String pkg, String title, String text, long time, String key){this.pkg=pkg;this.title=title;this.text=text;this.time=time;this.key=key;}
    }
    public interface Listener { void onChanged(List<Item> items); }
    private NotificationStore(){}
}
