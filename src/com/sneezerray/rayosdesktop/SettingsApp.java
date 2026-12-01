package com.sneezerray.rayosdesktop;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.List;
import java.util.Set;

public final class SettingsApp {
    private final Context c;
    private final DesktopActivity host;
    private final Prefs prefs;
    private LinearLayout nav;
    private ScrollView content;
    private int initialPage = 0;
    private String query = "";

    private static final String[] NAMES = {
            "System", "Bluetooth & devices", "Network & internet", "Personalization",
            "Apps", "Accounts", "Time & language", "Gaming",
            "Accessibility", "Privacy & security", "Ray OS Update"
    };
    private static final int[] ICONS = {
            GlyphView.MONITOR, GlyphView.BLUETOOTH, GlyphView.WIFI, GlyphView.BRIGHT,
            GlyphView.APPS, GlyphView.USER, GlyphView.CALENDAR, GlyphView.PLAY,
            GlyphView.USER, GlyphView.SHIELD, GlyphView.REFRESH
    };

    public SettingsApp(Context c, DesktopActivity host) { this(c, host, 0); }
    public SettingsApp(Context c, DesktopActivity host, int initialPage) { this.c = c; this.host = host; this.prefs = new Prefs(c); this.initialPage = Math.max(0, initialPage); }

