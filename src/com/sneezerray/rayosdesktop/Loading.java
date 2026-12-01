package com.sneezerray.rayosdesktop;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Loading {
    private Loading() {}

    public static View shimmerBar(Context c, int w, int h) {
        return new ShimmerBar(c, w, h);
    }

    public static class ShimmerBar extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase;
        private final int w, h;
        public ShimmerBar(Context c, int w, int h) {
            super(c);
            this.w = Theme.dp(c, w);
            this.h = Theme.dp(c, h);
            ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
            a.setDuration(1200);
            a.setRepeatCount(ValueAnimator.INFINITE);
            a.setInterpolator(new LinearInterpolator());
            a.addUpdateListener(v -> { phase = (float) v.getAnimatedValue(); invalidate(); });
            a.start();
        }
        @Override protected void onMeasure(int a, int b) {
            setMeasuredDimension(w, h);
        }
        @Override protected void onDraw(Canvas cv) {
            int x = (int) (phase * getWidth() * 2 - getWidth());
            LinearGradient g = new LinearGradient(x, 0, x + getWidth(), 0,
                    new int[]{0xFF232733, 0xFF3B4252, 0xFF232733},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            p.setShader(g);
            cv.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), getHeight() / 2f, getHeight() / 2f, p);
        }
    }

    public static class RgbSpinner extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float angle;
        public RgbSpinner(Context c, int size) {
            super(c);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Theme.dp(c, 4));
            p.setStrokeCap(Paint.Cap.ROUND);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(Theme.dp(c, 4));
            track.setColor(0x22FFFFFF);
            ValueAnimator a = ValueAnimator.ofFloat(0, 360);
            a.setDuration(900);
            a.setRepeatCount(ValueAnimator.INFINITE);
            a.setInterpolator(new LinearInterpolator());
            a.addUpdateListener(v -> { angle = (float) v.getAnimatedValue(); invalidate(); });
            a.start();
            int s = Theme.dp(c, size);
            setLayoutParams(new LinearLayout.LayoutParams(s, s));
        }
        @Override protected void onDraw(Canvas cv) {
            int pad = (int) p.getStrokeWidth();
            RectF r = new RectF(pad, pad, getWidth() - pad, getHeight() - pad);
            cv.drawArc(r, 0, 360, false, track);
            int[] cols = {Theme.RED, Theme.YELLOW, Theme.GREEN, Theme.BLUE, Theme.RED};
            for (int i = 0; i < cols.length - 1; i++) {
                p.setColor(cols[i]);
                cv.drawArc(r, angle + i * 72f, 90f, false, p);
            }
        }
    }

    public static class ScanProgressView extends LinearLayout {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int progress;
        private final Bar bar;
        private final TextView label;
        public ScanProgressView(Context c) {
            super(c);
            setOrientation(VERTICAL);
            label = Theme.text(c, "Scanning 0%", 14, Theme.TXT2, 0);
            label.setGravity(Gravity.CENTER);
            addView(label, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            bar = new Bar(c);
            addView(bar, new LayoutParams(LayoutParams.MATCH_PARENT, Theme.dp(c, 14)));
        }
        public void setProgress(int p) {
            progress = Math.max(0, Math.min(100, p));
            label.setText("Scanning " + progress + "%");
            bar.invalidate();
        }
        private class Bar extends View {
            Bar(Context c) { super(c); }
            @Override protected void onDraw(Canvas cv) {
                float h = getHeight();
                RectF r = new RectF(0, 0, getWidth(), h);
                track.setColor(0xFF2A2F39);
                cv.drawRoundRect(r, h / 2, h / 2, track);
                if (progress > 0) {
                    LinearGradient g = new LinearGradient(0, 0, getWidth(), 0,
                            new int[]{Theme.RED, Theme.YELLOW, Theme.GREEN, Theme.BLUE},
                            null, Shader.TileMode.CLAMP);
                    fill.setShader(g);
                    cv.drawRoundRect(new RectF(0, 0, getWidth() * progress / 100f, h), h / 2, h / 2, fill);
                }
            }
        }
    }
}
