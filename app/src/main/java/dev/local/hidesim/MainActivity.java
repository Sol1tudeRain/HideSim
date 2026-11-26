package dev.local.hidesim;
import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Build;
import android.view.WindowInsets;
import android.graphics.Insets;
import android.graphics.Color;
import android.widget.*;
import android.view.ViewGroup;

public final class MainActivity extends Activity {
    private SharedPreferences prefs;
    private final Switch[] switches=new Switch[2];
    private TextView status;
    private boolean refreshing;
    private final Runnable refreshCallback=()->runOnUiThread(this::refresh);
    private void refresh(){prefs=HideSimApp.remote;refreshing=true;for(int i=0;i<2;i++){if(switches[i]!=null){switches[i].setEnabled(prefs!=null);switches[i].setChecked(prefs!=null&&prefs.getBoolean("hide"+i,false));}}if(status!=null)status.setText(prefs==null?"等待 LSPosed 服务连接，请确认模块已启用。":"LSPosed Remote Preferences 已连接");refreshing=false;}
    @Override protected void onStart(){super.onStart();HideSimApp.listeners.add(refreshCallback);refresh();}
    @Override protected void onStop(){HideSimApp.listeners.remove(refreshCallback);super.onStop();}
    private int dp(float x) { return Math.round(x * getResources().getDisplayMetrics().density); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(24),dp(32),dp(24),dp(24));
        setContentView(page);
        if (Build.VERSION.SDK_INT >= 30) {
            page.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(dp(24)+bars.left,dp(32)+bars.top,dp(24)+bars.right,dp(24)+bars.bottom);
                return insets;
            });
            page.requestApplyInsets();
        }
        TextView title = new TextView(this); title.setText("HideSim"); title.setTextSize(30); title.setTextColor(Color.BLACK); page.addView(title);
        TextView desc = new TextView(this); desc.setText("仅向 LSPosed 作用域内的应用隐藏所选 SIM 卡。\n不会关闭真实 SIM 卡或移动数据。"); desc.setTextSize(16); desc.setPadding(0,dp(12),0,dp(24)); page.addView(desc);
        status=new TextView(this); page.addView(status);
        for (int i=0;i<2;i++) {
            final String key="hide"+i;
            Switch sw=new Switch(this); sw.setText("隐藏 SIM 卡槽 "+(i+1)); sw.setTextSize(18); sw.setPadding(0,dp(18),0,dp(18));
            switches[i]=sw; sw.setEnabled(false); page.addView(sw,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
            sw.setOnCheckedChangeListener((button,checked)->{if(refreshing||prefs==null)return; if(!prefs.edit().putBoolean(key,checked).commit()) { Toast.makeText(this,"保存失败",Toast.LENGTH_SHORT).show(); } else {Toast.makeText(this,"请强制停止并重新打开目标应用",Toast.LENGTH_SHORT).show();}});
        }
        TextView note=new TextView(this); note.setText("在 LSPosed 启用 HideSim，勾选需要隐藏 SIM 信息的应用，然后重启目标应用。\n不建议勾选系统框架、电话服务等核心系统进程。"); note.setTextSize(14); note.setPadding(0,dp(24),0,0); page.addView(note);
    }
}