    public View build() {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(Theme.bg(c));

        LinearLayout side = new LinearLayout(c);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(c, 280), LinearLayout.LayoutParams.MATCH_PARENT));
        side.setBackgroundColor(Theme.surface2(c));
        side.setPadding(Theme.dp(c, 18), Theme.dp(c, 18), Theme.dp(c, 12), Theme.dp(c, 12));

        LinearLayout profile = new LinearLayout(c); profile.setOrientation(LinearLayout.HORIZONTAL); profile.setGravity(Gravity.CENTER_VERTICAL);
        ImageView avatar = new ImageView(c); avatar.setImageResource(R.drawable.rayos_app_icon);
        profile.addView(avatar, new LinearLayout.LayoutParams(Theme.dp(c, 48), Theme.dp(c, 48)));
        LinearLayout ptxt = new LinearLayout(c); ptxt.setOrientation(LinearLayout.VERTICAL); LinearLayout.LayoutParams ptlp = new LinearLayout.LayoutParams(0,-2,1f); ptlp.leftMargin=Theme.dp(c,10); ptxt.setLayoutParams(ptlp);
        ptxt.addView(Theme.text(c, "Sneezer Ray", 15, Theme.text(c), Typeface.BOLD));
        ptxt.addView(Theme.text(c, "Ray OS Desktop", 11, Theme.text3(c), 0));
        profile.addView(ptxt); side.addView(profile);

        EditText search = new EditText(c);
        search.setHint("Find a setting"); search.setHintTextColor(Theme.text3(c)); search.setTextColor(Theme.text(c)); search.setSingleLine(true);
        search.setBackground(Theme.rounded(c, Theme.surface(c), 18)); search.setPadding(Theme.dp(c,14),Theme.dp(c,10),Theme.dp(c,14),Theme.dp(c,10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1,-2); slp.topMargin=Theme.dp(c,16); slp.bottomMargin=Theme.dp(c,12); search.setLayoutParams(slp);
        search.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s,int a,int b,int d){} public void onTextChanged(CharSequence s,int a,int b,int d){ query=s.toString().toLowerCase().trim(); buildNav(); } public void afterTextChanged(Editable s){} });
        side.addView(search);

        nav = new LinearLayout(c); nav.setOrientation(LinearLayout.VERTICAL);
        ScrollView navSv = new ScrollView(c); navSv.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f)); navSv.addView(nav); side.addView(navSv);
        root.addView(side);

        content = new ScrollView(c); content.setLayoutParams(new LinearLayout.LayoutParams(0,-1,1f)); content.setBackgroundColor(Theme.bg(c));
        root.addView(content);

        buildNav();
        select(Math.min(initialPage, NAMES.length-1));
        return root;
    }

    private void buildNav() {
        nav.removeAllViews();
        for (int i=0;i<NAMES.length;i++) {
            if (!query.isEmpty() && !NAMES[i].toLowerCase().contains(query)) continue;
            int idx=i;
            LinearLayout item = new LinearLayout(c); item.setOrientation(LinearLayout.HORIZONTAL); item.setGravity(Gravity.CENTER_VERTICAL);
            item.setBackground(Theme.rounded(c, 0x00000000, 10)); item.setPadding(Theme.dp(c,10),Theme.dp(c,10),Theme.dp(c,10),Theme.dp(c,10));
            item.setFocusable(true); item.setClickable(true);
            GlyphView g = new GlyphView(c); g.glyph(ICONS[i]).tint(Theme.text2(c)); item.addView(g, new LinearLayout.LayoutParams(Theme.dp(c,20),Theme.dp(c,20)));
            TextView t = Theme.text(c, NAMES[i], 13, Theme.text(c), 0); LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(0,-2,1f); tlp.leftMargin=Theme.dp(c,12); t.setLayoutParams(tlp); item.addView(t);
            item.setOnClickListener(v->select(idx));
            item.setOnFocusChangeListener((v,f)->v.setBackground(Theme.rounded(c,f?Theme.surface3(c):0x00000000,10)));
            nav.addView(item);
        }
    }

    private void select(int i) {
        content.removeAllViews();
        LinearLayout p = new LinearLayout(c); p.setOrientation(LinearLayout.VERTICAL); p.setPadding(Theme.dp(c,28),Theme.dp(c,22),Theme.dp(c,28),Theme.dp(c,28));
        TextView h = Theme.text(c, NAMES[i], 30, Theme.text(c), Typeface.BOLD); p.addView(h);
        TextView sub = Theme.text(c, "Ray OS Desktop settings", 12, Theme.text3(c), 0); LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-2,-2); slp.bottomMargin=Theme.dp(c,18); sub.setLayoutParams(slp); p.addView(sub);
        switch(i) {
            case 0: system(p); break;
            case 1: bluetooth(p); break;
            case 2: network(p); break;
            case 3: personalization(p); break;
            case 4: apps(p); break;
            case 5: accounts(p); break;
            case 6: time(p); break;
            case 7: gaming(p); break;
            case 8: accessibility(p); break;
            case 9: privacy(p); break;
            case 10: update(p); break;
        }
        content.addView(p);
    }

    private void section(LinearLayout p, String title) {
        TextView t = Theme.text(c, title, 14, Theme.text(c), Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2,-2); lp.topMargin=Theme.dp(c,8); lp.bottomMargin=Theme.dp(c,8); t.setLayoutParams(lp); p.addView(t);
    }
    private View card() { LinearLayout l=new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(Theme.rounded(c,Theme.surface(c),12)); l.setPadding(Theme.dp(c,16),Theme.dp(c,14),Theme.dp(c,16),Theme.dp(c,14)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(c,10); l.setLayoutParams(lp); l.setElevation(Theme.dp(c,1)); return l; }
    private void row(LinearLayout card, String title, String desc, View control) {
        LinearLayout r=new LinearLayout(c); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout txt=new LinearLayout(c); txt.setOrientation(LinearLayout.VERTICAL); LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(0,-2,1f); txt.setLayoutParams(tlp);
        TextView tt=Theme.text(c,title,13,Theme.text(c),Typeface.BOLD); txt.addView(tt);
        if(desc!=null && !desc.isEmpty()){ TextView dd=Theme.text(c,desc,11,Theme.text3(c),0); dd.setSingleLine(false); dd.setMaxLines(3); txt.addView(dd); }
        r.addView(txt); if(control!=null) r.addView(control); ((LinearLayout)card).addView(r);
    }
    private View toggle(boolean on, Runnable onToggle) {
        TextView b = Theme.text(c, on?"On":"Off", 11, on?0xFFFFFFFF:Theme.text(c), Typeface.BOLD);
        b.setBackground(Theme.rounded(c, on?0xFF0067C0:Theme.surface3(c), 14)); b.setPadding(Theme.dp(c,14),Theme.dp(c,8),Theme.dp(c,14),Theme.dp(c,8));
        b.setFocusable(true); b.setClickable(true);
        final boolean[] state={on};
        b.setOnClickListener(v->{ state[0]=!state[0]; b.setText(state[0]?"On":"Off"); b.setTextColor(state[0]?0xFFFFFFFF:Theme.text(c)); b.setBackground(Theme.rounded(c,state[0]?0xFF0067C0:Theme.surface3(c),14)); onToggle.run(); });
        return b;
    }
    private View actionBtn(String text, Runnable r) {
        TextView b=Theme.text(c,text,11,Theme.text(c),Typeface.BOLD); b.setBackground(Theme.rounded(c,Theme.surface3(c),12)); b.setPadding(Theme.dp(c,12),Theme.dp(c,8),Theme.dp(c,12),Theme.dp(c,8));
        b.setFocusable(true); b.setOnClickListener(v->r.run()); return b;
    }
    private void note(LinearLayout p, String text) { TextView t=Theme.text(c,text,11,Theme.text3(c),0); t.setSingleLine(false); t.setMaxLines(5); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(c,10); t.setLayoutParams(lp); p.addView(t); }

    private void system(LinearLayout p) {
        section(p, "Display"); LinearLayout d=(LinearLayout)card(); row(d,"Display resolution","Use Android display settings for system resolution.", actionBtn("Open display settings", ()->open(Settings.ACTION_DISPLAY_SETTINGS))); p.addView(d);
        LinearLayout sound=(LinearLayout)card(); row(sound,"Sound","Adjust system volume and output.",null); SeekBar sb=new SeekBar(c); AudioManager am=(AudioManager)c.getSystemService(Context.AUDIO_SERVICE); int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC); sb.setMax(max); sb.setProgress(am.getStreamVolume(AudioManager.STREAM_MUSIC)); sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){ public void onProgressChanged(SeekBar s,int v,boolean from){ if(from) am.setStreamVolume(AudioManager.STREAM_MUSIC,v,0); } public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){} }); sound.addView(sb); p.addView(sound);
        LinearLayout power=(LinearLayout)card(); row(power,"Power","Sleep/restart/shutdown use supported Android system actions.", actionBtn("Power options", host::showPowerMenu)); p.addView(power);
        LinearLayout weather=(LinearLayout)card(); row(weather,"Weather","Windows-style weather widget location and conditions.",null);
        EditText city=new EditText(c); city.setText(prefs.weatherCity()); city.setHint("City"); city.setSingleLine(true); city.setTextColor(Theme.text(c)); city.setHintTextColor(Theme.text3(c)); city.setBackground(Theme.rounded(c,Theme.surface2(c),8)); city.setPadding(Theme.dp(c,10),Theme.dp(c,8),Theme.dp(c,10),Theme.dp(c,8)); weather.addView(city);
        EditText cond=new EditText(c); cond.setText(prefs.weatherCondition()); cond.setHint("Condition"); cond.setSingleLine(true); cond.setTextColor(Theme.text(c)); cond.setHintTextColor(Theme.text3(c)); cond.setBackground(Theme.rounded(c,Theme.surface2(c),8)); cond.setPadding(Theme.dp(c,10),Theme.dp(c,8),Theme.dp(c,10),Theme.dp(c,8)); LinearLayout.LayoutParams clp2=new LinearLayout.LayoutParams(-1,-2); clp2.topMargin=Theme.dp(c,8); cond.setLayoutParams(clp2); weather.addView(cond);
        EditText temp=new EditText(c); temp.setText(String.valueOf(prefs.weatherTemp())); temp.setHint("Temperature °C"); temp.setSingleLine(true); temp.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED); temp.setTextColor(Theme.text(c)); temp.setHintTextColor(Theme.text3(c)); temp.setBackground(Theme.rounded(c,Theme.surface2(c),8)); temp.setPadding(Theme.dp(c,10),Theme.dp(c,8),Theme.dp(c,10),Theme.dp(c,8)); LinearLayout.LayoutParams tlp2=new LinearLayout.LayoutParams(-1,-2); tlp2.topMargin=Theme.dp(c,8); temp.setLayoutParams(tlp2); weather.addView(temp);
        LinearLayout wbtns=new LinearLayout(c); wbtns.setOrientation(LinearLayout.HORIZONTAL); LinearLayout.LayoutParams wblp=new LinearLayout.LayoutParams(-1,-2); wblp.topMargin=Theme.dp(c,10); wbtns.setLayoutParams(wblp);
        View saveW=actionBtn("Save", ()->{ prefs.weatherCity(city.getText().toString().trim()); prefs.weatherCondition(cond.getText().toString().trim()); try{ prefs.weatherTemp(Integer.parseInt(temp.getText().toString().trim())); }catch(Exception ignored){} prefs.weatherAuto(false); host.refreshWeather(); host.toast("Weather saved"); });
        View autoW=actionBtn("Auto fetch", ()->{ prefs.weatherCity(city.getText().toString().trim()); prefs.weatherAuto(true); WeatherService.fetch(prefs.weatherCity(), (ok,ci,te,co)->{ if(ok){ prefs.weatherCity(ci); prefs.weatherTemp(te); prefs.weatherCondition(co); city.setText(ci); temp.setText(String.valueOf(te)); cond.setText(co); host.refreshWeather(); host.toast("Weather updated"); } else host.toast("Weather unavailable"); }); });
        LinearLayout.LayoutParams sw=new LinearLayout.LayoutParams(-2,-2); sw.rightMargin=Theme.dp(c,8); saveW.setLayoutParams(sw); wbtns.addView(saveW); wbtns.addView(autoW); weather.addView(wbtns); p.addView(weather);
        LinearLayout web=(LinearLayout)card(); row(web,"Web setup","Configure Ray OS Desktop from another device on the same network.", actionBtn("Open web setup", ()->host.showWebSetup()));
        TextView webUrl=Theme.text(c,"http://"+SetupServer.localIp()+":8765",11,Theme.text3(c),0); LinearLayout.LayoutParams wulp=new LinearLayout.LayoutParams(-1,-2); wulp.topMargin=Theme.dp(c,8); webUrl.setLayoutParams(wulp); ((LinearLayout)web).addView(webUrl); p.addView(web);
        LinearLayout about=(LinearLayout)card(); row(about,"About","Ray OS Desktop v1.1.0 • Developed by Sneezer Ray", actionBtn("Device info", ()->open(Settings.ACTION_DEVICE_INFO_SETTINGS))); p.addView(about);
    }
    private void bluetooth(LinearLayout p) {
        LinearLayout b=(LinearLayout)card(); row(b,"Bluetooth","Connect and manage Bluetooth devices. Android TV may limit direct toggles.", actionBtn("Open Bluetooth settings", ()->open(Settings.ACTION_BLUETOOTH_SETTINGS))); p.addView(b);
        LinearLayout dev=(LinearLayout)card(); row(dev,"Devices","Mouse, keyboard, remote and connected accessories.", actionBtn("Open device settings", ()->open(Settings.ACTION_SETTINGS))); p.addView(dev);
    }
    private void network(LinearLayout p) {
        LinearLayout w=(LinearLayout)card(); row(w,"Wi-Fi","View and connect to networks.", actionBtn("Open Wi-Fi settings", ()->open(Settings.ACTION_WIFI_SETTINGS))); p.addView(w);
        LinearLayout n=(LinearLayout)card(); boolean connected = SystemAccess.hasStorageRead(c) || true; row(n,"Network status","Use Android network settings for real connection details.", actionBtn("Network settings", ()->open(Settings.ACTION_WIRELESS_SETTINGS))); p.addView(n);
    }
    private void personalization(LinearLayout p) {
        section(p,"Background");
        LinearLayout bg=(LinearLayout)card(); row(bg,"Wallpaper","Bing/Wikimedia online default when internet available; built-in fallback offline.",null);
        LinearLayout chips=new LinearLayout(c); chips.setOrientation(LinearLayout.HORIZONTAL);
        String[] names={"Default","1","2","3","4"}; for(int i=0;i<names.length;i++){ int idx=i; View b=actionBtn(names[i],()->{ prefs.wallpaper(idx); prefs.putBool("dynamic_wallpaper",false); host.stopDynamicWallpaper(); host.applyWallpaper(); }); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2); lp.rightMargin=Theme.dp(c,6); b.setLayoutParams(lp); chips.addView(b);} bg.addView(chips);
        bg.addView(toggle(prefs.getBool("dynamic_wallpaper",true),()->{ boolean v=!prefs.getBool("dynamic_wallpaper",true); prefs.putBool("dynamic_wallpaper",v); if(v) host.startDynamicWallpaper(); else host.stopDynamicWallpaper(); }));
        SeekBar br=new SeekBar(c); br.setMax(100); br.setProgress(prefs.wallpaperBrightness()); br.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){ public void onProgressChanged(SeekBar s,int v,boolean from){ if(from){ prefs.wallpaperBrightness(v); host.applyWallpaper(); } } public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){} }); bg.addView(br); p.addView(bg);
        section(p,"Screen saver");
        LinearLayout ss=(LinearLayout)card(); row(ss,"Wikimedia screen saver","Shows after idle time.", toggle(prefs.getBool("screensaver_enabled",true), ()->prefs.putBool("screensaver_enabled",!prefs.getBool("screensaver_enabled",true))));
        ss.addView(actionBtn("Idle: "+prefs.getInt("screensaver_minutes",2)+" min (tap to change)", ()->{ int m=prefs.getInt("screensaver_minutes",2); m=m==1?2:m==2?5:m==5?10:1; prefs.putInt("screensaver_minutes",m); host.toast("Screensaver: "+m+" min"); }));
        p.addView(ss);
        section(p,"Theme");
        LinearLayout th=(LinearLayout)card(); row(th,"Theme mode","Dark and light theme for Ray OS Desktop UI.", actionBtn(prefs.theme()==0?"Dark":"Light",()->{ prefs.theme(prefs.theme()==0?1:0); host.recreate(); })); p.addView(th);
    }
    private void apps(LinearLayout p) {
        section(p,"Installed apps");
        for (AppDiscovery.AppInfo app : AppDiscovery.all(c)) {
            LinearLayout a=(LinearLayout)card(); row(a, app.label, app.pkg, actionBtn("Open", ()->host.launchApp(app))); p.addView(a);
        }
    }
    private void accounts(LinearLayout p) {
        LinearLayout a=(LinearLayout)card(); row(a,"User","Local Ray OS profile. Account sync depends on Android/apps installed.", actionBtn("Android accounts", ()->open(Settings.ACTION_SYNC_SETTINGS))); p.addView(a);
    }
    private void time(LinearLayout p) {
        LinearLayout t=(LinearLayout)card(); row(t,"Date & time","Open Android date/time settings for system control.", actionBtn("Open date & time", ()->open(Settings.ACTION_DATE_SETTINGS))); p.addView(t);
        LinearLayout f=(LinearLayout)card(); row(f,"24-hour clock","Ray OS taskbar clock format.", toggle(prefs.clock24(), ()->{ prefs.clock24(!prefs.clock24()); host.refreshClock(); })); p.addView(f);
    }
    private void gaming(LinearLayout p) { LinearLayout g=(LinearLayout)card(); row(g,"Gaming","Controller and game settings depend on installed apps and Android TV support.", actionBtn("Open settings", ()->open(Settings.ACTION_SETTINGS))); p.addView(g); }
    private void accessibility(LinearLayout p) {
        LinearLayout a=(LinearLayout)card(); row(a,"Reduced motion","Reduce animations in Ray OS.", toggle(prefs.reducedMotion(), ()->prefs.reducedMotion(!prefs.reducedMotion()))); p.addView(a);
        LinearLayout v=(LinearLayout)card(); row(v,"Accessibility settings","Open Android accessibility settings.", actionBtn("Open accessibility", ()->open(Settings.ACTION_ACCESSIBILITY_SETTINGS))); p.addView(v);
    }
    private void privacy(LinearLayout p) {
        LinearLayout n=(LinearLayout)card(); row(n,"Notification access", SystemAccess.hasNotificationAccess(c)?"Granted":"Not granted", actionBtn("Open", ()->open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))); p.addView(n);
        LinearLayout s=(LinearLayout)card(); row(s,"Storage/media", SystemAccess.hasStorageRead(c)?"Granted":"Not granted/unknown", actionBtn("App permissions", ()->{ Intent i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS); i.setData(Uri.parse("package:"+c.getPackageName())); openIntent(i); })); p.addView(s);
        LinearLayout l=(LinearLayout)card(); row(l,"Legal & privacy","Developer: Sneezer Ray • sneezerray@gmail.com", actionBtn("View legal", ()->host.showLegalDoc(LegalDocs.DOC_NAMES[0]))); p.addView(l);
        note(p, LegalAcceptanceStore.summary(c));
    }
    private void update(LinearLayout p) {
        LinearLayout u=(LinearLayout)card(); row(u,"Ray OS Update","Current version 1.1.0. Updates are provided as APK releases.", actionBtn("Check device update", ()->open("android.settings.SYSTEM_UPDATE_SETTINGS"))); p.addView(u);
    }

    private void open(String action) { try { c.startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { host.toast("Setting unavailable on this device"); } }
    private void openIntent(Intent i) { try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); } catch (Exception e) { host.toast("Setting unavailable on this device"); } }
}
