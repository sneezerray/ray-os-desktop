package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.net.*;
import java.util.*;

public class SetupServer {
    public interface Callback { void onApplied(); }
    private final Context c; private final Prefs prefs; private final Callback cb;
    private ServerSocket server; private Thread thread; private volatile boolean running;
    private final Handler main = new Handler(Looper.getMainLooper());
    public SetupServer(Context c, Prefs prefs, Callback cb){ this.c=c; this.prefs=prefs; this.cb=cb; }
    public void start(){
        if(running) return; running=true;
        thread=new Thread(() -> {
            try { server=new ServerSocket(8765);
                while(running){ Socket s=server.accept(); handle(s); }
            } catch(Exception ignored){ running=false; }
        }); thread.start();
    }
    public void stop(){ running=false; try{ if(server!=null) server.close(); }catch(Exception ignored){} }
    public boolean isRunning(){ return running; }

    private void handle(Socket s){
        try {
            BufferedReader br=new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
            String line=br.readLine(); if(line==null){ s.close(); return; }
            String[] p=line.split(" "); String method=p.length>0?p[0]:"GET"; String path=p.length>1?p[1]:"/";
            int len=0; String h; while((h=br.readLine())!=null && !h.isEmpty()){ String hl=h.toLowerCase(); if(hl.startsWith("content-length:")) len=Integer.parseInt(h.split(":")[1].trim()); }
            char[] buf=new char[Math.max(0,len)]; int r=0; while(r<len){ int n=br.read(buf,r,len-r); if(n<0) break; r+=n; }
            String body=new String(buf,0,Math.max(0,r));
            if("/api/apply".equals(path) && "POST".equalsIgnoreCase(method)) { apply(body); respondJson(s, "{\"ok\":true}"); }
            else if("/api/state".equals(path)) { respondJson(s, stateJson()); }
            else respond(s,page());
        } catch(Exception ignored){ try{s.close();}catch(Exception ignored2){} }
    }

    private void apply(String body){
        Map<String,String> m=parse(body);
        if(m.containsKey("theme")) prefs.theme("light".equals(m.get("theme"))?1:0);
        if(m.containsKey("wallpaper")) { try{ prefs.wallpaper(Integer.parseInt(m.get("wallpaper"))); }catch(Exception ignored){} }
        prefs.putBool("dynamic_wallpaper", "1".equals(m.get("dynamic_wallpaper")));
        if(m.containsKey("brightness")) try{ prefs.wallpaperBrightness(Integer.parseInt(m.get("brightness"))); }catch(Exception ignored){}
        if(m.containsKey("weather_city")) prefs.weatherCity(dec(m.get("weather_city")));
        if(m.containsKey("weather_temp")) try{ prefs.weatherTemp((int)Math.round(Double.parseDouble(m.get("weather_temp")))); }catch(Exception ignored){}
        if(m.containsKey("weather_cond")) prefs.weatherCondition(dec(m.get("weather_cond")));
        prefs.weatherAuto("1".equals(m.get("weather_auto")));
        prefs.clock24("1".equals(m.get("clock24")));
        prefs.showDate("1".equals(m.get("show_date")));
        if(m.containsKey("taskbar_pos")) try{ prefs.taskbarPos(Integer.parseInt(m.get("taskbar_pos"))); }catch(Exception ignored){}
        prefs.reducedMotion("1".equals(m.get("reduced_motion")));
        prefs.putBool("screensaver_enabled", "1".equals(m.get("screensaver_enabled")));
        if(m.containsKey("screensaver_minutes")) try{ prefs.putInt("screensaver_minutes", Integer.parseInt(m.get("screensaver_minutes"))); }catch(Exception ignored){}
        prefs.autoStart("1".equals(m.get("autostart")));
        prefs.putBool("web_setup_done", true);
        main.post(() -> { if(cb!=null) cb.onApplied(); });
    }

