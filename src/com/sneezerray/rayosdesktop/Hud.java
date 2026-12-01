package com.sneezerray.rayosdesktop;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class Hud {
    private final Context c;
    private final DesktopActivity host;
    private final FrameLayout root;
    private final GlyphView glyph;
    private final TextView label;
    private final TextView value;
    private final LinearLayout bar;
    private final View fill;
    private final Handler handler = new Handler();
    private final Runnable hide = this::dismiss;

    public Hud(Context c, DesktopActivity host) {
        this.c = c;
        this.host = host;
        root = new FrameLayout(c);
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setBackgroundResource(R.drawable.glass_hud);
        panel.setElevation(Theme.dp(c, 20));
        panel.setPadding(Theme.dp(c, 18), Theme.dp(c, 14), Theme.dp(c, 18), Theme.dp(c, 14));

        glyph = new GlyphView(c);
        int gs = Theme.dp(c, 28);
        glyph.glyph(GlyphView.VOLUME).tint(Theme.TXT);
        glyph.setLayoutParams(new LinearLayout.LayoutParams(gs, gs));
        panel.addView(glyph);

        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        mp.leftMargin = Theme.dp(c, 14);
        mid.setLayoutParams(mp);
        label = Theme.text(c, "Volume", 12, Theme.TXT2, 0);
        mid.addView(label);
        bar = new LinearLayout(c);
        bar.setBackground(Theme.rounded(c, 0xFF2A2F39, 10));
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Theme.dp(c, 10)));
        fill = new View(c);
        fill.setBackground(Theme.rgb(c, 10));
        bar.addView(fill, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = Theme.dp(c, 8);
        mid.addView(bar, bp);
        panel.addView(mid);

        value = Theme.text(c, "0%", 13, Theme.TXT, Typeface.BOLD);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vp.leftMargin = Theme.dp(c, 14);
        value.setLayoutParams(vp);
        panel.addView(value);

        FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(
                Theme.dp(c, 340), FrameLayout.LayoutParams.WRAP_CONTENT);
        rp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        rp.topMargin = Theme.dp(c, 28);
        root.setLayoutParams(rp);
        root.addView(panel);
        root.setAlpha(0f);
        root.setTranslationY(Theme.dp(c, -30));
        root.setVisibility(View.GONE);
    }

    public View getView() { return root; }

    public void show(int glyphType, int v) {
        String name = "Volume";
        switch (glyphType) {
            case GlyphView.BRIGHT: name = "Brightness"; break;
            case GlyphView.SIGNAL: name = "Signal"; break;
            case GlyphView.WIFI: name = "Network"; break;
            case GlyphView.MUTE: name = "Muted"; v = 0; break;
            default: break;
        }
        glyph.glyph(glyphType).tint(glyphType == GlyphView.MUTE ? Theme.RED : Theme.TXT);
        label.setText(name);
        value.setText(v + "%");
        int max = Theme.dp(c, 244);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fill.getLayoutParams();
        lp.width = Math.max(0, Math.round(max * Math.min(100, Math.max(0, v)) / 100f));
        fill.setLayoutParams(lp);

        handler.removeCallbacks(hide);
        root.setVisibility(View.VISIBLE);
        root.animate().alpha(1f).translationY(0f).setDuration(220)
                .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        handler.postDelayed(hide, 2200);
    }

    public void dismiss() {
        root.animate().alpha(0f).translationY(Theme.dp(c, -24)).setDuration(200)
                .setListener(new AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(Animator a) { root.setVisibility(View.GONE); }
                }).start();
    }
}
