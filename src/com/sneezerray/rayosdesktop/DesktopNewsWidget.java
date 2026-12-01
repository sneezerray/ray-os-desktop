package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class DesktopNewsWidget extends LinearLayout {
    private final ImageView image;
    private final TextView headline;
    private final TextView source;
    private final TextView status;
    private final View imagePlaceholder;
    private final LinearLayout skeleton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<NewsItem> items = new ArrayList<>();
    private int index = 0;
    private final Runnable rotate = new Runnable() {
        @Override public void run() {
            showNext();
            handler.postDelayed(this, 30000);
        }
    };

    public DesktopNewsWidget(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setBackground(Theme.rounded(c, Theme.isDark(c)?0xCC1B2230:0xF2FFFFFF, 20));
        setPadding(Theme.dp(c, 12), Theme.dp(c, 12), Theme.dp(c, 12), Theme.dp(c, 12));
        setElevation(Theme.dp(c, 8));
        setClickable(true);
        setFocusable(true);

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Theme.text(c, "News", 14, Theme.text(c), android.graphics.Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(title);
        status = Theme.text(c, "Finding news...", 10, Theme.text3(c), 0);
        top.addView(status);
        addView(top);

        skeleton = new LinearLayout(c);
        skeleton.setOrientation(VERTICAL);
        LinearLayout.LayoutParams skLp = new LinearLayout.LayoutParams(-1, -2);
        skLp.topMargin = Theme.dp(c, 10);
        skeleton.setLayoutParams(skLp);
        skeleton.addView(Loading.shimmerBar(c, 480, 220));
        View sp = new View(c); sp.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(c, 10))); skeleton.addView(sp);
        skeleton.addView(Loading.shimmerBar(c, 420, 16));
        View sp2 = new View(c); sp2.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(c, 8))); skeleton.addView(sp2);
        skeleton.addView(Loading.shimmerBar(c, 280, 12));
        addView(skeleton);

        FrameLayout imageWrap = new FrameLayout(c);
        LinearLayout.LayoutParams iwLp = new LinearLayout.LayoutParams(-1, Theme.dp(c, 220));
        iwLp.topMargin = Theme.dp(c, 10);
        imageWrap.setLayoutParams(iwLp);
        imageWrap.setBackground(Theme.rounded(c, Theme.isDark(c)?0xFF2A3342:0xFFE5E5E5, 16));
        imageWrap.setClipToOutline(true);

        image = new ImageView(c);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageWrap.addView(image, new FrameLayout.LayoutParams(-1, -1));

        imagePlaceholder = new FrameLayout(c);
        imagePlaceholder.setBackground(Theme.rounded(c, Theme.isDark(c)?0xFF2A3342:0xFFE5E5E5, 16));
        TextView ph = Theme.text(c, "Ray OS Desktop is finding news for you...", 12, Theme.text3(c), 0);
        ph.setGravity(Gravity.CENTER);
        ph.setSingleLine(false);
        ((FrameLayout) imagePlaceholder).addView(ph, new FrameLayout.LayoutParams(-1, -1));
        imageWrap.addView(imagePlaceholder, new FrameLayout.LayoutParams(-1, -1));
        addView(imageWrap);

        headline = Theme.text(c, "", 16, Theme.text(c), android.graphics.Typeface.BOLD);
        headline.setSingleLine(false);
        headline.setMaxLines(3);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(-1, -2);
        hLp.topMargin = Theme.dp(c, 10);
        headline.setLayoutParams(hLp);
        addView(headline);

        source = Theme.text(c, "", 11, Theme.text3(c), 0);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(-1, -2);
        sLp.topMargin = Theme.dp(c, 4);
        source.setLayoutParams(sLp);
        addView(source);

        setOnClickListener(v -> openCurrent());
        setOnFocusChangeListener((v, f) -> setBackground(Theme.rounded(getContext(), f ? (Theme.isDark(getContext())?0xDD243043:0xFFE6F2FB) : (Theme.isDark(getContext())?0xCC1B2230:0xF2FFFFFF), 20)));

        load();
    }

    private void load() {
        status.setText("Finding news...");
        skeleton.setVisibility(VISIBLE);
        image.setVisibility(GONE);
        imagePlaceholder.setVisibility(VISIBLE);
        headline.setText("Ray OS Desktop is finding news for you...");
        source.setText("Worldwide sources");
        NewsService.fetchProgressive(new NewsService.ProgressiveCallback() {
            @Override public void onPartial(List<NewsItem> partial) {
                if (partial == null || partial.isEmpty()) return;
                if (items.isEmpty()) {
                    items.clear();
                    items.addAll(partial);
                    index = 0;
                    showCurrent();
                    handler.removeCallbacks(rotate);
                    handler.postDelayed(rotate, 30000);
                }
            }
            @Override public void onComplete(List<NewsItem> complete) {
                if (complete == null || complete.isEmpty()) {
                    status.setText("Unavailable");
                    headline.setText("News unavailable right now.");
                    source.setText("Check internet connection");
                    skeleton.setVisibility(GONE);
                    image.setVisibility(GONE);
                    imagePlaceholder.setVisibility(VISIBLE);
                    return;
                }
                items.clear();
                items.addAll(complete);
                index = 0;
                status.setText(items.size() + " stories");
                showCurrent();
                handler.removeCallbacks(rotate);
                handler.postDelayed(rotate, 30000);
            }
        }, true);
    }

    private void showNext() {
        if (items.isEmpty()) return;
        index = (index + 1) % items.size();
        showCurrent();
    }

    private void showCurrent() {
        if (items.isEmpty()) return;
        skeleton.setVisibility(GONE);
        NewsItem it = items.get(index);
        headline.setText(it.title);
        source.setText(it.source + (items.size() > 1 ? "  •  " + (index + 1) + "/" + items.size() : ""));
        image.setImageDrawable(null);
        image.setVisibility(GONE);
        imagePlaceholder.setVisibility(VISIBLE);
        if (it.imageUrl != null && !it.imageUrl.isEmpty()) {
            NewsService.loadImage(it.imageUrl, bmp -> {
                NewsItem cur = items.isEmpty() ? null : items.get(index % items.size());
                if (cur != it) return;
                if (bmp != null) {
                    image.setImageBitmap(bmp);
                    image.setVisibility(VISIBLE);
                    imagePlaceholder.setVisibility(GONE);
                }
            });
        }
    }

    private void openCurrent() {
        if (items.isEmpty()) { load(); return; }
        NewsItem it = items.get(index % items.size());
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(it.link));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
        } catch (Exception ignored) {}
    }

    @Override protected void onDetachedFromWindow() {
        handler.removeCallbacks(rotate);
        super.onDetachedFromWindow();
    }
}
