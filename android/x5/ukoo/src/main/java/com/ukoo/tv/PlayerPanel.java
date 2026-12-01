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
    interface Host {void command(int action);void episodes();void speed();void next();void autoNext();void official();void quality();void bookmark();void resume();void close();void leave();}
    private final TextView title,time;
    private final ProgressBar progress;
    private final Button toggle,save,resume,auto,episodes,next;
    PlayerPanel(Context c,Host host){
        super(c);setOrientation(VERTICAL);setPadding(dp(24),dp(12),dp(24),dp(12));
        setBackgroundColor(0xf2101824);setClickable(true);
        title=text("播放控制",22);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);addView(title);
        time=text("等待官方播放器",16);addView(time);
        progress=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);
        LayoutParams bar=new LayoutParams(-1,dp(8));bar.setMargins(0,dp(8),0,dp(12));addView(progress,bar);
        LinearLayout row=row();toggle=button(row,"播放 / 暂停",()->host.command(0));
        button(row,"后退 10 秒",()->host.command(1));button(row,"前进 10 秒",()->host.command(2));
        episodes=button(row,"选集",host::episodes);next=button(row,"下一集",host::next);
        LinearLayout second=row();button(second,"倍速",host::speed);button(second,"画质",host::quality);button(second,"视频设置",host::official);
        save=button(second,"记录进度",host::bookmark);resume=button(second,"恢复进度",host::resume);
        auto=button(second,"连播：关",host::autoNext);
        // Back hides the overlay; no dedicated redundant hide button.
        button(second,"返回影视",host::leave);
    }
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String value,int size){TextView t=new TextView(getContext());t.setText(value);t.setTextColor(Color.WHITE);t.setTextSize(size);return t;}
    private LinearLayout row(){LinearLayout r=new LinearLayout(getContext());r.setGravity(Gravity.CENTER_VERTICAL);addView(r,new LayoutParams(-1,dp(52)));return r;}
    private GradientDrawable bg(int c,int edge){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(7));d.setStroke(dp(2),edge);return d;}
    private Button button(LinearLayout row,String label,Runnable action){
        Button b=new Button(getContext());b.setId(View.generateViewId());b.setText(label);b.setTextSize(15);b.setAllCaps(false);b.setTextColor(Color.WHITE);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(4),0,dp(4),0);b.setFocusable(true);
        StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_focused},bg(0xff326ea4,0xffc0e4ff));d.addState(new int[]{},bg(0xff263447,0xff263447));b.setBackground(d);
        LayoutParams lp=new LayoutParams(0,dp(46),1);lp.setMargins(dp(4),dp(2),dp(4),dp(2));row.addView(b,lp);
        b.setOnClickListener(v->action.run());return b;
    }
    boolean containsFocusView(View view){
        View current=view;while(current!=null){if(current==this)return true;android.view.ViewParent parent=current.getParent();current=parent instanceof View?(View)parent:null;}return false;
    }
    void requestControlFocus(){toggle.requestFocus();}
    @Override public View focusSearch(View focused,int direction){
        View candidate=super.focusSearch(focused,direction);
        if(candidate==null)return focused;
        View current=candidate;
        while(current!=null){if(current==this)return candidate;android.view.ViewParent parent=current.getParent();current=parent instanceof View?(View)parent:null;}
        return focused;
    }
    void open(String name){title.setText(name==null||name.isEmpty()?"播放控制":name);setVisibility(VISIBLE);toggle.requestFocus();}
    void update(PlaybackState s,boolean tracking,boolean hasBookmark,boolean autoNext,boolean exactEpisode){
        if(s==null){time.setText("请使用官方播放器");progress.setProgress(0);toggle.setText("播放 / 暂停");}
        else{time.setText(ResumePolicy.time(s.position)+" / "+ResumePolicy.time(s.duration));progress.setProgress((int)(1000L*s.position/s.duration));toggle.setText(s.paused?"播放":"暂停");}
        save.setText(tracking?"停止记录":"记录进度");
        resume.setText("恢复进度");resume.setEnabled(hasBookmark&&s!=null);
        auto.setText(autoNext?"连播：开":"连播：关");
        save.setEnabled(exactEpisode&&s!=null&&s.duration>=180);next.setEnabled(exactEpisode);auto.setEnabled(exactEpisode&&tracking);
    }
}
