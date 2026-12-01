package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Typeface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SportsTableView extends LinearLayout {
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private final LinearLayout list;
    private final TextView status;
    private int leagueIndex = 0;
    private static final String[][] LEAGUES = {
            {"English Premier League","4328","2024-2025"},
            {"La Liga","4335","2024-2025"},
            {"Serie A","4332","2024-2025"},
            {"Bundesliga","4331","2024-2025"},
            {"Ligue 1","4334","2024-2025"}
    };

    public SportsTableView(Context c) {
        super(c);
        setOrientation(VERTICAL);
        LinearLayout head = new LinearLayout(c); head.setOrientation(HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
        status = Theme.text(c, "Loading league table...", 10, Theme.TXT3, 0); status.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f)); head.addView(status);
        TextView next = Theme.text(c, "Next league", 10, Theme.TXT, Typeface.BOLD); next.setBackground(Theme.rounded(c,0x332A3342,8)); next.setPadding(Theme.dp(c,8),Theme.dp(c,4),Theme.dp(c,8),Theme.dp(c,4));
        next.setFocusable(true); next.setOnClickListener(v->{ leagueIndex=(leagueIndex+1)%LEAGUES.length; load(); }); head.addView(next);
        addView(head);
        ScrollView sv = new ScrollView(c); sv.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));
        list = new LinearLayout(c); list.setOrientation(VERTICAL); sv.addView(list); addView(sv);
        load();
    }

    private void load() {
        list.removeAllViews();
        status.setText("Loading " + LEAGUES[leagueIndex][0] + "...");
        for(int i=0;i<4;i++) { LinearLayout sk=new LinearLayout(getContext()); sk.setOrientation(VERTICAL); sk.addView(Loading.shimmerBar(getContext(),220,10)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(getContext(),8); sk.setLayoutParams(lp); list.addView(sk); }
        EXEC.execute(() -> {
            try {
                String id=LEAGUES[leagueIndex][1], season=LEAGUES[leagueIndex][2];
                String url = "https://www.thesportsdb.com/api/v1/json/3/lookuptable.php?l="+id+"&s="+season;
                JSONObject root = new JSONObject(readText(url));
                JSONArray table = root.optJSONArray("table");
                MAIN.post(() -> render(table));
            } catch (Exception e) {
                MAIN.post(() -> { list.removeAllViews(); status.setText("Sports data unavailable"); TextView t=Theme.text(getContext(),"Free source unavailable right now.",10,Theme.TXT3,0); list.addView(t); });
            }
        });
    }

    private void render(JSONArray table) {
        list.removeAllViews();
        status.setText(LEAGUES[leagueIndex][0]);
        if (table == null || table.length() == 0) { list.addView(Theme.text(getContext(),"No table data available.",10,Theme.TXT3,0)); return; }
        int max = Math.min(8, table.length());
        for (int i=0;i<max;i++) {
            JSONObject r = table.optJSONObject(i); if (r==null) continue;
            String rank = r.optString("intRank", String.valueOf(i+1));
            String team = r.optString("strTeam", "");
            String pts = r.optString("intPoints", "0");
            String gd = r.optString("intGoalDifference", "0");
            LinearLayout row = new LinearLayout(getContext()); row.setOrientation(HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Theme.rounded(getContext(),0xFF232B38,10)); row.setPadding(Theme.dp(getContext(),8),Theme.dp(getContext(),6),Theme.dp(getContext(),8),Theme.dp(getContext(),6));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(getContext(),4); row.setLayoutParams(lp);
            TextView rt=Theme.text(getContext(),rank,10,Theme.TXT3,Typeface.BOLD); rt.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(getContext(),20),-2)); row.addView(rt);
            TextView tt=Theme.text(getContext(),team,10,Theme.TXT,0); tt.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f)); row.addView(tt);
            row.addView(Theme.text(getContext(),"GD "+gd+"  Pts "+pts,10,Theme.TXT2,0));
            list.addView(row);
        }
    }

    private static String readText(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent","RayOSDesktop/1.0");
        InputStream is = c.getInputStream(); ByteArrayOutputStream bos=new ByteArrayOutputStream(); byte[] buf=new byte[4096]; int n; while((n=is.read(buf))>0) bos.write(buf,0,n); is.close(); c.disconnect();
        return bos.toString("UTF-8");
    }
}
