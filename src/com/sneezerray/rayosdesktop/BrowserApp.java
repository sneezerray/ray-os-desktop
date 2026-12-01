package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Typeface;

public class BrowserApp {
    private final Context c;
    private final String initialUrl;
    public BrowserApp(Context c, String initialUrl) { this.c = c; this.initialUrl = initialUrl; }

    public View build() {
        LinearLayout root = new LinearLayout(c); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Theme.bg(c));
        LinearLayout bar = new LinearLayout(c); bar.setOrientation(LinearLayout.HORIZONTAL); bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Theme.surface(c)); bar.setPadding(Theme.dp(c,8),Theme.dp(c,8),Theme.dp(c,8),Theme.dp(c,8));
        EditText url = new EditText(c); url.setSingleLine(true); url.setText(initialUrl==null||initialUrl.isEmpty()?"https://duckduckgo.com":initialUrl);
        url.setTextColor(Theme.text(c)); url.setHintTextColor(Theme.text3(c)); url.setBackground(Theme.rounded(c,Theme.surface2(c),18));
        url.setPadding(Theme.dp(c,12),Theme.dp(c,8),Theme.dp(c,12),Theme.dp(c,8));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(0,-2,1f); ulp.rightMargin=Theme.dp(c,8); url.setLayoutParams(ulp);
        TextView go = btn("Go"); TextView back = btn("Back"); TextView fwd = btn("Forward"); TextView home = btn("Home");
        bar.addView(back); bar.addView(fwd); bar.addView(home); bar.addView(url); bar.addView(go); root.addView(bar);

        WebView web = new WebView(c);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true); ws.setDomStorageEnabled(true); ws.setLoadWithOverviewMode(true); ws.setUseWideViewPort(true);
        ws.setBuiltInZoomControls(true); ws.setDisplayZoomControls(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));
        root.addView(web);
        Runnable load = () -> { String u=url.getText().toString().trim(); if(!u.startsWith("http://") && !u.startsWith("https://")) u = u.contains(".") && !u.contains(" ") ? "https://"+u : "https://duckduckgo.com/search?q="+android.net.Uri.encode(u); web.loadUrl(u); url.setText(u); };
        go.setOnClickListener(v->load.run()); home.setOnClickListener(v->{ url.setText("https://duckduckgo.com"); load.run(); });
        back.setOnClickListener(v->{ if(web.canGoBack()) web.goBack(); }); fwd.setOnClickListener(v->{ if(web.canGoForward()) web.goForward(); });
        url.setOnEditorActionListener((v,a,e)->{ load.run(); return true; });
        load.run();
        return root;
    }
    private TextView btn(String t){ TextView b=Theme.text(c,t,11,Theme.text(c),Typeface.BOLD); b.setBackground(Theme.rounded(c,Theme.surface3(c),10)); b.setPadding(Theme.dp(c,10),Theme.dp(c,8),Theme.dp(c,10),Theme.dp(c,8)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2); lp.rightMargin=Theme.dp(c,6); b.setLayoutParams(lp); b.setFocusable(true); b.setClickable(true); return b; }
}
