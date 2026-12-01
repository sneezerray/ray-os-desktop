package com.sneezerray.rayosdesktop;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WallpaperService {
    public interface Callback { void onWallpaper(Bitmap bmp, String source); }
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Random RNG = new Random();
    private static final String[] WIKI_CATEGORIES = {
            "Category:Featured_pictures_on_Wikimedia_Commons",
            "Category:Featured_pictures_of_landscapes",
            "Category:Featured_pictures_of_nature",
            "Category:Featured_pictures_of_astronomy",
            "Category:Featured_pictures_of_animals",
            "Category:Featured_pictures_of_architecture"
    };

    public static void fetchRandom(Callback cb) {
        EXEC.execute(() -> {
            Bitmap bmp = null; String source = "";
            try {
                if (RNG.nextBoolean()) { bmp = fetchBing(); source = "Bing Wallpaper"; }
                if (bmp == null) { bmp = fetchWikimedia(); source = "Wikimedia Commons"; }
                if (bmp == null) { bmp = fetchBing(); source = "Bing Wallpaper"; }
            } catch (Exception ignored) {}
            Bitmap fBmp = bmp; String fSource = source;
            MAIN.post(() -> cb.onWallpaper(fBmp, fSource));
        });
    }

    private static Bitmap fetchBing() {
        try {
            int idx = RNG.nextInt(8);
            String api = "https://www.bing.com/HPImageArchive.aspx?format=js&idx=" + idx + "&n=1&mkt=en-US";
            JSONObject root = new JSONObject(readText(api));
            JSONArray images = root.optJSONArray("images");
            if (images == null || images.length() == 0) return null;
            String path = images.getJSONObject(0).optString("url");
            if (path == null || path.isEmpty()) return null;
            String full = path.startsWith("http") ? path : "https://www.bing.com" + path;
            return readBitmap(full);
        } catch (Exception e) { return null; }
    }

    private static Bitmap fetchWikimedia() {
        try {
            String cat = WIKI_CATEGORIES[RNG.nextInt(WIKI_CATEGORIES.length)];
            String api = "https://commons.wikimedia.org/w/api.php?action=query&generator=categorymembers&gcmtitle="
                    + java.net.URLEncoder.encode(cat, "UTF-8")
                    + "&gcmtype=file&gcmlimit=20&prop=imageinfo&iiprop=url|mime&iiurlwidth=1920&format=json&origin=*";
            JSONObject root = new JSONObject(readText(api));
            JSONObject pages = root.optJSONObject("query") != null ? root.getJSONObject("query").optJSONObject("pages") : null;
            if (pages == null) return null;
            List<String> urls = new ArrayList<>();
            JSONArray names = pages.names();
            if (names == null) return null;
            for (int i = 0; i < names.length(); i++) {
                JSONObject p = pages.optJSONObject(names.getString(i));
                JSONArray infos = p != null ? p.optJSONArray("imageinfo") : null;
                if (infos == null || infos.length() == 0) continue;
                JSONObject info = infos.getJSONObject(0);
                String mime = info.optString("mime", "");
                if (!mime.startsWith("image/")) continue;
                String u = info.optString("thumburl", info.optString("url", ""));
                if (!u.isEmpty()) urls.add(u);
            }
            if (urls.isEmpty()) return null;
            return readBitmap(urls.get(RNG.nextInt(urls.size())));
        } catch (Exception e) { return null; }
    }

    private static String readText(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", "RayOSDesktop/1.0 (sneezerray@gmail.com)");
        c.setRequestProperty("Accept", "application/json,*/*");
        InputStream is = c.getInputStream();
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096]; int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        is.close(); c.disconnect();
        return bos.toString("UTF-8");
    }

    private static Bitmap readBitmap(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(15000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "RayOSDesktop/1.0 (sneezerray@gmail.com)");
        InputStream is = c.getInputStream();
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        Bitmap b = BitmapFactory.decodeStream(is, null, opts);
        is.close(); c.disconnect();
        return b;
    }
}