    private String stateJson(){
        return "{"
            +"\"theme\":\""+(prefs.theme()==1?"light":"dark")+"\","
            +"\"wallpaper\":"+prefs.wallpaper()+","
            +"\"dynamic_wallpaper\":"+(prefs.getBool("dynamic_wallpaper",true)?"1":"0")+","
            +"\"brightness\":"+prefs.wallpaperBrightness()+","
            +"\"weather_city\":\""+escJs(prefs.weatherCity())+"\","
            +"\"weather_temp\":"+prefs.weatherTemp()+","
            +"\"weather_cond\":\""+escJs(prefs.weatherCondition())+"\","
            +"\"weather_auto\":"+(prefs.weatherAuto()?"1":"0")+","
            +"\"clock24\":"+(prefs.clock24()?"1":"0")+","
            +"\"show_date\":"+(prefs.showDate()?"1":"0")+","
            +"\"taskbar_pos\":"+prefs.taskbarPos()+","
            +"\"reduced_motion\":"+(prefs.reducedMotion()?"1":"0")+","
            +"\"screensaver_enabled\":"+(prefs.getBool("screensaver_enabled",true)?"1":"0")+","
            +"\"screensaver_minutes\":"+prefs.getInt("screensaver_minutes",2)+","
            +"\"autostart\":"+(prefs.autoStart()?"1":"0")
            +"}";
    }

