package com.sneezerray.rayosdesktop;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.util.HashMap; import java.util.Map;
public final class SoundFx {
    private static SoundPool pool; private static final Map<String,Integer> ids=new HashMap<>(); private static boolean loaded;
    public static void init(Context c){
        if(loaded) return; loaded=true;
        AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        pool=new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(aa).build();
        try{ ids.put("notify", pool.load(c.getAssets().openFd("sounds/notify.wav"),1)); }catch(Exception ignored){}
        try{ ids.put("success", pool.load(c.getAssets().openFd("sounds/success.wav"),1)); }catch(Exception ignored){}
        try{ ids.put("error", pool.load(c.getAssets().openFd("sounds/error.wav"),1)); }catch(Exception ignored){}
        try{ ids.put("confirm", pool.load(c.getAssets().openFd("sounds/confirm.wav"),1)); }catch(Exception ignored){}
    }
    public static void play(Context c,String name){ init(c); Integer id=ids.get(name); if(pool!=null && id!=null) pool.play(id,1,1,1,0,1f); }
}
