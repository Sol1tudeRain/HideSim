package dev.local.hidesim;

import android.telephony.TelephonyManager;
import android.telephony.SubscriptionManager;
import android.telephony.SubscriptionInfo;
import java.util.*;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedInterface;
import android.content.SharedPreferences;
import android.util.Log;
import java.lang.reflect.Method;

public final class Hooks extends XposedModule {
    private boolean h0,h1;
    private boolean initialized;
    private final ThreadLocal<Boolean> internal = new ThreadLocal<>();
    private final Map<Integer,Integer> slots = new java.util.concurrent.ConcurrentHashMap<>();
    private boolean hidden(int s) { return s==0 ? h0 : s==1 && h1; }
    private boolean bypass() { return Boolean.TRUE.equals(internal.get()); }
    private int slotOf(int sub) {
        if(sub<0) return -1;
        Integer known=slots.get(sub);
        boolean previous=bypass(); internal.set(true);
        try { int s=SubscriptionManager.getSlotIndex(sub); if(s>=0){slots.put(sub,s);return s;} return known==null?-1:known; }
        catch(Throwable ignored){return known==null?-1:known;} finally {internal.set(previous);}
    }
    private int defaultSlot() {
        boolean previous=bypass(); internal.set(true);
        try{return slotOf(SubscriptionManager.getDefaultSubscriptionId());}catch(Throwable t){return -1;}finally{internal.set(previous);}
    }
    private int managerSlot(Object tm) {
        boolean previous=bypass(); internal.set(true);
        try {
            try { Object phone=call(tm,"getPhoneId"); if(phone instanceof Integer && (Integer)phone>=0 && (Integer)phone<2)return (Integer)phone; } catch(Throwable ignored){}
            Object id=call(tm,"getSubscriptionId"); return slotOf((Integer)id);
        } catch(Throwable ignored) { return defaultSlot(); }
        finally { internal.set(previous); }
    }
    private boolean managerHidden(Object tm) { return hidden(managerSlot(tm)) || (h0&&h1); }
    private static Object call(Object o,String name) throws Throwable {
        for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass()){
            try { Method m=c.getDeclaredMethod(name); m.setAccessible(true); return m.invoke(o); }
            catch(NoSuchMethodException ignored){}
        }
        throw new NoSuchMethodException(name);
    }
    private static final class Param {
        final Object thisObject; final Object[] args; final Method method;
        Object result; boolean replaced;
        Param(XposedInterface.Chain c,Method m){thisObject=c.getThisObject();args=c.getArgs().toArray();method=m;}
        Object getResult(){return result;}
        void setResult(Object r){result=r;replaced=true;}
    }
    private interface Action {void run(Param p) throws Throwable;}
    private int installed;
    private void attach(Class<?> c,String name,Action action,boolean after) {
        try {
            for(Method m:c.getDeclaredMethods()) if(m.getName().equals(name)){
                try {
                    hook(m).intercept(chain->{
                        if(bypass())return chain.proceed();
                        Param p=new Param(chain,m);
                        if(after)p.result=chain.proceed();
                        try{action.run(p);}catch(Throwable ignored){return after?p.result:chain.proceed();}
                        return after||p.replaced?p.result:chain.proceed();
                    });
                    installed++;
                }catch(Throwable ignored){}
            }
        }catch(Throwable ignored){}
    }
    private void before(Class<?> c,String name,Action a){attach(c,name,a,false);}
    private void after(Class<?> c,String name,Action a){attach(c,name,a,true);}
    private boolean firstInt(Param p){return p.args.length>0 && p.args[0] instanceof Integer;}
    private int first(Param p){return (Integer)p.args[0];}
    private int slotArg(Param p){return firstInt(p)?first(p):managerSlot(p.thisObject);}
    private void remember(SubscriptionInfo info){if(info!=null){if(info.getSimSlotIndex()>=0)slots.put(info.getSubscriptionId(),info.getSimSlotIndex());}}
    private List<?> filter(List<?> list) {
        ArrayList<Object> out=new ArrayList<>();
        for(Object o:list){if(o instanceof SubscriptionInfo){SubscriptionInfo info=(SubscriptionInfo)o;remember(info);if(h0&&h1 || hidden(info.getSimSlotIndex()) || subHidden(info.getSubscriptionId()))continue;}out.add(o);}return out;
    }
    private boolean subHidden(int id){return hidden(slotOf(id)) || (h0&&h1&&id>=0);}
    @Override public synchronized void onPackageReady(PackageReadyParam lp) {
        // LSPosed alone selects the target processes. Avoid duplicate hooks in a shared process.
        if(initialized)return;
        initialized=true;
        try { SharedPreferences p=getRemotePreferences("sim_slots"); h0=p.getBoolean("hide0",false); h1=p.getBoolean("hide1",false); } catch(Throwable t){log(Log.WARN,"HideSim","Remote preferences unavailable",t);return;}
        log(Log.INFO,"HideSim","v1.3.0 package="+lp.getPackageName()+" hide0="+h0+" hide1="+h1);
        if(!h0&&!h1)return;
        Class<?> tm=TelephonyManager.class, sm=SubscriptionManager.class;
        before(tm,"getSimState",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(TelephonyManager.SIM_STATE_ABSENT);});
        before(tm,"getSimCardState",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(TelephonyManager.SIM_STATE_ABSENT);});
        before(tm,"getSimApplicationState",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(0);});
        before(tm,"hasIccCard",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(false);});
        for(String name:new String[]{"getSimOperator","getSimOperatorNumeric","getSimOperatorName","getSimCountryIso","getNetworkOperator","getNetworkOperatorName"}) {
            before(tm,name,x->{if(firstInt(x)?subHidden(first(x)):managerHidden(x.thisObject))x.setResult("");});
        }
        before(tm,"getNetworkCountryIso",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult("");});
        for(String name:new String[]{"getSimOperatorNumericForPhone","getSimOperatorNameForPhone","getSimCountryIsoForPhone","getNetworkOperatorForPhone","getNetworkCountryIsoForPhone","getNetworkOperatorNameForPhone"}) {
            before(tm,name,x->{if(hidden(slotArg(x)))x.setResult("");});
        }
        for(String name:new String[]{"getSubscriberId","getSimSerialNumber","getLine1Number","getMsisdn","getVoiceMailNumber","getGroupIdLevel1","getIccAuthentication","getNai"}) {
            before(tm,name,x->{if(firstInt(x)?subHidden(first(x)):managerHidden(x.thisObject))x.setResult(null);});
        }
        for(String name:new String[]{"getSimCarrierId","getSimSpecificCarrierId","getCarrierIdFromSimMccMnc"})before(tm,name,x->{if(managerHidden(x.thisObject))x.setResult(-1);});
        before(tm,"getSimCarrierIdName",x->{if(managerHidden(x.thisObject))x.setResult(null);});
        before(tm,"getSimSpecificCarrierIdName",x->{if(managerHidden(x.thisObject))x.setResult(null);});
        for(String name:new String[]{"getActiveSubscriptionInfoList","getCompleteActiveSubscriptionInfoList","getAllSubscriptionInfoList","getAvailableSubscriptionInfoList","getAccessibleSubscriptionInfoList","getOpportunisticSubscriptions","getSubscriptionsInGroup"})after(sm,name,x->{if(x.getResult() instanceof List)x.setResult(filter((List<?>)x.getResult()));});
        for(String name:new String[]{"getActiveSubscriptionInfo","getActiveSubscriptionInfoForSimSlotIndex"})after(sm,name,x->{if(x.getResult() instanceof SubscriptionInfo){SubscriptionInfo info=(SubscriptionInfo)x.getResult();remember(info);if(h0&&h1 || hidden(info.getSimSlotIndex()) || subHidden(info.getSubscriptionId()))x.setResult(null);}});
        for(String name:new String[]{"getActiveSubscriptionIdList","getActiveSubIdList"})after(sm,name,x->{if(x.getResult() instanceof int[]){int[] a=(int[])x.getResult();x.setResult(Arrays.stream(a).filter(id->!subHidden(id)).toArray());}});
        after(sm,"getActiveSubscriptionInfoCount",x->{
            if(h0&&h1){x.setResult(0);return;}
            boolean old=bypass();internal.set(true);try{
                Object r=call(x.thisObject,"getActiveSubscriptionInfoList");
                if(r instanceof List)x.setResult(filter((List<?>)r).size());
            }catch(Throwable ignored){}finally{internal.set(old);}
        });
        before(sm,"getActiveSubscriptionInfoForSimSlotIndex",x->{if(firstInt(x)&&hidden(first(x)))x.setResult(null);});
        before(sm,"getActiveSubscriptionInfo",x->{if(firstInt(x)&&subHidden(first(x)))x.setResult(null);});
        before(sm,"isActiveSubscriptionId",x->{if(firstInt(x)&&subHidden(first(x)))x.setResult(false);});
        before(sm,"getPhoneNumber",x->{if(firstInt(x)&&subHidden(first(x)))x.setResult("");});
        for(String name:new String[]{"getDefaultSubscriptionId","getDefaultDataSubscriptionId","getDefaultVoiceSubscriptionId","getDefaultSmsSubscriptionId","getActiveDataSubscriptionId"})after(sm,name,x->{if(x.getResult() instanceof Integer&&subHidden((Integer)x.getResult()))x.setResult(-1);});
        after(sm,"getSlotIndex",x->{if(x.getResult() instanceof Integer&&hidden((Integer)x.getResult()))x.setResult(-1);});
        for(String name:new String[]{"getSubscriptionId","getSubId","getSubscriptionIds"})before(sm,name,x->{if(firstInt(x)&&hidden(first(x))){Class<?> type=((java.lang.reflect.Method)x.method).getReturnType();if(type==int.class)x.setResult(-1);else if(type==int[].class)x.setResult(new int[0]);}});
        // Also cover generated Java telephony system-property accessors.
        try{
            Class<?> tp=Class.forName("android.sysprop.TelephonyProperties");
            for(String name:new String[]{"icc_operator_numeric","icc_operator_alpha","icc_operator_iso_country","operator_numeric","operator_alpha","operator_iso_country","sim_state"}){
                final boolean state=name.equals("sim_state");
                after(tp,name,x->{if(x.args.length==0 && x.getResult() instanceof List){ArrayList<Object> out=new ArrayList<>((List<?>)x.getResult());for(int i=0;i<out.size()&&i<2;i++)if(hidden(i))out.set(i,state?"ABSENT":null);x.setResult(out);}});
            }
        }catch(Throwable ignored){}
        // Mask only SIM-related Java property values. Leave other device properties alone.
        try{
            Class<?> sp=Class.forName("android.os.SystemProperties");
            after(sp,"get",x->{
                if(x.args.length==0||!(x.args[0] instanceof String)||!(x.getResult() instanceof String))return;
                String key=(String)x.args[0]; boolean state=key.equals("gsm.sim.state");
                if(!state&&!Arrays.asList("gsm.sim.operator.numeric","gsm.sim.operator.alpha","gsm.sim.operator.iso-country","gsm.operator.numeric","gsm.operator.alpha","gsm.operator.iso-country").contains(key))return;
                String[] a=((String)x.getResult()).split(",",-1);
                if(a.length==1){if(h0)x.setResult(state?"ABSENT":"");return;}
                for(int i=0;i<a.length&&i<2;i++)if(hidden(i))a[i]=state?"ABSENT":"";
                x.setResult(String.join(",",a));
            });
        }catch(Throwable ignored){}
        log(Log.INFO,"HideSim","Installed hooks: "+installed);
    }
}
