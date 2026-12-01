package com.sneezerray.rayosdesktop;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SearchMiniApp {
    private final Context c;
    private final DesktopActivity host;
    public SearchMiniApp(Context c, DesktopActivity host) { this.c=c; this.host=host; }

    public View build() {
        LinearLayout root = new LinearLayout(c); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.bg(c)); root.setPadding(Theme.dp(c,16),Theme.dp(c,16),Theme.dp(c,16),Theme.dp(c,16));

        LinearLayout top = new LinearLayout(c); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Theme.text(c, "Search", 22, Theme.text(c), Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f)); top.addView(title);
        TextView openExt = btn("Open app", true, v -> launchExternal());
        top.addView(openExt); root.addView(top);

        TextView sub = Theme.text(c, "Use the installed Search app or browse the web inside Ray OS Desktop.", 12, Theme.text3(c), 0);
        sub.setSingleLine(false); sub.setMaxLines(2);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1,-2); slp.topMargin=Theme.dp(c,6); slp.bottomMargin=Theme.dp(c,12); sub.setLayoutParams(slp);
        root.addView(sub);

        FrameLayout browserWrap = new FrameLayout(c);
        browserWrap.setBackground(Theme.rounded(c, Theme.surface(c), 12));
        browserWrap.setClipToOutline(true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1,0,1f); browserWrap.setLayoutParams(blp);
        browserWrap.addView(new BrowserApp(c, "https://duckduckgo.com").build(), new FrameLayout.LayoutParams(-1,-1));
        root.addView(browserWrap);

        TextView hint = Theme.text(c, hasSearchApp() ? "Installed app: com.sneezerray.search" : "Search app not installed; web search shown.", 11, Theme.text3(c), 0);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1,-2); hlp.topMargin=Theme.dp(c,8); hint.setLayoutParams(hlp);
        root.addView(hint);
        return root;
    }

    private boolean hasSearchApp() {
        try { c.getPackageManager().getPackageInfo("com.sneezerray.search", 0); return true; } catch (Exception e) { return false; }
    }

    private void launchExternal() {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage("com.sneezerray.search");
            if (i == null) { host.toast("Search app not installed"); return; }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) { host.toast("Unable to open Search app"); }
    }

    private TextView btn(String text, boolean primary, View.OnClickListener l) {
        TextView b = Theme.text(c, text, 12, primary?0xFFFFFFFF:Theme.text(c), Typeface.BOLD);
        b.setBackground(Theme.rounded(c, primary?Theme.WIN_BLUE:Theme.surface3(c), 8));
        b.setPadding(Theme.dp(c,12),Theme.dp(c,8),Theme.dp(c,12),Theme.dp(c,8));
        b.setFocusable(true); b.setClickable(true); b.setOnClickListener(l);
        return b;
    }
}
