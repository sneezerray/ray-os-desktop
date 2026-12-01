package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class NewsPanelView extends LinearLayout {
    private final LinearLayout list;
    private final TextView status;
    private final Loading.ScanProgressView progress;
    private final LinearLayout skeletonWrap;
    public NewsPanelView(Context c) {
        super(c);
        setOrientation(VERTICAL);
        status = Theme.text(c, "Ray OS Desktop is finding news for you...", 11, Theme.TXT2, 0);
        status.setSingleLine(false); status.setMaxLines(2);
        addView(status);
        progress = new Loading.ScanProgressView(c);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1,-2); plp.topMargin=Theme.dp(c,6); plp.bottomMargin=Theme.dp(c,8);
        progress.setLayoutParams(plp); progress.setProgress(8);
        addView(progress);

        skeletonWrap = new LinearLayout(c); skeletonWrap.setOrientation(VERTICAL);
        for (int i=0;i<3;i++) skeletonWrap.addView(skeletonCard());
        addView(skeletonWrap);

        ScrollView sv = new ScrollView(c);
        sv.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        list = new LinearLayout(c); list.setOrientation(VERTICAL);
        sv.addView(list);
        addView(sv);
        startLoading();
    }

    private View skeletonCard() {
        Context c=getContext();
        LinearLayout row = new LinearLayout(c); row.setOrientation(HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Theme.rounded(c, 0xFF232B38, 14));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1,-2); rlp.bottomMargin=Theme.dp(c,8); row.setLayoutParams(rlp);
        row.setPadding(Theme.dp(c,8),Theme.dp(c,8),Theme.dp(c,8),Theme.dp(c,8));
        View img = Loading.shimmerBar(c,84,56); row.addView(img);
        LinearLayout txt=new LinearLayout(c); txt.setOrientation(VERTICAL); LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(0,-2,1f); tlp.leftMargin=Theme.dp(c,10); txt.setLayoutParams(tlp);
        txt.addView(Loading.shimmerBar(c,220,12)); View sp=new View(c); sp.setLayoutParams(new LinearLayout.LayoutParams(-1,Theme.dp(c,8))); txt.addView(sp); txt.addView(Loading.shimmerBar(c,160,10));
        row.addView(txt);
        return row;
    }

    private void startLoading() {
        status.setText("Ray OS Desktop is finding news for you...");
        progress.setVisibility(VISIBLE); skeletonWrap.setVisibility(VISIBLE); list.removeAllViews();
        final int[] p={10};
        final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        Runnable tick = new Runnable(){ public void run(){ if(progress.getVisibility()!=VISIBLE) return; p[0]=Math.min(92,p[0]+7); progress.setProgress(p[0]); h.postDelayed(this,350); }};
        h.post(tick);
        NewsService.fetchProgressive(new NewsService.ProgressiveCallback() {
            @Override public void onPartial(List<NewsItem> items) {
                if (items == null || items.isEmpty()) return;
                progress.setProgress(60);
                status.setText("Found news • loading more sources...");
                renderItems(items, false);
            }
            @Override public void onComplete(List<NewsItem> items) {
                progress.setVisibility(GONE); skeletonWrap.setVisibility(GONE);
                if (items == null || items.isEmpty()) {
                    status.setText("News unavailable right now. Tap Refresh to try again.");
                    list.removeAllViews();
                    TextView retry = Theme.text(getContext(), "Refresh news", 11, Theme.TXT, android.graphics.Typeface.BOLD);
                    retry.setBackground(Theme.rounded(getContext(), Theme.WIN_BLUE, 12)); retry.setPadding(Theme.dp(getContext(),12),Theme.dp(getContext(),8),Theme.dp(getContext(),12),Theme.dp(getContext(),8));
                    retry.setFocusable(true); retry.setOnClickListener(v->startLoading()); list.addView(retry);
                    return;
                }
                status.setText("Worldwide news • " + items.size() + " stories");
                renderItems(items, true);
            }
        }, true);
    }

    private void renderItems(List<NewsItem> items, boolean finalBatch) {
        skeletonWrap.setVisibility(GONE);
        list.removeAllViews();
        for (NewsItem it : items) list.addView(card(it));
        if (!finalBatch) { progress.setVisibility(VISIBLE); }
    }

    private View card(NewsItem it) {
        Context c = getContext();
        LinearLayout row = new LinearLayout(c); row.setOrientation(HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Theme.rounded(c, 0xFF232B38, 14));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1,-2); rlp.bottomMargin=Theme.dp(c,8); row.setLayoutParams(rlp);
        row.setPadding(Theme.dp(c,8),Theme.dp(c,8),Theme.dp(c,8),Theme.dp(c,8));
        row.setFocusable(true); row.setClickable(true);

        FrameLayout imgWrap = new FrameLayout(c);
        int imgW = Theme.dp(c,84), imgH = Theme.dp(c,56);
        row.addView(imgWrap, new LinearLayout.LayoutParams(imgW, imgH));
        imgWrap.setBackground(Theme.rounded(c, 0xFF303949, 10));
        ImageView iv = new ImageView(c); iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imgWrap.addView(iv, new FrameLayout.LayoutParams(-1,-1));
        TextView ph = Theme.text(c, "News", 9, Theme.TXT3, 0); ph.setGravity(Gravity.CENTER);
        imgWrap.addView(ph, new FrameLayout.LayoutParams(-1,-1));
        if (it.imageUrl != null && !it.imageUrl.isEmpty()) {
            NewsService.loadImage(it.imageUrl, bmp -> { if (bmp != null) { iv.setImageBitmap(bmp); ph.setVisibility(GONE); } });
        }

        LinearLayout txt = new LinearLayout(c); txt.setOrientation(VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,-2,1f); tlp.leftMargin=Theme.dp(c,10); txt.setLayoutParams(tlp);
        TextView t = Theme.text(c, it.title, 11, Theme.TXT, 0); t.setSingleLine(false); t.setMaxLines(3); txt.addView(t);
        TextView meta = Theme.text(c, it.source, 9, Theme.TXT3, 0); txt.addView(meta);
        row.addView(txt);

        row.setOnClickListener(v -> {
            try { Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(it.link)); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); }
            catch (Exception e) { status.setText("Unable to open article."); }
        });
        row.setOnFocusChangeListener((v,f)->row.setBackground(Theme.rounded(c, f?0xFF334055:0xFF232B38, 14)));
        return row;
    }
}
