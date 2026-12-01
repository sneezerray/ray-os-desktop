package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import java.io.InputStream;

public class WallpaperView extends View {
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint dimPaint = new Paint();
    private Bitmap bitmap;
    private Bitmap dynamicBitmap;
    private int wallpaperId = -1;
    private int brightness = 78;
    private String lastError;

    public WallpaperView(Context c) { super(c); setWillNotDraw(false); }

    public void apply(int id, int brightnessPct) {
        this.brightness = Math.max(20, Math.min(100, brightnessPct));
        if (id >= 100) { wallpaperId = id; invalidate(); return; }
        if (bitmap == null || wallpaperId != id) {
            wallpaperId = id;
            loadBitmap(id);
        }
        invalidate();
    }

    public void setDynamicBitmap(Bitmap bmp) {
        if (dynamicBitmap != null && dynamicBitmap != bmp) dynamicBitmap.recycle();
        dynamicBitmap = bmp;
        wallpaperId = 100;
        invalidate();
    }

    private void loadBitmap(int id) {
        if (bitmap != null) { bitmap.recycle(); bitmap = null; }
        lastError = null;
        String name = "wallpapers/default_wallpaper.png";
        if (id == 1) name = "wallpapers/wallpaper_1.png";
        else if (id == 2) name = "wallpapers/wallpaper_2.png";
        else if (id == 3) name = "wallpapers/wallpaper_3.png";
        else if (id == 4) name = "wallpapers/wallpaper_4.png";
        try (InputStream is = getContext().getAssets().open(name)) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            bitmap = BitmapFactory.decodeStream(is, null, o);
        } catch (Exception e) {
            lastError = e.getMessage();
        }
    }

    public String getLastError() { return lastError; }

    @Override protected void onDraw(Canvas cv) {
        cv.drawColor(Color.parseColor("#101318"));
        int w = getWidth(), h = getHeight();
        Bitmap drawBmp = (wallpaperId >= 100 && dynamicBitmap != null) ? dynamicBitmap : bitmap;
        if (drawBmp != null && w > 0 && h > 0) {
            float scale = Math.max((float) w / drawBmp.getWidth(), (float) h / drawBmp.getHeight());
            int dw = Math.round(drawBmp.getWidth() * scale);
            int dh = Math.round(drawBmp.getHeight() * scale);
            int left = (w - dw) / 2;
            int top = (h - dh) / 2;
            cv.drawBitmap(drawBmp, null, new Rect(left, top, left + dw, top + dh), paint);
        }
        int alpha = (100 - brightness) * 180 / 100;
        dimPaint.setColor(Color.argb(alpha, 0, 0, 0));
        cv.drawRect(0, 0, w, h, dimPaint);
    }

    @Override protected void onDetachedFromWindow() {
        if (bitmap != null) { bitmap.recycle(); bitmap = null; }
        if (dynamicBitmap != null) { dynamicBitmap.recycle(); dynamicBitmap = null; }
        super.onDetachedFromWindow();
    }
}
