package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class Wizard extends FrameLayout {
    private final DesktopActivity host;
    private final Prefs prefs;
    private final LinearLayout root;
    private final FrameLayout contentHost;
    private final TextView stepLabel, nextBtn, backBtn;
    private final TextView serverStatus;
    private SetupServer setupServer;
    private int step = 0;
    private boolean a1,a2,a3;

    private static final String[][] STEPS = {
            {"Welcome", "Set up Ray OS Desktop in a few quick steps.", "Designed for TV with a simple local web setup."},
            {"Legal", "Review and accept the required terms.", "You can scroll the document before continuing."},
            {"Network & setup", "Connect to the same network and finish setup from your browser.", "Use the local web page for faster input."},
            {"Ready", "Your desktop is ready.", "You can change these settings anytime in Settings."}
    };

    public Wizard(Context c, DesktopActivity host, Prefs prefs) {
        super(c); this.host=host; this.prefs=prefs;
        setBackgroundColor(0x66000000); setClickable(true); setFocusable(true);
        root = new LinearLayout(c); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Theme.rounded(c,Theme.isDark(c)?0xFF2C2C2C:0xFFF3F3F3,8)); root.setElevation(Theme.dp(c,20));
        int w = Math.min(Theme.dp(c, 920), getResources().getDisplayMetrics().widthPixels - Theme.dp(c,40));
        int h = Math.min(Theme.dp(c, 560), getResources().getDisplayMetrics().heightPixels - Theme.dp(c,40));
        root.setLayoutParams(new LayoutParams(w,h,Gravity.CENTER));
        int pad = Theme.dp(c,24); root.setPadding(pad,pad,pad,pad);

        LinearLayout top = new LinearLayout(c); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(c); icon.setImageResource(R.drawable.rayos_app_icon);
        top.addView(icon,new LinearLayout.LayoutParams(Theme.dp(c,32),Theme.dp(c,32)));
        LinearLayout titleBox = new LinearLayout(c); titleBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tblp=new LinearLayout.LayoutParams(0,-2,1f); tblp.leftMargin=Theme.dp(c,10); titleBox.setLayoutParams(tblp);
        titleBox.addView(Theme.text(c,"Ray OS Desktop",24,Theme.text(c),Typeface.BOLD));
        stepLabel = Theme.text(c,"",12,Theme.text3(c),0); titleBox.addView(stepLabel); top.addView(titleBox);
        root.addView(top);

        contentHost = new FrameLayout(c); LinearLayout.LayoutParams chlp=new LinearLayout.LayoutParams(-1,0,1f); chlp.topMargin=Theme.dp(c,14); contentHost.setLayoutParams(chlp); root.addView(contentHost);
        serverStatus = Theme.text(c,"",11,0xFF666666,0); serverStatus.setVisibility(GONE); root.addView(serverStatus);

        LinearLayout nav = new LinearLayout(c); nav.setOrientation(LinearLayout.HORIZONTAL); nav.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nlp=new LinearLayout.LayoutParams(-1,-2); nlp.topMargin=Theme.dp(c,12); nav.setLayoutParams(nlp);
        backBtn = action("Back", false, v->{ if(step>0){ step--; render(); }});
        nav.addView(backBtn); View gap=new View(c); gap.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(c,10),1)); nav.addView(gap);
        nextBtn = action("Next", true, v->advance()); nav.addView(nextBtn); root.addView(nav);
        addView(root); render();
    }

    private void render() {
        stepLabel.setText("Step " + (step+1) + " of " + STEPS.length);
        backBtn.setEnabled(step>0); backBtn.setAlpha(step>0?1f:0.45f);
        nextBtn.setText(step==STEPS.length-1?"Finish":"Next");
        contentHost.removeAllViews();
        View page = buildPage(step);
        page.setAlpha(0f); page.setTranslationY(Theme.dp(getContext(),10));
        contentHost.addView(page, new FrameLayout.LayoutParams(-1,-1));
        page.animate().alpha(1f).translationY(0f).setDuration(prefs.reducedMotion()?80:220).setInterpolator(new DecelerateInterpolator()).start();
        if(step==2) ensureServer(); else stopServer();
        serverStatus.setVisibility(step==2?VISIBLE:GONE);
        updateNextEnabled();
    }

    private View buildPage(int i) {
        Context c=getContext();
        LinearLayout page=new LinearLayout(c); page.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout left=new LinearLayout(c); left.setOrientation(LinearLayout.VERTICAL); left.setLayoutParams(new LinearLayout.LayoutParams(0,-1,1f));
        TextView h=Theme.text(c,STEPS[i][0],34,Theme.text(c),Typeface.BOLD); h.setSingleLine(false); h.setMaxLines(2); left.addView(h);
        TextView b=Theme.text(c,STEPS[i][1],15,Theme.text2(c),0); b.setSingleLine(false); b.setMaxLines(4);
        LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(-1,-2); blp.topMargin=Theme.dp(c,12); b.setLayoutParams(blp); left.addView(b);
        TextView sub=Theme.text(c,STEPS[i][2],12,Theme.text3(c),0); sub.setSingleLine(false); sub.setMaxLines(3);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2); slp.topMargin=Theme.dp(c,8); sub.setLayoutParams(slp); left.addView(sub);
        if(i==1) left.addView(legalPanel());
        if(i==2) left.addView(networkPanel());
        if(i==3) left.addView(readyPanel());
        page.addView(left);

        FrameLayout right=new FrameLayout(c); right.setBackground(Theme.rounded(c,Theme.surface(c),8)); right.setPadding(Theme.dp(c,20),Theme.dp(c,20),Theme.dp(c,20),Theme.dp(c,20));
        LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(0,-1,1f); rlp.leftMargin=Theme.dp(c,18); right.setLayoutParams(rlp);
        right.addView(visual(i)); page.addView(right);
        return page;
    }

    private View visual(int i){
        Context c=getContext(); LinearLayout v=new LinearLayout(c); v.setOrientation(LinearLayout.VERTICAL);
        v.addView(Theme.text(c, STEPS[i][0], 20, Theme.text(c), Typeface.BOLD));
        View line = new View(c); line.setBackgroundColor(Theme.stroke(c)); LinearLayout.LayoutParams llp=new LinearLayout.LayoutParams(-1,Theme.dp(c,1)); llp.topMargin=Theme.dp(c,12); llp.bottomMargin=Theme.dp(c,12); line.setLayoutParams(llp); v.addView(line);
        int[] blocks = i==0?new int[]{90,70,80}: i==1?new int[]{100,100,40}: i==2?new int[]{80,60,90}: new int[]{70,70,70};
        for(int w: blocks){ View b=new View(c); b.setBackground(Theme.rounded(c,Theme.surface3(c),6)); LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(Theme.dp(c,w*3),Theme.dp(c,14)); blp.bottomMargin=Theme.dp(c,10); b.setLayoutParams(blp); v.addView(b); }
        View hero=new View(c); hero.setBackground(Theme.rounded(c, i==2?(Theme.isDark(c)?0xFF1F3A4D:0xFFE6F2FB):Theme.surface2(c),8)); LinearLayout.LayoutParams hlp=new LinearLayout.LayoutParams(-1,0,1f); hlp.topMargin=Theme.dp(c,8); hero.setLayoutParams(hlp); v.addView(hero);
        if(i==2){
            String url="http://"+SetupServer.localIp()+":8765";
            Bitmap qr=QrUtil.make(url, Theme.dp(c,150));
            ImageView qrIv=new ImageView(c); qrIv.setImageBitmap(qr);
            FrameLayout wrap=new FrameLayout(c); FrameLayout.LayoutParams f=new FrameLayout.LayoutParams(Theme.dp(c,150),Theme.dp(c,150),Gravity.CENTER); wrap.addView(qrIv,f);
            v.removeView(hero); FrameLayout box=new FrameLayout(c); box.setBackground(Theme.rounded(c,Theme.surface2(c),8)); LinearLayout.LayoutParams boxLp=new LinearLayout.LayoutParams(-1,0,1f); boxLp.topMargin=Theme.dp(c,8); box.setLayoutParams(boxLp);
            LinearLayout inner=new LinearLayout(c); inner.setOrientation(LinearLayout.VERTICAL); inner.setGravity(Gravity.CENTER); inner.setPadding(Theme.dp(c,12),Theme.dp(c,12),Theme.dp(c,12),Theme.dp(c,12));
            ImageView iv=new ImageView(c); iv.setImageBitmap(qr); inner.addView(iv,new LinearLayout.LayoutParams(Theme.dp(c,150),Theme.dp(c,150)));
            TextView u=Theme.text(c,url,12,Theme.WIN_BLUE,Typeface.BOLD); u.setSingleLine(false); u.setGravity(Gravity.CENTER); LinearLayout.LayoutParams ulp=new LinearLayout.LayoutParams(-1,-2); ulp.topMargin=Theme.dp(c,10); u.setLayoutParams(ulp); inner.addView(u);
            TextView note=Theme.text(c,"Scan with phone on same network",11,Theme.text3(c),0); note.setGravity(Gravity.CENTER); inner.addView(note);
            box.addView(inner,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER)); v.addView(box);
        }
        return v;
    }

    private View legalPanel() {
        Context c=getContext(); LinearLayout wrap=new LinearLayout(c); wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=Theme.dp(c,12); wrap.setLayoutParams(lp);
        ScrollView sv=new ScrollView(c); sv.setLayoutParams(new LinearLayout.LayoutParams(-1,Theme.dp(c,170))); sv.setBackground(Theme.rounded(c,Theme.surface2(c),8));
        sv.setFocusable(true); sv.setFocusableInTouchMode(true);
        LinearLayout docs=new LinearLayout(c); docs.setOrientation(LinearLayout.VERTICAL); int p=Theme.dp(c,12); docs.setPadding(p,p,p,p);
        for(String d: LegalDocs.DOC_NAMES){ TextView h=Theme.text(c,d,12,Theme.text(c),Typeface.BOLD); h.setSingleLine(false); docs.addView(h);
            TextView t=Theme.text(c,LegalDocs.get(d),10,Theme.text2(c),0); t.setSingleLine(false); t.setMaxLines(120);
            LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(-1,-2); tlp.bottomMargin=Theme.dp(c,8); t.setLayoutParams(tlp); docs.addView(t); }
        sv.addView(docs); wrap.addView(sv);
        wrap.addView(check("I agree to the EULA and Terms", v->{a1=((CheckBox)v).isChecked(); a2=a1; updateNextEnabled();}));
        wrap.addView(check("I have read the Privacy Policy", v->{a3=((CheckBox)v).isChecked(); updateNextEnabled();}));
        return wrap;
    }

    private View networkPanel(){
        Context c=getContext(); LinearLayout p=new LinearLayout(c); p.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=Theme.dp(c,12); p.setLayoutParams(lp);
        p.addView(infoCard("Local web setup", "Open http://"+SetupServer.localIp()+":8765 on a phone or PC connected to the same network."));
        p.addView(actionRow("Open Wi-Fi settings", () -> startActivitySafe(new Intent(Settings.ACTION_WIFI_SETTINGS))));
        p.addView(actionRow("Open Network settings", () -> startActivitySafe(new Intent(Settings.ACTION_WIRELESS_SETTINGS))));
        p.addView(actionRow("Refresh setup address", () -> { serverStatus.setText(statusText()); updateVisual(); }));
        TextView hint=Theme.text(c,"Web setup applies theme and weather. Permissions can be changed later in Settings.",11,0xFF666666,0); hint.setSingleLine(false); hint.setMaxLines(3); p.addView(hint);
        return p;
    }

    private View readyPanel(){
        Context c=getContext(); LinearLayout p=new LinearLayout(c); p.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=Theme.dp(c,12); p.setLayoutParams(lp);
        p.addView(infoCard("Theme", prefs.theme()==1?"Light":"Dark"));
        p.addView(infoCard("Weather", (prefs.weatherCity().isEmpty()?"Not set":prefs.weatherCity()) + " • " + prefs.weatherTemp()+"°C " + prefs.weatherCondition()));
        p.addView(infoCard("Setup", prefs.getBool("web_setup_done",false)?"Web setup completed":"You can finish setup later in Settings"));
        p.addView(actionRow("Set Ray OS as Home", () -> startActivitySafe(SystemAccess.homeRequestIntent(c))));
        return p;
    }

    private View infoCard(String title, String value){
        Context c=getContext(); LinearLayout card=new LinearLayout(c); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(Theme.rounded(c,Theme.surface2(c),8));
        card.setPadding(Theme.dp(c,12),Theme.dp(c,10),Theme.dp(c,12),Theme.dp(c,10)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(c,8); card.setLayoutParams(lp);
        card.addView(Theme.text(c,title,11,Theme.text3(c),Typeface.BOLD));
        TextView v=Theme.text(c,value,13,Theme.text(c),0); v.setSingleLine(false); v.setMaxLines(3); card.addView(v); return card;
    }
    private View actionRow(String text, Runnable r){
        TextView t=action(text,false,v->{ try{ r.run(); }catch(Exception e){ host.toast("Unavailable"); }});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(getContext(),8); t.setLayoutParams(lp); t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private View check(String text, View.OnClickListener l){ CheckBox cb=new CheckBox(getContext()); cb.setText(text); cb.setTextColor(Theme.text2(getContext())); cb.setTextSize(13); cb.setOnClickListener(l); return cb; }

    private void ensureServer(){
        if(setupServer==null){ setupServer=new SetupServer(getContext(), prefs, () -> { if(step==2){ serverStatus.setText(statusText()+" • Applied"); render(); } }); }
        if(!setupServer.isRunning()) setupServer.start();
        serverStatus.setText(statusText());
    }
    private void stopServer(){ if(setupServer!=null){ setupServer.stop(); setupServer=null; } }
    private String statusText(){ return "Local setup: http://"+SetupServer.localIp()+":8765"; }
    private void updateVisual(){ render(); }

    private void updateNextEnabled(){
        boolean ok = step!=1 || (a1&&a3);
        nextBtn.setEnabled(ok); nextBtn.setAlpha(ok?1f:0.45f);
    }

    private void startActivitySafe(Intent i){ try{ i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); getContext().startActivity(i); }catch(Exception e){ host.toast("Unavailable on this device"); } }

    private TextView action(String text, boolean primary, View.OnClickListener l){
        TextView t=Theme.text(getContext(),text,13, primary?0xFFFFFFFF:Theme.text(getContext()), Typeface.NORMAL);
        t.setBackground(Theme.rounded(getContext(), primary?Theme.WIN_BLUE:Theme.surface3(getContext()), 6));
        t.setPadding(Theme.dp(getContext(),16),Theme.dp(getContext(),10),Theme.dp(getContext(),16),Theme.dp(getContext(),10));
        t.setFocusable(true); t.setOnClickListener(l);
        t.setOnFocusChangeListener((v,f)->{ v.setBackground(Theme.rounded(getContext(), primary?(f?0xFF005DA6:Theme.WIN_BLUE):(f?(Theme.isDark(getContext())?0xFF4A4A4A:0xFFD5D5D5):Theme.surface3(getContext())),6)); t.setTextColor(primary?0xFFFFFFFF:Theme.text(getContext())); });
        return t;
    }

    private void advance(){
        if(step==1){ if(!(a1&&a3)) return; prefs.acceptLegal(); LegalAcceptanceStore.save(getContext(),a1,a2,a3); }
        if(step>=STEPS.length-1){ finish(); return; }
        step++; render();
    }

    private void finish(){
        prefs.setFirstRunDone(); stopServer();
        animate().alpha(0f).setDuration(180).withEndAction(()->{ if(getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)getParent()).removeView(this); host.onWizardComplete(); }).start();
    }

    @Override protected void onDetachedFromWindow(){ stopServer(); super.onDetachedFromWindow(); }
}
