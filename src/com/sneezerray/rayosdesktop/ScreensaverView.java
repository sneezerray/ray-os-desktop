package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

public class ScreensaverView extends FrameLayout {
    private final ImageView img;
    private final TextView caption;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { @Override public void run() { load(); h.postDelayed(this, 30000); } };
    public ScreensaverView(Context c) {
        super(c); setBackgroundColor(0xFF000000); setClickable(true); setFocusable(true);
        img = new ImageView(c); img.setScaleType(ImageView.ScaleType.FIT_CENTER); addView(img, new LayoutParams(-1,-1));
        caption = Theme.text(c, "Ray OS Screensaver • Wikimedia Commons", 14, 0xFFFFFFFF, 0); caption.setBackgroundColor(0x66000000); caption.setPadding(Theme.dp(c,16),Theme.dp(c,10),Theme.dp(c,16),Theme.dp(c,10));
        LayoutParams clp=new LayoutParams(-2,-2); clp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; clp.bottomMargin=Theme.dp(c,30); addView(caption,clp);
        setOnClickListener(v->setVisibility(GONE));
    }
    public void start(){ setVisibility(VISIBLE); h.removeCallbacks(tick); load(); h.postDelayed(tick,30000); }
    public void stop(){ h.removeCallbacks(tick); }
    private void load(){
        WallpaperService.fetchRandom((bmp, src) -> { if(bmp!=null){ img.setImageBitmap(bmp); caption.setText("Ray OS Screensaver • " + src); } });
    }
}
