package com.ukoo.probe;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Developer-only A/B harness. No account sharing, passwords, QR extraction or production state. */
public final class ProbeActivity extends Activity {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private FrameLayout frame;
    private TextView info,status;
    private Button start,fixture,home,search,account,inspect;
    private ProbeBrowser browser;
    private boolean active,closed,started;
    private int generation;
    private String engine="NOT_STARTED";
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(8),dp(16),dp(8));root.setBackgroundColor(0xff121923);
        info=new TextView(this);info.setTextColor(Color.WHITE);info.setTextSize(18);
        info.setText(EngineFactory.name()+" / 尚未初始化\n仅供开发者比较内核，不登录账号。");
        root.addView(info);
        LinearLayout row=new LinearLayout(this);root.addView(row,new LinearLayout.LayoutParams(-1,dp(52)));
        start=button(row,"初始化",()->consent());fixture=button(row,"本地自检",()->{
            if(browser!=null){try{status.setText("加载本地测试页");browser.fixture(ProbeFixture.html(this));}catch(java.io.IOException e){status.setText("本地视频样本读取失败");}}
        });
        home=button(row,"优酷首页",()->load(ProbePolicy.HOME));
        search=button(row,"搜索样例",()->load(ProbePolicy.SEARCH));
        account=button(row,"账号页",()->load(ProbePolicy.ACCOUNT));
        inspect=button(row,"诊断",()->inspect());
        status=new TextView(this);status.setTextColor(0xffcbd9eb);status.setTextSize(14);root.addView(status);
        frame=new FrameLayout(this);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);enable(false);start.requestFocus();
    }
    private Button button(LinearLayout row,String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);
        b.setPadding(dp(3),0,dp(3),0);b.setFocusable(true);b.setOnClickListener(v->action.run());
        row.addView(b,new LinearLayout.LayoutParams(0,-1,1));return b;
    }
    private void enable(boolean value){for(Button b:new Button[]{fixture,home,search,account,inspect})b.setEnabled(value);}
    private void consent(){
        if(started)return;
        if(!EngineFactory.external()){initialize();return;}
        new AlertDialog.Builder(this).setTitle("仅限 X5 内核实验")
            .setMessage("使用仓库内 2023 年版腾讯 TBS SDK。初始化可能联系腾讯并下载内核、处理设备和网络信息。请先在开发机阅读 https://x5.tencent.com/docs.html 的隐私说明并检查 SDK。不要在实验 APK 中登录账号。是否同意本次初始化？")
            .setNegativeButton("取消",null).setPositiveButton("同意并初始化",(d,w)->initialize()).show();
    }
    private void initialize(){
        if(started||closed||!active)return;
        started=true;start.setEnabled(false);
        int g=++generation;status.setText("正在初始化内核（尚未确认）");
        ui.postDelayed(()->{
            if(!closed&&g==generation&&browser==null){generation++;status.setText("初始化超时：未确认内核。退出后重新打开，不自动重试。");}
        },90000);
        try{
            EngineFactory.start(this,new ProbeBrowser.Events(){
                @Override public void ready(ProbeBrowser value,String label,String version){
                    ui.post(()->{
                        if(closed||!active||g!=generation){if(value!=null)value.close();return;}
                        engine=label;info.setText(label+" / "+version+" / Android "+android.os.Build.VERSION.SDK_INT);
                        if(value==null){status.setText("内核不可用：未运行浏览器测试");return;}
                        browser=value;frame.addView(value.view(),new FrameLayout.LayoutParams(-1,-1));
                        enable(true);status.setText("内核已创建；先运行本地自检，不输入账号。");fixture.requestFocus();
                    });
                }
                @Override public void message(String message){ui.post(()->{if(!closed&&g==generation)status.setText(message);});}
            });
        }catch(RuntimeException|LinkageError e){generation++;status.setText("初始化失败："+e.getClass().getSimpleName());}
    }
    private void load(String url){
        if(browser==null||!ProbePolicy.allows(url))return;
        status.setText("加载公开官方页面；如出现验证或登录，记录阻塞并停止。");
        browser.load(url);
    }
    private void inspect(){
        if(browser==null)return;ProbeBrowser current=browser;int g=generation;
        current.inspect(result->ui.post(()->{
            if(!closed&&active&&g==generation&&browser==current)status.setText(engine+"\n"+result);
        }));
    }
    @Override protected void onResume(){super.onResume();active=true;}
    @Override protected void onStop(){
        active=false;generation++;
        if(browser!=null){ProbeBrowser old=browser;browser=null;frame.removeAllViews();old.close();}
        enable(false);
        if(started){status.setText("实验已停止；重新打开 App 再运行。");finish();}
        super.onStop();
    }
    @Override protected void onDestroy(){closed=true;ui.removeCallbacksAndMessages(null);super.onDestroy();}
}