    private Map<String,String> parse(String body){
        Map<String,String> m=new HashMap<>(); if(body==null||body.isEmpty()) return m;
        for(String part: body.split("&")){ String[] kv=part.split("=",2); if(kv.length==2) m.put(dec(kv[0]), dec(kv[1])); }
        return m;
    }
    private static String dec(String s){ try{ return URLDecoder.decode(s,"UTF-8"); }catch(Exception e){ return s==null?"":s; } }
    private static String esc(String s){ if(s==null) return ""; return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;"); }
    private static String escJs(String s){ if(s==null) return ""; return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n"," "); }

    private String page(){
        String ip=localIp();
        return "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
        +"<title>Ray OS Desktop Setup</title><style>"
        +":root{--bg:#f3f3f3;--card:#ffffff;--text:#1a1a1a;--muted:#616161;--line:#e5e5e5;--accent:#0067c0;--accent2:#005da6;--surface:#fafafa}"
        +"*{box-sizing:border-box}body{margin:0;font-family:'Segoe UI Variable','Segoe UI',system-ui,sans-serif;background:linear-gradient(180deg,#f7f7f7,#efefef);color:var(--text)}"
        +".shell{max-width:1040px;margin:0 auto;padding:24px}.hero{display:flex;gap:16px;align-items:center;margin-bottom:18px}.logo{width:48px;height:48px;border-radius:10px;background:linear-gradient(135deg,#0078d4,#60cdff);display:flex;align-items:center;justify-content:center;color:#fff;font-weight:700;font-size:20px}"
        +"h1{margin:0;font-size:34px;font-weight:600;letter-spacing:-.02em} .sub{color:var(--muted);margin-top:4px}"
        +".grid{display:grid;grid-template-columns:280px 1fr;gap:16px}@media(max-width:860px){.grid{grid-template-columns:1fr}}"
        +".nav{background:var(--card);border:1px solid var(--line);border-radius:8px;padding:8px;position:sticky;top:16px;height:fit-content}"
        +".nav button{width:100%;text-align:left;padding:10px 12px;border:0;background:transparent;border-radius:6px;font-size:14px;color:var(--text);cursor:pointer}"
        +".nav button.active,.nav button:hover{background:#eaf4fd;color:var(--accent)}"
        +".card{background:var(--card);border:1px solid var(--line);border-radius:8px;padding:20px;margin-bottom:14px;box-shadow:0 1px 2px rgba(0,0,0,.03)}"
        +"h2{margin:0 0 4px;font-size:20px;font-weight:600} p{margin:0 0 14px;color:var(--muted);font-size:14px}"
        +".field{margin-bottom:14px}.label{display:block;font-size:13px;margin-bottom:6px;font-weight:600}.hint{font-size:12px;color:var(--muted);margin-top:4px}"
        +"input[type=text],input[type=number],select{width:100%;padding:10px 12px;border:1px solid #cfcfcf;border-radius:4px;font-size:14px;background:#fff;color:var(--text)}"
        +"input:focus,select:focus{outline:2px solid #99c9ee;border-color:var(--accent)}"
        +".row{display:grid;grid-template-columns:1fr 1fr;gap:12px}@media(max-width:640px){.row{grid-template-columns:1fr}}"
        +".toggle{display:flex;align-items:center;justify-content:space-between;padding:12px 0;border-bottom:1px solid #f0f0f0}.toggle:last-child{border-bottom:0}"
        +".toggle .ttext{font-size:14px}.toggle .tdesc{font-size:12px;color:var(--muted);margin-top:2px}"
        +".switch{position:relative;width:44px;height:24px;flex:0 0 44px}.switch input{opacity:0;width:0;height:0}.slider{position:absolute;cursor:pointer;inset:0;background:#c8c8c8;border-radius:24px;transition:.2s}.slider:before{content:'';position:absolute;height:18px;width:18px;left:3px;top:3px;background:#fff;border-radius:50%;transition:.2s;box-shadow:0 1px 2px rgba(0,0,0,.2)}.switch input:checked+.slider{background:var(--accent)}.switch input:checked+.slider:before{transform:translateX(20px)}"
        +".actions{display:flex;gap:10px;align-items:center;position:sticky;bottom:0;background:rgba(243,243,243,.92);backdrop-filter:blur(8px);padding:14px 0;margin-top:8px}"
        +".btn{border:1px solid #bdbdbd;background:#fff;color:var(--text);padding:10px 18px;border-radius:4px;font-size:14px;cursor:pointer}.btn.primary{background:var(--accent);color:#fff;border-color:var(--accent)}.btn.primary:hover{background:var(--accent2)}"
        +".status{font-size:13px;color:var(--muted)} .ok{color:#0f7b0f} .pill{display:inline-block;padding:4px 10px;border-radius:99px;background:#eaf4fd;color:var(--accent);font-size:12px;margin-bottom:10px}"
        +"</style></head><body><div class='shell'>"
        +"<div class='hero'><div class='logo'>R</div><div><h1>Ray OS Desktop Settings</h1><div class='sub'>Local web setup at http://"+ip+":8765 &middot; same network as your TV</div></div></div>"
        +"<div class='grid'><div class='nav'><button class='active' onclick=\"show('appearance',this)\">Appearance</button><button onclick=\"show('weather',this)\">Weather</button><button onclick=\"show('system',this)\">System</button><button onclick=\"show('about',this)\">About</button></div><div>"
        +"<div id='appearance' class='page'><div class='card'><div class='pill'>Appearance</div><h2>Theme and wallpaper</h2><p>Customize how Ray OS Desktop looks on your TV.</p>"
        +"<div class='field'><label class='label'>Theme</label><select id='theme'><option value='dark'>Dark</option><option value='light'>Light</option></select></div>"
        +"<div class='field'><label class='label'>Wallpaper</label><select id='wallpaper'><option value='0'>Default</option><option value='1'>Wallpaper 1</option><option value='2'>Wallpaper 2</option><option value='3'>Wallpaper 3</option><option value='4'>Wallpaper 4</option></select></div>"
        +"<div class='toggle'><div><div class='ttext'>Dynamic wallpaper</div><div class='tdesc'>Use online Bing/Wikimedia wallpapers when available</div></div><label class='switch'><input id='dynamic_wallpaper' type='checkbox'><span class='slider'></span></label></div>"
        +"<div class='field' style='margin-top:14px'><label class='label'>Wallpaper brightness</label><input id='brightness' type='number' min='20' max='100'></div></div></div>"
        +"<div id='weather' class='page' style='display:none'><div class='card'><div class='pill'>Weather</div><h2>Weather widget</h2><p>Set the location and conditions shown in Ray OS Desktop.</p>"
        +"<div class='toggle'><div><div class='ttext'>Auto fetch weather</div><div class='tdesc'>Fetch weather from the internet when available</div></div><label class='switch'><input id='weather_auto' type='checkbox'><span class='slider'></span></label></div>"
        +"<div class='field'><label class='label'>City</label><input id='weather_city' type='text' placeholder='Nairobi'></div>"
        +"<div class='row'><div class='field'><label class='label'>Temperature (°C)</label><input id='weather_temp' type='number'></div><div class='field'><label class='label'>Condition</label><input id='weather_cond' type='text' placeholder='Partly cloudy'></div></div></div></div>"
        +"<div id='system' class='page' style='display:none'><div class='card'><div class='pill'>System</div><h2>System preferences</h2><p>Configure taskbar, clock, motion, and startup behavior.</p>"
        +"<div class='toggle'><div><div class='ttext'>24-hour clock</div><div class='tdesc'>Show time in 24-hour format</div></div><label class='switch'><input id='clock24' type='checkbox'><span class='slider'></span></label></div>"
        +"<div class='toggle'><div><div class='ttext'>Show date</div><div class='tdesc'>Display date in taskbar</div></div><label class='switch'><input id='show_date' type='checkbox'><span class='slider'></span></label></div>"
        +"<div class='toggle'><div><div class='ttext'>Reduced motion</div><div class='tdesc'>Minimize animations</div></div><label class='switch'><input id='reduced_motion' type='checkbox'><span class='slider'></span></label></div>"
        +"<div class='toggle'><div><div class='ttext'>Screen saver</div><div class='tdesc'>Enable Wikimedia screen saver when idle</div></div><label class='switch'><input id='screensaver_enabled' type='checkbox'><span class='slider'></span></label></div>"
        +"<div class='toggle'><div><div class='ttext'>Start on boot</div><div class='tdesc'>Launch Ray OS Desktop after device boot</div></div><label class='switch'><input id='autostart' type='checkbox'><span class='slider'></span></label></div>"
        +"<div class='row' style='margin-top:14px'><div class='field'><label class='label'>Taskbar position</label><select id='taskbar_pos'><option value='0'>Bottom</option><option value='1'>Top</option></select></div><div class='field'><label class='label'>Screen saver minutes</label><input id='screensaver_minutes' type='number' min='1' max='30'></div></div></div></div>"
        +"<div id='about' class='page' style='display:none'><div class='card'><div class='pill'>About</div><h2>Ray OS Desktop</h2><p>Windows-style Android TV launcher developed by Sneezer Ray.</p>"
        +"<div class='field'><label class='label'>Setup address</label><input type='text' value='http://"+ip+":8765' readonly></div>"
        +"<div class='field'><label class='label'>Developer</label><input type='text' value='Sneezer Ray (sneezerray@gmail.com)' readonly></div>"
        +"<p class='hint'>All settings on this page are applied directly to the TV over your local network.</p></div></div>"
        +"<div class='actions'><button class='btn primary' onclick='save()'>Save changes</button><button class='btn' onclick='load()'>Reload</button><span id='status' class='status'></span></div>"
        +"</div></div></div>"
        +"<script>"
        +"function show(id,btn){document.querySelectorAll('.page').forEach(p=>p.style.display='none');document.getElementById(id).style.display='block';document.querySelectorAll('.nav button').forEach(b=>b.classList.remove('active'));btn.classList.add('active');}"
        +"function g(id){return document.getElementById(id)} function gv(id){var e=g(id); return e.type==='checkbox'?(e.checked?'1':'0'):e.value}"
        +"function sv(id,v){var e=g(id); if(e.type==='checkbox') e.checked=(v==1||v===true||v==='1'); else e.value=v}"
        +"async function load(){try{const r=await fetch('/api/state'); const s=await r.json(); Object.keys(s).forEach(k=>{if(g(k)) sv(k,s[k])}); st('Loaded current settings');}catch(e){st('Could not load settings');}}"
        +"async function save(){st('Saving...'); const keys=['theme','wallpaper','dynamic_wallpaper','brightness','weather_city','weather_temp','weather_cond','weather_auto','clock24','show_date','taskbar_pos','reduced_motion','screensaver_enabled','screensaver_minutes','autostart'];"
        +"const body=keys.map(k=>encodeURIComponent(k)+'='+encodeURIComponent(gv(k))).join('&');"
        +"try{const r=await fetch('/api/apply',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body}); const j=await r.json(); st(j.ok?'Saved to TV':'Save failed',j.ok);}catch(e){st('Save failed');}}"
        +"function st(m,ok){var e=g('status'); e.textContent=m; e.className='status'+(ok?' ok':'');}"
        +"load();"
        +"</script></body></html>";
    }

    private void respond(Socket s, String body) throws Exception { respondWith(s,"200 OK","text/html; charset=utf-8", body.getBytes("UTF-8")); }
    private void respondJson(Socket s, String body) throws Exception { respondWith(s,"200 OK","application/json; charset=utf-8", body.getBytes("UTF-8")); }
    private void respondWith(Socket s, String code, String type, byte[] b) throws Exception {
        OutputStream os=s.getOutputStream();
        String hdr="HTTP/1.1 "+code+"\r\nContent-Type: "+type+"\r\nContent-Length: "+b.length+"\r\nConnection: close\r\nAccess-Control-Allow-Origin: *\r\n\r\n";
        os.write(hdr.getBytes("UTF-8")); os.write(b); os.flush(); s.close();
    }

    public static String localIp(){
        try { for(NetworkInterface ni: Collections.list(NetworkInterface.getNetworkInterfaces())){
            for(InetAddress a: Collections.list(ni.getInetAddresses())){
                if(!a.isLoopbackAddress() && a instanceof Inet4Address) return a.getHostAddress();
            }
        }} catch(Exception ignored){}
        return "192.168.8.3";
    }
}
