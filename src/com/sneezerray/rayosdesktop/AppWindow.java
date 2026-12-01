package com.sneezerray.rayosdesktop;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AppWindow {
    private final Context c;
    private final DesktopActivity host;
    private final FrameLayout card;
    private final FrameLayout content;
    private final LinearLayout titleBar;
    private final TextView titleView;
    private int normalW, normalH;
    private float normalX, normalY;
    private boolean maximized;

    public AppWindow(Context c, DesktopActivity host, String title, int glyph, int glyphColor) {
        this.c = c; this.host = host;
        boolean dark = Theme.isDark(c);
        card = new FrameLayout(c);
        card.setBackground(Theme.rounded(c, dark?0xFF2C2C2C:0xFFFFFFFF, 8));
        card.setElevation(Theme.dp(c, 18));
        card.setClipToOutline(true);

        LinearLayout outer = new LinearLayout(c);
        outer.setOrientation(LinearLayout.VERTICAL);

        titleBar = new LinearLayout(c);
        titleBar.setOrientation(LinearLayout.HORIZONTAL);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        titleBar.setBackgroundColor(dark?0xFF202020:0xFFF3F3F3);
        titleBar.setPadding(Theme.dp(c,12), Theme.dp(c,6), Theme.dp(c,6), Theme.dp(c,6));

        GlyphView icon = new GlyphView(c); icon.glyph(glyph).tint(Theme.WIN_BLUE);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Theme.dp(c,18), Theme.dp(c,18));
        ip.rightMargin = Theme.dp(c,8); icon.setLayoutParams(ip); titleBar.addView(icon);

        titleView = Theme.text(c, title, 13, Theme.text(c), Typeface.NORMAL);
        titleView.setMaxLines(1);
        titleView.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
        titleBar.addView(titleView);

        titleBar.addView(caption("\u2013", false, v -> minimize()));
        titleBar.addView(caption("\u25A1", false, v -> toggleMaximize()));
        titleBar.addView(caption("\u2715", true, v -> close()));
        outer.addView(titleBar, new LinearLayout.LayoutParams(-1,-2));

        View divider = new View(c); divider.setBackgroundColor(Theme.stroke(c));
        outer.addView(divider, new LinearLayout.LayoutParams(-1, Theme.dp(c,1)));

        content = new FrameLayout(c);
        content.setBackgroundColor(dark?0xFF1C1C1C:0xFFFFFFFF);
        outer.addView(content, new LinearLayout.LayoutParams(-1,0,1f));
        card.addView(outer, new FrameLayout.LayoutParams(-1,-1));

        titleBar.setOnTouchListener(new DragListener());
        View grip = new View(c);
        int gs = Theme.dp(c,20);
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(gs,gs,Gravity.BOTTOM|Gravity.RIGHT);
        grip.setLayoutParams(gp); grip.setBackgroundColor(0x00000000);
        grip.setOnTouchListener(new ResizeListener());
        card.addView(grip);

        card.setAlpha(0f); card.setScaleX(0.96f); card.setScaleY(0.96f); card.setTranslationY(Theme.dp(c,12));
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
    }

    private View caption(String text, boolean close, View.OnClickListener l) {
        TextView b = Theme.text(c, text, 14, close?Theme.text(c):Theme.text(c), Typeface.NORMAL);
        b.setGravity(Gravity.CENTER);
        int s = Theme.dp(c,36); b.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(c,44), s));
        b.setFocusable(true); b.setClickable(true);
        b.setOnClickListener(l);
        b.setOnFocusChangeListener((v,f)->{
            if(close) b.setBackgroundColor(f?0xFFC42B1C:0x00000000);
            else b.setBackgroundColor(f?(Theme.isDark(c)?0x33FFFFFF:0x22000000):0x00000000);
            b.setTextColor(close&&f?0xFFFFFFFF:Theme.text(c));
        });
        b.setOnHoverListener((v,e)->{ b.setBackgroundColor(e.getAction()==android.view.MotionEvent.ACTION_HOVER_ENTER?(close?0xFFC42B1C:(Theme.isDark(c)?0x22FFFFFF:0x11000000)):0x00000000); return false; });
        return b;
    }

    public void setContent(View v) { content.removeAllViews(); content.addView(v, new FrameLayout.LayoutParams(-1,-1)); }
    public FrameLayout getCard() { return card; }
    public String title() { return titleView.getText().toString(); }

    public void show(int width, int height) {
        normalW = width; normalH = height;
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, height);
        lp.gravity = Gravity.CENTER;
        host.addWindow(card, lp);
    }

    public void focus() {
        card.bringToFront();
        card.animate().alpha(1f).setDuration(100).start();
    }

    public void toggleMaximize() {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) card.getLayoutParams();
        if (lp == null) return;
        View parent = (View) card.getParent();
        if (!maximized) {
            normalW = lp.width; normalH = lp.height; normalX = card.getX(); normalY = card.getY();
            lp.width = parent.getWidth() - Theme.dp(c, 16);
            lp.height = parent.getHeight() - Theme.dp(c, 80);
            lp.gravity = Gravity.TOP|Gravity.CENTER_HORIZONTAL;
            lp.topMargin = Theme.dp(c,8);
            card.setX(0); card.setY(0); maximized = true;
        } else {
            lp.width = normalW; lp.height = normalH; lp.gravity = Gravity.CENTER; lp.topMargin=0;
            card.setX(normalX); card.setY(normalY); maximized = false;
        }
        card.setLayoutParams(lp);
    }

    private class ResizeListener implements View.OnTouchListener {
        float sx, sy; int sw, sh;
        @Override public boolean onTouch(View v, MotionEvent e) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) card.getLayoutParams();
            if (lp == null || maximized) return false;
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN: sx = e.getRawX(); sy = e.getRawY(); sw = lp.width; sh = lp.height; return true;
                case MotionEvent.ACTION_MOVE:
                    lp.width = Math.max(Theme.dp(c, 360), sw + (int) (e.getRawX() - sx));
                    lp.height = Math.max(Theme.dp(c, 240), sh + (int) (e.getRawY() - sy));
                    card.setLayoutParams(lp); return true;
            }
            return false;
        }
    }

    public void close() {
        card.animate().alpha(0f).scaleX(0.96f).scaleY(0.96f).setDuration(120)
                .setListener(new AnimatorListenerAdapter() { @Override public void onAnimationEnd(Animator a) { host.removeWindow(card); } }).start();
    }

    public void minimize() {
        card.animate().alpha(0f).translationY(Theme.dp(c, 40)).setDuration(120)
                .setListener(new AnimatorListenerAdapter() { @Override public void onAnimationEnd(Animator a) { card.setVisibility(View.GONE); card.setTranslationY(0); host.onWindowMinimized(AppWindow.this); } }).start();
    }

    public void restore() {
        card.setVisibility(View.VISIBLE); card.setAlpha(0f); card.setTranslationY(Theme.dp(c,20));
        card.animate().alpha(1f).translationY(0f).setDuration(160).setInterpolator(new DecelerateInterpolator()).start();
    }

    private class DragListener implements View.OnTouchListener {
        float dx, dy;
        @Override public boolean onTouch(View v, MotionEvent e) {
            if (maximized) return false;
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN: dx = e.getRawX() - card.getX(); dy = e.getRawY() - card.getY(); card.bringToFront(); return true;
                case MotionEvent.ACTION_MOVE: card.setX(e.getRawX() - dx); card.setY(e.getRawY() - dy); return true;
            }
            return false;
        }
    }
}
