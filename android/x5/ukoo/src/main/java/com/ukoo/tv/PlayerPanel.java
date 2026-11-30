package com.ukoo.tv;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Remote-friendly native bottom sheet, usable over official fullscreen video. */
final class PlayerPanel extends LinearLayout {
    interface Host {void command(int action);void episodes();void official();void bookmark();void resume();void close();void leave();}
    private final TextView title,time;
    private final ProgressBar progress;
    private final Button toggle,save,resume;
    PlayerPanel(Context c,Host host){
        super(c);setOrientation(VERTICAL);setPadding(dp(28),dp(16),dp(28),dp(18));
        setBackgroundColor(0xf2101824);setClickable(true);
        title=text("播放控制",22);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);addView(title);
        time=text("等待官方播放器",16);addView(time);
        progress=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);
        LayoutParams bar=new LayoutParams(-1,dp(8));bar.setMargins(0,dp(8),0,dp(12));addView(progress,bar);
        LinearLayout row=row();toggle=button(row,"播放 / 暂停",()->host.command(0));
        button(row,"后退 10 秒",()->host.command(1));button(row,"前进 10 秒",()->host.command(2));
        button(row,"选集",host::episodes);
        LinearLayout second=row();save=button(second,"记录正片进度",host::bookmark);resume=button(second,"恢复进度",host::resume);
        button(second,"官方播放器",host::official);
        LinearLayout third=row();button(third,"隐藏控制栏",host::close);button(third,"返回影视",host::leave);
    }
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String value,int size){TextView t=new TextView(getContext());t.setText(value);t.setTextColor(Color.WHITE);t.setTextSize(size);return t;}
    private LinearLayout row(){LinearLayout r=new LinearLayout(getContext());r.setGravity(Gravity.CENTER_VERTICAL);addView(r,new LayoutParams(-1,dp(52)));return r;}
    private GradientDrawable bg(int c,int edge){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(7));d.setStroke(dp(2),edge);return d;}
    private Button button(LinearLayout row,String label,Runnable action){
        Button b=new Button(getContext());b.setId(View.generateViewId());b.setText(label);b.setTextSize(16);b.setAllCaps(false);b.setTextColor(Color.WHITE);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(4),0,dp(4),0);b.setFocusable(true);
        StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_focused},bg(0xff326ea4,0xffc0e4ff));d.addState(new int[]{},bg(0xff263447,0xff263447));b.setBackground(d);
        LayoutParams lp=new LayoutParams(0,dp(46),1);lp.setMargins(dp(4),dp(2),dp(4),dp(2));row.addView(b,lp);
        b.setOnClickListener(v->action.run());return b;
    }
    void open(String name){title.setText(name==null||name.isEmpty()?"播放控制":name);setVisibility(VISIBLE);toggle.requestFocus();}
    void update(PlaybackState s,boolean tracking,boolean hasBookmark){
        if(s==null){time.setText("请使用官方播放器");progress.setProgress(0);toggle.setText("播放 / 暂停");}
        else{time.setText(ResumePolicy.time(s.position)+" / "+ResumePolicy.time(s.duration));progress.setProgress((int)(1000L*s.position/s.duration));toggle.setText(s.paused?"播放":"暂停");}
        save.setText(tracking?"停止记录":"记录正片进度");
        resume.setText(hasBookmark?"恢复上次进度":"暂无保存进度");
    }
}
