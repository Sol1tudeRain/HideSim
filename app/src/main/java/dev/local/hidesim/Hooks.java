package dev.local.hidesim;

import android.telephony.TelephonyManager;
import android.telephony.SubscriptionManager;
import android.telephony.SubscriptionInfo;
import java.util.*;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Hooks implements IXposedHookLoadPackage {
    private static final Set<String> TARGETS = new HashSet<>(Arrays.asList("com.zhiliaoapp.musically","com.ss.android.ugc.trill","com.zhiliaoapp.musically.go"));
    private boolean h0,h1;
    private final ThreadLocal<Boolean> internal = new ThreadLocal<>();
    private final Map<Integer,Integer> slots = new java.util.concurrent.ConcurrentHashMap<>();
    private boolean hidden(int s) { return s==0 ? h0 : s==1 && h1; }
    private boolean bypass() { return Boolean.TRUE.equals(internal.get()); }
    private int slotOf(int sub) {
        if(sub<0) return -1;
        Integer known=slots.get(sub); if(known!=null) return known;
        boolean previous=bypass(); internal.set(true);
        try { int s=SubscriptionManager.getSlotIndex(sub); if(s>=0)slots.put(sub,s); return s; }
        catch(Throwable ignored){return -1;} finally {internal.set(previous);}
    }
    private int defaultSlot() {
        boolean previous=bypass(); internal.set(true);
        try{return slotOf(SubscriptionManager.getDefaultSubscriptionId());}catch(Throwable t){return -1;}finally{internal.set(previous);}
    }
    private int managerSlot(Object tm) {
        boolean previous=bypass(); internal.set(true);
        try {
            Object id=XposedHelpers.callMethod(tm,"getSubscriptionId"); return slotOf((Integer)id);
        } catch(Throwable ignored) { return defaultSlot(); }
        finally { internal.set(previous); }
    }
    private boolean managerHidden(Object tm) { return hidden(managerSlot(tm)) || (h0&&h1); }
    private interface Action {void run(XC_MethodHook.MethodHookParam p) throws Throwable;}
    private void before(Class<?> c,String name,Action a) {try{XposedBridge.hookAllMethods(c,name,new XC_MethodHook(){@Override protected void beforeHookedMethod(MethodHookParam p)throws Throwable{if(!bypass())a.run(p);}});}catch(Throwable ignored){}}
    private void after(Class<?> c,String name,Action a) {try{XposedBridge.hookAllMethods(c,name,new XC_MethodHook(){@Override protected void afterHookedMethod(MethodHookParam p)throws Throwable{if(!bypass()&&!p.hasThrowable())a.run(p);}});}catch(Throwable ignored){}}
    private boolean firstInt(XC_MethodHook.MethodHookParam p){return p.args.length>0 && p.args[0] instanceof Integer;}
    private int first(XC_MethodHook.MethodHookParam p){return (Integer)p.args[0];}
    private int slotArg(XC_MethodHook.MethodHookParam p){return firstInt(p)?first(p):managerSlot(p.thisObject);}
    private void remember(SubscriptionInfo info){if(info!=null){slots.put(info.getSubscriptionId(),info.getSimSlotIndex());}}
    private List<?> filter(List<?> list) {
        ArrayList<Object> out=new ArrayList<>();
        for(Object o:list){if(o instanceof SubscriptionInfo){SubscriptionInfo info=(SubscriptionInfo)o;remember(info);if(hidden(info.getSimSlotIndex()))continue;}out.add(o);}return out;
    }
    private boolean subHidden(int id){return hidden(slotOf(id)) || (h0&&h1&&id>=0);}
    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if(!TARGETS.contains(lp.packageName))return;
        XSharedPreferences p=new XSharedPreferences("dev.local.hidesim","sim_slots"); p.reload();
        h0=p.getBoolean("hide0",false); h1=p.getBoolean("hide1",false); if(!h0&&!h1)return;
        Class<?> tm=TelephonyManager.class, sm=SubscriptionManager.class;
        before(tm,"getSimState",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(TelephonyManager.SIM_STATE_ABSENT);});
        before(tm,"getSimCardState",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(TelephonyManager.SIM_STATE_ABSENT);});
        before(tm,"getSimApplicationState",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(0);});
        before(tm,"hasIccCard",x->{if(firstInt(x)?hidden(first(x)):managerHidden(x.thisObject))x.setResult(false);});
        for(String name:new String[]{"getSimOperator","getSimOperatorNumeric","getSimOperatorName","getSimCountryIso","getNetworkOperator","getNetworkOperatorName","getNetworkCountryIso"}) {
            before(tm,name,x->{if(firstInt(x)?subHidden(first(x)):managerHidden(x.thisObject))x.setResult("");});
        }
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
        for(String name:new String[]{"getActiveSubscriptionInfo","getActiveSubscriptionInfoForSimSlotIndex"})after(sm,name,x->{if(x.getResult() instanceof SubscriptionInfo){SubscriptionInfo info=(SubscriptionInfo)x.getResult();remember(info);if(hidden(info.getSimSlotIndex()))x.setResult(null);}});
        for(String name:new String[]{"getActiveSubscriptionIdList","getActiveSubIdList"})after(sm,name,x->{if(x.getResult() instanceof int[]){int[] a=(int[])x.getResult();x.setResult(Arrays.stream(a).filter(id->!subHidden(id)).toArray());}});
        after(sm,"getActiveSubscriptionInfoCount",x->{
            if(h0&&h1){x.setResult(0);return;}
            boolean old=bypass();internal.set(true);try{
                Object r=XposedHelpers.callMethod(x.thisObject,"getActiveSubscriptionInfoList");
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
        // Mask only SIM-related Java property values. Leave other device properties alone.
        try{
            Class<?> sp=Class.forName("android.os.SystemProperties");
            after(sp,"get",x->{
                if(x.args.length==0||!(x.args[0] instanceof String)||!(x.getResult() instanceof String))return;
                String key=(String)x.args[0]; boolean state=key.equals("gsm.sim.state");
                if(!state&&!Arrays.asList("gsm.sim.operator.numeric","gsm.sim.operator.alpha","gsm.sim.operator.iso-country","gsm.operator.numeric","gsm.operator.alpha","gsm.operator.iso-country").contains(key))return;
                String[] a=((String)x.getResult()).split(",",-1);
                if(a.length==1){if(h0&&h1||hidden(defaultSlot()))x.setResult(state?"ABSENT":"");return;}
                for(int i=0;i<a.length&&i<2;i++)if(hidden(i))a[i]=state?"ABSENT":"";
                x.setResult(String.join(",",a));
            });
        }catch(Throwable ignored){}
    }
}
