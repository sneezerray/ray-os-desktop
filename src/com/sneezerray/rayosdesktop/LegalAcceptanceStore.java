package com.sneezerray.rayosdesktop;
import android.content.Context;
import org.json.JSONObject;
public final class LegalAcceptanceStore {
    private LegalAcceptanceStore(){}
    public static void save(Context c, boolean eula, boolean tos, boolean privacy) {
        Prefs p = new Prefs(c);
        p.putBool("acc_eula", eula); p.putBool("acc_tos", tos); p.putBool("acc_privacy", privacy);
        p.putLong("acc_time", System.currentTimeMillis()); p.put("acc_version", Prefs.LEGAL_VERSION);
    }
    public static String summary(Context c){
        Prefs p=new Prefs(c);
        return "v="+p.get("acc_version","")+" eula="+p.getBool("acc_eula",false)+" tos="+p.getBool("acc_tos",false)+" privacy="+p.getBool("acc_privacy",false)+" time="+p.getLong("acc_time",0L);
    }
}
