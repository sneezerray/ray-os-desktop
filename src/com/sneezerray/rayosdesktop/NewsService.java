package com.sneezerray.rayosdesktop;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class NewsService {
    public interface Callback { void onLoaded(List<NewsItem> items); }
    public interface ImageCallback { void onImage(Bitmap bmp); }

    private static final ExecutorService EXEC = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> IMG_CACHE = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap v) { return v.getByteCount(); }
    };
    private static List<NewsItem> CACHE = new ArrayList<>();
    private static long lastFetch = 0;

    private static final String[][] FEEDS = {
            {"BBC World", "http://feeds.bbci.co.uk/news/world/rss.xml"},
            {"BBC Top", "http://feeds.bbci.co.uk/news/rss.xml"},
            {"NPR News", "https://feeds.npr.org/1001/rss.xml"},
            {"Al Jazeera", "https://www.aljazeera.com/xml/rss/all.xml"},
            {"DW", "https://rss.dw.com/rdf/rss-en-all"},
            {"France 24", "https://www.france24.com/en/rss"},
            {"Guardian World", "https://www.theguardian.com/world/rss"},
            {"NYT World", "https://rss.nytimes.com/services/xml/rss/nyt/World.xml"},
            {"UN News", "https://news.un.org/feed/subscribe/en/news/all/rss.xml"},
            {"Sky News", "https://feeds.skynews.com/feeds/rss/world.xml"},
            {"ABC Australia", "https://www.abc.net.au/news/feed/51120/rss.xml"},
            {"Global News", "https://globalnews.ca/world/feed/"},
            {"Euronews", "https://www.euronews.com/rss?level=theme&name=news"},
            {"Japan Times", "https://www.japantimes.co.jp/feed/"},
            {"TOI World", "https://timesofindia.indiatimes.com/rssfeeds/296589292.cms"},
            {"SCMP", "https://www.scmp.com/rss/91/feed"},
            {"CBC World", "https://www.cbc.ca/webfeed/rss/rss-world"},
            {"The Hindu", "https://www.thehindu.com/news/international/feeder/default.rss"},
            {"Africa News", "https://www.africanews.com/feed/"},
            {"Deutsche Welle", "https://rss.dw.com/xml/rss-en-world"}
    };

    public interface ProgressiveCallback { void onPartial(List<NewsItem> items); void onComplete(List<NewsItem> items); }

    public static void fetch(Callback cb, boolean force) { fetchProgressive(new ProgressiveCallback(){ public void onPartial(List<NewsItem> items){} public void onComplete(List<NewsItem> items){ cb.onLoaded(items);} }, force); }

    public static void fetchProgressive(ProgressiveCallback cb, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && !CACHE.isEmpty() && now - lastFetch < 10 * 60 * 1000) {
            cb.onComplete(new ArrayList<>(CACHE));
            return;
        }
        EXEC.execute(() -> {
            List<NewsItem> all = Collections.synchronizedList(new ArrayList<NewsItem>());
            AtomicInteger done = new AtomicInteger(0);
            AtomicInteger sentPartial = new AtomicInteger(0);
            for (String[] f : FEEDS) {
                EXEC.execute(() -> {
                    try { all.addAll(parseFeed(f[0], f[1])); } catch (Exception ignored) {}
                    int d = done.incrementAndGet();
                    if (all.size() >= 6 && sentPartial.get() == 0 && sentPartial.compareAndSet(0,1)) {
                        List<NewsItem> partial = new ArrayList<>(all);
                        Collections.shuffle(partial);
                        MAIN.post(() -> cb.onPartial(partial.size()>20?new ArrayList<>(partial.subList(0,20)):partial));
                    }
                    if (d == FEEDS.length) {
                        List<NewsItem> merged = new ArrayList<>(all);
                        if (merged.isEmpty()) { MAIN.post(() -> cb.onComplete(new ArrayList<NewsItem>())); return; }
                        Collections.shuffle(merged);
                        List<NewsItem> trimmed = merged.size() > 50 ? merged.subList(0, 50) : merged;
                        CACHE = new ArrayList<>(trimmed);
                        lastFetch = System.currentTimeMillis();
                        MAIN.post(() -> cb.onComplete(new ArrayList<>(CACHE)));
                    }
                });
            }
        });
    }

    private static List<NewsItem> parseFeed(String source, String urlStr) throws Exception {
        List<NewsItem> out = new ArrayList<>();
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(6000); conn.setReadTimeout(8000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android TV; RayOSDesktop) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"); conn.setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml, */*");
        conn.setInstanceFollowRedirects(true);
        InputStream is = conn.getInputStream();
        XmlPullParserFactory fac = XmlPullParserFactory.newInstance();
        fac.setNamespaceAware(true);
        XmlPullParser xp = fac.newPullParser();
        xp.setInput(is, null);
        int ev = xp.getEventType();
        boolean inItem = false;
        String title="", link="", img="", date="";
        while (ev != XmlPullParser.END_DOCUMENT && out.size() < 4) {
            String name = xp.getName() == null ? "" : xp.getName().toLowerCase();
            if (ev == XmlPullParser.START_TAG) {
                if (name.equals("item") || name.equals("entry")) { inItem = true; title=link=img=date=""; }
                else if (inItem) {
                    if (name.equals("title")) title = safeNextText(xp);
                    else if (name.equals("link")) {
                        String href = xp.getAttributeValue(null, "href");
                        String t = safeNextText(xp);
                        if (href != null && !href.isEmpty()) link = href;
                        else if (!t.isEmpty()) link = t;
                    } else if (name.equals("pubdate") || name.equals("published") || name.equals("updated") || name.equals("date")) {
                        date = safeNextText(xp);
                    } else if (name.equals("thumbnail") || name.equals("content") || name.equals("enclosure")) {
                        String u = attrAny(xp, "url", "href", "src");
                        if (img.isEmpty() && u != null && looksLikeImage(u)) img = u;
                    } else if (name.equals("description") || name.equals("encoded") || name.equals("summary")) {
                        String desc = safeNextText(xp);
                        if (img.isEmpty()) img = extractImg(desc);
                    }
                } else if (name.equals("image")) {
                    // channel image - ignore
                }
            } else if (ev == XmlPullParser.END_TAG) {
                if (name.equals("item") || name.equals("entry")) {
                    inItem = false;
                    if (!title.isEmpty() && !link.isEmpty()) out.add(new NewsItem(title, link, img, source, date));
                }
            }
            ev = xp.next();
        }
        try { is.close(); } catch (Exception ignored) {}
        conn.disconnect();
        return out;
    }

    private static String safeNextText(XmlPullParser xp) {
        try { String t = xp.nextText(); return t == null ? "" : t.trim(); } catch (Exception e) { return ""; }
    }
    private static String attrAny(XmlPullParser xp, String... keys) {
        for (String k : keys) { String v = xp.getAttributeValue(null, k); if (v != null && !v.isEmpty()) return v; }
        for (int i=0; i<xp.getAttributeCount(); i++) {
            String n = xp.getAttributeName(i); if (n==null) continue; n=n.toLowerCase();
            for (String k : keys) if (n.equals(k)) return xp.getAttributeValue(i);
        }
        return null;
    }
    private static boolean looksLikeImage(String u) {
        String l = u.toLowerCase();
        return l.contains(".jpg") || l.contains(".jpeg") || l.contains(".png") || l.contains(".webp") || l.contains("image") || l.contains("/media/");
    }
    private static String extractImg(String html) {
        if (html == null) return "";
        int i = html.toLowerCase().indexOf("<img");
        if (i < 0) return "";
        int src = html.toLowerCase().indexOf("src", i);
        if (src < 0) return "";
        int q1 = html.indexOf('"', src); int q2 = html.indexOf('\'', src);
        int q = (q1 >= 0 && (q2 < 0 || q1 < q2)) ? q1 : q2;
        if (q < 0) return "";
        char qc = html.charAt(q);
        int end = html.indexOf(qc, q + 1);
        if (end < 0) return "";
        return html.substring(q + 1, end);
    }

    public static void loadImage(String url, ImageCallback cb) {
        if (url == null || url.isEmpty()) { cb.onImage(null); return; }
        Bitmap cached = IMG_CACHE.get(url);
        if (cached != null) { cb.onImage(cached); return; }
        EXEC.execute(() -> {
            Bitmap bmp = null;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(5000); conn.setReadTimeout(7000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android TV; RayOSDesktop) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"); conn.setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml, */*");
                conn.setInstanceFollowRedirects(true);
                InputStream is = conn.getInputStream();
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inPreferredConfig = Bitmap.Config.RGB_565;
                bmp = BitmapFactory.decodeStream(is, null, opts);
                try { is.close(); } catch (Exception ignored) {}
                conn.disconnect();
                if (bmp != null) IMG_CACHE.put(url, bmp);
            } catch (Exception ignored) {}
            Bitmap fBmp = bmp;
            MAIN.post(() -> cb.onImage(fBmp));
        });
    }
}
