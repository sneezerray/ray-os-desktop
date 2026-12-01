package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.Arrays;

public class FileExplorerApp {
    private final Context c; private final DesktopActivity host;
    private final LinearLayout content; private File current;
    public FileExplorerApp(Context c, DesktopActivity host){ this.c=c; this.host=host; content=new LinearLayout(c); content.setOrientation(LinearLayout.VERTICAL); }

    public View build(){
        LinearLayout root=new LinearLayout(c); root.setOrientation(LinearLayout.HORIZONTAL); root.setBackgroundColor(0xFF161920);
        LinearLayout nav=new LinearLayout(c); nav.setOrientation(LinearLayout.VERTICAL); nav.setBackgroundColor(0xFF11141B);
        nav.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(c,190), LinearLayout.LayoutParams.MATCH_PARENT));
        nav.setPadding(Theme.dp(c,12),Theme.dp(c,14),Theme.dp(c,12),Theme.dp(c,12));
        nav.addView(Theme.text(c,"File Explorer",16,Theme.TXT,android.graphics.Typeface.BOLD));
        addNav(nav,"Home", Environment.getExternalStorageDirectory());
        addNav(nav,"Downloads", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS));
        addNav(nav,"Documents", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS));
        addNav(nav,"Pictures", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES));
        addNav(nav,"Music", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC));
        addNav(nav,"Videos", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES));
        addNav(nav,"Internal Storage", Environment.getExternalStorageDirectory());
        TextView apps=navBtn("Installed Applications"); apps.setOnClickListener(v->showApps()); nav.addView(apps);
        root.addView(nav);

        LinearLayout main=new LinearLayout(c); main.setOrientation(LinearLayout.VERTICAL);
        main.setLayoutParams(new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.MATCH_PARENT,1f));
        LinearLayout toolbar=new LinearLayout(c); toolbar.setOrientation(LinearLayout.HORIZONTAL); toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(Theme.dp(c,12),Theme.dp(c,10),Theme.dp(c,12),Theme.dp(c,10)); toolbar.setBackgroundColor(0xFF1C2029);
        toolbar.addView(toolBtn("Up", v->{ if(current!=null && current.getParentFile()!=null) open(current.getParentFile()); }));
        toolbar.addView(toolBtn("Refresh", v->{ if(current!=null) open(current); }));
        toolbar.addView(toolBtn("New folder", v->{ if(current!=null){ File nf=new File(current,"New folder"); if(!nf.exists()) nf.mkdirs(); open(current);} }));
        main.addView(toolbar);
        ScrollView sv=new ScrollView(c); sv.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));
        content.setPadding(Theme.dp(c,14),Theme.dp(c,12),Theme.dp(c,14),Theme.dp(c,12)); sv.addView(content); main.addView(sv);
        root.addView(main);
        open(Environment.getExternalStorageDirectory());
        return root;
    }

    private void addNav(LinearLayout nav,String name,File dir){ TextView t=navBtn(name); t.setOnClickListener(v->open(dir)); nav.addView(t); }
    private TextView navBtn(String s){ TextView t=Theme.text(c,s,12,Theme.TXT2,0); t.setPadding(Theme.dp(c,10),Theme.dp(c,10),Theme.dp(c,10),Theme.dp(c,10)); t.setBackground(Theme.rounded(c,0xFF1C2029,12)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(c,6); t.setLayoutParams(lp); t.setFocusable(true); t.setOnClickListener(null); return t; }
    private View toolBtn(String s, View.OnClickListener l){ TextView t=Theme.text(c,s,11,Theme.TXT,android.graphics.Typeface.BOLD); t.setBackground(Theme.rounded(c,0xFF2A303B,12)); t.setPadding(Theme.dp(c,10),Theme.dp(c,7),Theme.dp(c,10),Theme.dp(c,7)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2); lp.rightMargin=Theme.dp(c,8); t.setLayoutParams(lp); t.setOnClickListener(l); return t; }

    private void open(File dir){
        current=dir; content.removeAllViews();
        content.addView(Theme.text(c, dir==null?"Unavailable":dir.getAbsolutePath(), 12, Theme.TXT3, 0));
        if(dir==null || !dir.exists() || !dir.canRead()){
            content.addView(msg("This location is unavailable or permission is required. Use Android settings to grant file access."));
            content.addView(toolBtn("Open system settings", v->{ try{ c.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }catch(Exception ignored){} }));
            return;
        }
        File[] files = dir.listFiles();
        if(files==null){ content.addView(msg("Unable to read this folder. Android scoped storage may restrict access.")); return; }
        Arrays.sort(files,(a,b)->{ if(a.isDirectory()!=b.isDirectory()) return a.isDirectory()?-1:1; return a.getName().compareToIgnoreCase(b.getName()); });
        for(File f: files){
            LinearLayout row=new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Theme.rounded(c,0xFF1C2029,12)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(c,6); row.setLayoutParams(lp);
            row.setPadding(Theme.dp(c,10),Theme.dp(c,8),Theme.dp(c,10),Theme.dp(c,8));
            GlyphView g=new GlyphView(c); g.glyph(f.isDirectory()?GlyphView.FOLDER:GlyphView.FILE).tint(f.isDirectory()?Theme.YELLOW:Theme.TXT2); row.addView(g,new LinearLayout.LayoutParams(Theme.dp(c,22),Theme.dp(c,22)));
            TextView name=Theme.text(c,f.getName(),12,Theme.TXT,0); LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1f); np.leftMargin=Theme.dp(c,10); name.setLayoutParams(np); row.addView(name);
            row.addView(Theme.text(c,f.isDirectory()?"Folder":(f.length()/1024)+" KB",10,Theme.TXT3,0));
            row.setOnClickListener(v->{
                if(f.isDirectory()) open(f);
                else if(f.getName().toLowerCase().endsWith(".apk")) installApk(f);
                else openFile(f);
            });
            row.setFocusable(true);
            content.addView(row);
        }
        if(files.length==0) content.addView(msg("This folder is empty."));
    }

    private void showApps(){
        content.removeAllViews(); content.addView(Theme.text(c,"Installed Applications",14,Theme.TXT,android.graphics.Typeface.BOLD));
        for(AppDiscovery.AppInfo app: AppDiscovery.all(c)){
            LinearLayout row=new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Theme.rounded(c,0xFF1C2029,12)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=Theme.dp(c,6); row.setLayoutParams(lp);
            row.setPadding(Theme.dp(c,10),Theme.dp(c,8),Theme.dp(c,10),Theme.dp(c,8));
            android.widget.ImageView iv=new android.widget.ImageView(c); iv.setImageDrawable(app.icon); row.addView(iv,new LinearLayout.LayoutParams(Theme.dp(c,24),Theme.dp(c,24)));
            TextView t=Theme.text(c,app.label,12,Theme.TXT,0); LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1f); tp.leftMargin=Theme.dp(c,10); t.setLayoutParams(tp); row.addView(t);
            row.addView(Theme.text(c,app.pkg,9,Theme.TXT3,0));
            row.setOnClickListener(v->host.launchApp(app));
            content.addView(row);
        }
    }

    private View msg(String s){ TextView t=Theme.text(c,s,12,Theme.TXT2,0); t.setSingleLine(false); t.setMaxLines(5); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=Theme.dp(c,12); t.setLayoutParams(lp); return t; }

    private void openFile(File f){
        try{
            Intent i=new Intent(Intent.ACTION_VIEW);
            String name=f.getName().toLowerCase();
            String type="*/*";
            if(name.endsWith(".png")||name.endsWith(".jpg")||name.endsWith(".jpeg")) type="image/*";
            else if(name.endsWith(".mp4")||name.endsWith(".mkv")) type="video/*";
            else if(name.endsWith(".mp3")||name.endsWith(".wav")) type="audio/*";
            else if(name.endsWith(".txt")||name.endsWith(".xml")||name.endsWith(".json")) type="text/plain";
            i.setDataAndType(Uri.fromFile(f), type); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        }catch(Exception e){ host.toast("Cannot open file: "+e.getMessage()); }
    }
    private void installApk(File f){
        try{
            Intent i=new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.fromFile(f), "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(i);
        }catch(Exception e){ host.toast("Cannot open APK installer: "+e.getMessage()); }
    }
}
