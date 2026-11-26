package dev.local.hidesim;
import android.app.Application;
import android.content.SharedPreferences;
import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;
import java.util.concurrent.CopyOnWriteArraySet;

public final class HideSimApp extends Application implements XposedServiceHelper.OnServiceListener {
    static volatile SharedPreferences remote;
    static final CopyOnWriteArraySet<Runnable> listeners=new CopyOnWriteArraySet<>();
    private volatile XposedService current;
    @Override public void onCreate(){super.onCreate();XposedServiceHelper.registerListener(this);}
    @Override public void onServiceBind(XposedService service){
        try {
            SharedPreferences p=service.getRemotePreferences("sim_slots");
            SharedPreferences old=getSharedPreferences("sim_slots",MODE_PRIVATE);
            SharedPreferences.Editor e=p.edit();
            boolean changed=false;
            for(String k:new String[]{"hide0","hide1"}) if(!p.contains(k)&&old.contains(k)){e.putBoolean(k,old.getBoolean(k,false));changed=true;}
            if(changed)e.commit();
            current=service;remote=p;
        } catch(Throwable ignored){remote=null;}
        notifyListeners();
    }
    @Override public void onServiceDied(XposedService service){if(current==service){current=null;remote=null;notifyListeners();}}
    private void notifyListeners(){for(Runnable r:listeners)r.run();}
}
