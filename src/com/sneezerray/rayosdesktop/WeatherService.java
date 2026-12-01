package com.sneezerray.rayosdesktop;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class WeatherService {
    public interface Callback { void onResult(boolean ok, String city, int tempC, String condition); }
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private WeatherService() {}

    public static void fetch(String cityQuery, Callback cb) {
        EXEC.execute(() -> {
            boolean ok=false; String city=cityQuery==null?"":cityQuery.trim(); int temp=22; String cond="";
            try {
                if(city.isEmpty()) city="Nairobi";
                String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(city,"UTF-8")+"&count=1&language=en&format=json";
                JSONObject geo = new JSONObject(readText(geoUrl));
                JSONArray results = geo.optJSONArray("results");
                if(results!=null && results.length()>0){
                    JSONObject r=results.getJSONObject(0);
                    double lat=r.optDouble("latitude"); double lon=r.optDouble("longitude");
                    city=r.optString("name", city);
                    String wUrl="https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,weather_code&timezone=auto";
                    JSONObject w=new JSONObject(readText(wUrl));
                    JSONObject cur=w.optJSONObject("current");
                    if(cur!=null){ temp=(int)Math.round(cur.optDouble("temperature_2m", temp)); cond=codeToText(cur.optInt("weather_code", -1)); ok=true; }
                }
            } catch(Exception ignored){}
            boolean fOk=ok; String fCity=city; int fTemp=temp; String fCond=cond;
            MAIN.post(() -> cb.onResult(fOk,fCity,fTemp,fCond));
        });
    }

    private static String codeToText(int code){
        if(code==0) return "Clear";
        if(code==1||code==2) return "Partly cloudy";
        if(code==3) return "Cloudy";
        if(code==45||code==48) return "Fog";
        if(code>=51&&code<=57) return "Drizzle";
        if(code>=61&&code<=67) return "Rain";
        if(code>=71&&code<=77) return "Snow";
        if(code>=80&&code<=82) return "Showers";
        if(code>=95) return "Thunderstorm";
        return "Conditions";
    }

    private static String readText(String urlStr) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(urlStr).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent","RayOSDesktop/1.0");
        InputStream is=c.getInputStream(); ByteArrayOutputStream bos=new ByteArrayOutputStream();
        byte[] buf=new byte[4096]; int n; while((n=is.read(buf))>0) bos.write(buf,0,n);
        is.close(); c.disconnect(); return bos.toString("UTF-8");
    }
}
