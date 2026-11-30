package com.ukoo.tv;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.List;

/** Grid retains provider order and labels, never synthesizes missing episodes. */
final class EpisodePicker {
    interface Select {void accept(TitleItem item);}
    static AlertDialog show(Context c,List<TitleItem> items,String current,Select select){
        int cols=Math.max(3,Math.min(8,c.getResources().getConfiguration().screenWidthDp/120));
        ScrollView scroll=new ScrollView(c);
        LinearLayout body=new LinearLayout(c);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(c,16),dp(c,8),dp(c,16),dp(c,8));
        scroll.addView(body);
        AlertDialog dialog=new AlertDialog.Builder(c).setTitle("选集").setView(scroll).setNegativeButton("返回",null).create();
        LinearLayout row=null;Button focus=null;
        for(int i=0;i<items.size();i++){
            if(i%cols==0){row=new LinearLayout(c);body.addView(row,new LinearLayout.LayoutParams(-1,-2));}
            TitleItem item=items.get(i);boolean selected=current!=null&&current.equals(ResumePolicy.key(item.url));
            Button button=new Button(c);button.setText(item.name);button.setTextColor(Color.WHITE);button.setTextSize(16);button.setAllCaps(false);
            button.setMinWidth(0);button.setMinimumWidth(0);button.setPadding(dp(c,4),0,dp(c,4),0);
            StateListDrawable bg=new StateListDrawable();bg.addState(new int[]{android.R.attr.state_focused},shape(c,0xff326ea4,0xffc0e4ff));
            bg.addState(new int[]{},shape(c,selected?0xff284765:0xff263447,selected?0xff5389b5:0xff263447));button.setBackground(bg);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(c,52),1);lp.setMargins(dp(c,4),dp(c,4),dp(c,4),dp(c,4));row.addView(button,lp);
            button.setOnClickListener(v->{dialog.dismiss();select.accept(item);});
            if(focus==null||selected)focus=button;
            if(i==items.size()-1)for(int j=i%cols+1;j<cols;j++)row.addView(new View(c),new LinearLayout.LayoutParams(0,1,1));
        }
        Button target=focus;dialog.setOnShowListener(d->{if(dialog.getWindow()!=null)dialog.getWindow().setLayout((int)(c.getResources().getDisplayMetrics().widthPixels*0.84f),-2);if(target!=null)target.requestFocus();});dialog.show();return dialog;
    }
    private static int dp(Context c,int n){return (int)(n*c.getResources().getDisplayMetrics().density+0.5f);}
    private static GradientDrawable shape(Context c,int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,7));d.setStroke(dp(c,2),stroke);return d;}
}
