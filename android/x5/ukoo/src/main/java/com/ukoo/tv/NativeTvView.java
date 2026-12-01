package com.ukoo.tv;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/** Native TV shell. Only the official browser handles account authorization and media. */
final class NativeTvView extends LinearLayout {
    interface Host {
        void browse(String url); void web(String url); void play(TitleItem title,String url); void searchWeb(String query); void signIn(); void account(); void settings(); void diagnostics();
    }
    private static final int BG=0xff10151f, PANEL=0xff1d2838, FOCUS=0xff326ea4, EDGE=0xffc0e4ff, MUTED=0xffaebdd0;
    private final Host host;
    private final CatalogSource source;
    private final List<PosterBinding> posterBindings=new ArrayList<>();
    private final Runnable posterRefresh=()->refreshVisiblePosters();
    private static final class PosterBinding {
        final ImageView image;final String url;boolean pending,loaded;long retryAt;
        PosterBinding(ImageView image,String url){this.image=image;this.url=url;}
    }
    private final TvLibrary library;
    private final PlaybackBookmarks bookmarks;
    private final java.util.List<Runnable> playbackLabels=new ArrayList<>();
    private Runnable detailPlaybackLabel;
    private final LinearLayout nav,body;
    private final ScrollView scroll,detailScroll;
    private final LinearLayout detailBody;
    private final Button[] tabs=new Button[6];
    private final LinkedHashMap<String,TitleItem> index=new LinkedHashMap<>();
    private final int columns,posterHeight;
    private int generation=0,selectedTab=0,detailGeneration=0;
    private boolean loading,closed,detail;
    private String query="";
    private String remoteQuery="";
    private List<TitleItem> remoteResults=new ArrayList<>();
    private View lastFocus;
    private View detailOrigin;
    private boolean favoriteChanged;
    private String displayedHistory="";
    private final LinkedHashMap<String,View> cards=new LinkedHashMap<>();

    NativeTvView(Context c,Host host){
        super(c);this.host=host;source=new CatalogSource(c);library=new TvLibrary(c);bookmarks=new PlaybackBookmarks(c);
        int width=c.getResources().getConfiguration().screenWidthDp;
        columns=TvLayout.columns(width);
        posterHeight=TvLayout.posterHeight(width,columns);
        setOrientation(VERTICAL);setBackgroundColor(BG);setPadding(dp(24),dp(12),dp(24),dp(12));
        nav=new LinearLayout(c);nav.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand=text("Ukoo TV",22,Color.WHITE,true);
        nav.addView(brand,new LayoutParams(dp(118),dp(48)));
        String[] labels={"首页","影视库","搜索","收藏","账号","设置"};
        for(int i=0;i<labels.length;i++){
            final int n=i;Button b=button(labels[i],()->select(n));tabs[i]=b;
            LayoutParams lp=new LayoutParams(0,dp(46),1f);lp.setMargins(dp(4),0,dp(4),0);nav.addView(b,lp);
        }
        addView(nav,new LayoutParams(-1,dp(56)));
        scroll=new ScrollView(c);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setFocusable(false);
        body=new LinearLayout(c);body.setOrientation(VERTICAL);body.setPadding(dp(4),dp(14),dp(4),dp(14));
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        FrameLayout content=new FrameLayout(c);
        content.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        detailScroll=new ScrollView(c);detailScroll.setFillViewport(true);detailScroll.setFocusable(false);
        detailBody=new LinearLayout(c);detailBody.setOrientation(VERTICAL);detailBody.setPadding(dp(4),dp(16),dp(4),dp(16));
        detailScroll.addView(detailBody,new ScrollView.LayoutParams(-1,-2));
        content.addView(detailScroll,new FrameLayout.LayoutParams(-1,-1));detailScroll.setVisibility(GONE);
        addView(content,new LayoutParams(-1,0,1));
        scroll.setOnScrollChangeListener((v,x,y,oldX,oldY)->queuePosterRefresh());
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->queuePosterRefresh());
        select(0);tabs[0].requestFocus();
    }
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(getContext());t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private GradientDrawable bg(int color,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(9));d.setStroke(dp(2),stroke);return d;
    }
    private StateListDrawable focusBackground(boolean selected){
        StateListDrawable d=new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_focused},bg(FOCUS,EDGE));
        d.addState(new int[]{android.R.attr.state_pressed},bg(FOCUS,EDGE));
        d.addState(new int[]{},bg(selected?0xff284765:PANEL,selected?0xff5389b5:PANEL));return d;
    }
    private Button button(String label,Runnable action){
        Button b=new Button(getContext());b.setId(View.generateViewId());b.setText(label);b.setTextSize(17);
        b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setGravity(Gravity.CENTER);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(8),0,dp(8),0);
        b.setFocusable(true);b.setBackground(focusBackground(false));b.setOnClickListener(v->action.run());return b;
    }
    private void action(String label,Runnable run){
        Button b=button(label,run);LayoutParams lp=new LayoutParams(-1,dp(50));lp.setMargins(0,dp(6),0,dp(6));body.addView(b,lp);
    }
    private void heading(String title){
        TextView t=text(title,24,Color.WHITE,true);
        LayoutParams lp=new LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(10));body.addView(t,lp);
    }
    private void note(String message){
        TextView t=text(message,16,MUTED,false);
        LayoutParams lp=new LayoutParams(-1,-2);lp.setMargins(0,0,0,dp(12));body.addView(t,lp);
    }
    private void begin(int tab){
        generation++;source.cancelQueued();loading=false;detail=false;selectedTab=tab;
        detailOrigin=null;lastFocus=null;
        detailGeneration++;detailScroll.setVisibility(GONE);detailBody.removeAllViews();scroll.setVisibility(VISIBLE);
        removeCallbacks(posterRefresh);posterBindings.clear();
        body.removeAllViews();detailPlaybackLabel=null;playbackLabels.clear();cards.clear();scroll.scrollTo(0,0);
        for(int i=0;i<tabs.length;i++)tabs[i].setBackground(focusBackground(i==tab));
    }
    void select(int tab){
        begin(tab);
        switch(tab){
            case 0: home();break;
            case 1: importedLibrary();break;
            case 2: search();break;
            case 3: favorites();break;
            case 4: accountScreen();break;
            case 5: settingsScreen();break;
            default: break;
        }
    }
    private String historySignature(){
        StringBuilder value=new StringBuilder();
        for(PlaybackBookmarks.Entry e:bookmarks.all())value.append(e.url).append(':').append(e.position).append(';');
        for(TitleItem item:library.items("recent"))value.append(item.url).append(';');
        return value.toString();
    }
    private void home(){
        displayedHistory=historySignature();
        action("浏览优酷影视",()->host.browse(NavigationPolicy.HOME));
        action("打开影视链接",()->directLink());
        List<TitleItem> resume=new ArrayList<>();java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(PlaybackBookmarks.Entry e:bookmarks.all())if(seen.add(e.title.url))resume.add(e.title);
        if(!resume.isEmpty()){heading("继续观看");grid(resume.subList(0,Math.min(columns,resume.size())));}
        List<TitleItem> imported=library.items("imported");
        if(!imported.isEmpty()){
            heading("已收录影视");grid(imported.subList(0,Math.min(columns,imported.size())));
            action("全部已收录影视",()->{select(1);tabs[1].requestFocus();});
        }
        List<TitleItem> recent=library.items("recent");
        if(!recent.isEmpty()){heading("最近打开");grid(recent.subList(0,Math.min(columns,recent.size())));}
    }
    private void importedLibrary(){
        action("浏览优酷影视",()->host.browse(NavigationPolicy.HOME));
        action("打开影视链接",()->directLink());
        List<TitleItem> items=library.items("imported");
        heading("已收录影视");
        if(items.isEmpty())note("可保存已知优酷影视链接，也可在正常网页中收录公开影视。");
        else grid(items);
    }
    private void directLink(){
        LinearLayout fields=new LinearLayout(getContext());fields.setOrientation(VERTICAL);fields.setPadding(dp(20),0,dp(20),0);
        EditText input=new EditText(getContext());input.setSingleLine(true);input.setHint("https://v.youku.com/v_show/…");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2048)});
        EditText name=new EditText(getContext());name.setSingleLine(true);name.setHint("影视名称（仅保存时必填）");
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
        fields.addView(input);fields.addView(name);
        AlertDialog dialog=new AlertDialog.Builder(getContext()).setTitle("打开优酷影视链接").setView(fields)
            .setNegativeButton("取消",null).setNeutralButton("保存到影视库",null).setPositiveButton("打开",null).create();
        dialog.setOnShowListener(d->{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String url=CatalogPolicy.video(input.getText().toString().trim());
                if(url==null){input.setError("请输入有效的优酷官方影视链接");return;}
                dialog.dismiss();host.browse(url);
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
                String url=CatalogPolicy.video(input.getText().toString().trim());
                if(url==null){input.setError("请输入有效的优酷官方影视链接");return;}
                TitleItem item;
                try{item=TitleItem.parse(new org.json.JSONObject().put("title",name.getText().toString()).put("videoLink",url));}
                catch(org.json.JSONException invalid){item=null;}
                if(item==null){name.setError("请输入影视名称");return;}
                library.importTitles(java.util.Collections.singletonList(item));
                dialog.dismiss();select(1);View tile=cards.get(item.url);if(tile!=null)tile.requestFocus();else tabs[1].requestFocus();
            });
        });
        dialog.show();
    }
    private void grid(List<TitleItem> items){
        LinearLayout row=null;
        for(int i=0;i<items.size();i++){
            if(i%columns==0){row=new LinearLayout(getContext());body.addView(row,new LayoutParams(-1,-2));}
            TitleItem item=items.get(i);
            LinearLayout tile=new LinearLayout(getContext());tile.setId(View.generateViewId());
            tile.setOrientation(VERTICAL);tile.setPadding(dp(7),dp(7),dp(7),dp(7));
            tile.setBackground(focusBackground(false));tile.setFocusable(true);tile.setClickable(true);
            tile.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            tile.setContentDescription(item.name+" "+item.summary);
            FrameLayout imageBox=new FrameLayout(getContext());imageBox.setBackgroundColor(0xff29384c);
            TextView placeholder=text("Ukoo",20,MUTED,true);placeholder.setGravity(Gravity.CENTER);
            imageBox.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
            ImageView image=new ImageView(getContext());image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageBox.addView(image,new FrameLayout.LayoutParams(-1,-1));
            tile.addView(imageBox,new LayoutParams(-1,dp(posterHeight)));
            TextView title=text(item.name,17,Color.WHITE,true);title.setMaxLines(1);title.setEllipsize(TextUtils.TruncateAt.END);
            LayoutParams tl=new LayoutParams(-1,dp(28));tl.topMargin=dp(5);tile.addView(title,tl);
            TextView summary=text(item.summary,13,MUTED,false);
            Runnable update=()->{PlaybackBookmarks.Entry e=bookmarks.forTitle(item);summary.setText(e==null?item.summary:"继续观看 · "+ResumePolicy.time(e.position));};
            playbackLabels.add(update);update.run();summary.setMaxLines(1);summary.setEllipsize(TextUtils.TruncateAt.END);
            tile.addView(summary,new LayoutParams(-1,dp(22)));
            LayoutParams lp=new LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(8));row.addView(tile,lp);
            cards.put(item.url,tile);
            tile.setOnClickListener(v->showDetail(item,tile));
            if(item.image!=null)posterBindings.add(new PosterBinding(image,item.image));
            if(i==items.size()-1)for(int j=(i%columns)+1;j<columns;j++){
                LayoutParams space=new LayoutParams(0,1,1);space.setMargins(dp(4),0,dp(4),0);row.addView(new View(getContext()),space);
            }
        }
        queuePosterRefresh();
    }
    private void queuePosterRefresh(){removeCallbacks(posterRefresh);if(!closed)postDelayed(posterRefresh,80);}
    private void refreshVisiblePosters(){
        if(closed||detail||!isShown()||scroll.getHeight()==0)return;
        android.graphics.Rect viewport=new android.graphics.Rect();if(!scroll.getGlobalVisibleRect(viewport))return;
        long now=android.os.SystemClock.elapsedRealtime();
        for(PosterBinding binding:posterBindings){
            android.graphics.Rect area=new android.graphics.Rect();
            boolean visible=binding.image.getGlobalVisibleRect(area)&&android.graphics.Rect.intersects(area,viewport)&&binding.image.isShown();
            if(!visible){if(binding.loaded){binding.image.setImageDrawable(null);binding.loaded=false;}continue;}
            if(binding.loaded||binding.pending||now<binding.retryAt)continue;
            binding.pending=true;final int g=generation;
            source.poster(binding.url,b->{
                if(closed||g!=generation)return;
                binding.pending=false;
                if(b==null){binding.retryAt=android.os.SystemClock.elapsedRealtime()+30000;return;}
                binding.image.setImageBitmap(b);binding.loaded=true;queuePosterRefresh();
            });
        }
    }
    private void showDetail(TitleItem item,View origin){
        detailOrigin=origin;favoriteChanged=false;detail=true;int dg=++detailGeneration;
        detailBody.removeAllViews();scroll.setVisibility(GONE);detailScroll.setVisibility(VISIBLE);detailScroll.scrollTo(0,0);
        TextView heading=text(item.name,28,Color.WHITE,true);
        LayoutParams titleLp=new LayoutParams(-1,-2);titleLp.bottomMargin=dp(18);detailBody.addView(heading,titleLp);
        LinearLayout hero=new LinearLayout(getContext());hero.setGravity(Gravity.CENTER_VERTICAL);
        ImageView poster=new ImageView(getContext());poster.setScaleType(ImageView.ScaleType.CENTER_CROP);poster.setBackgroundColor(PANEL);
        hero.addView(poster,new LayoutParams(dp(170),dp(235)));
        LinearLayout actions=new LinearLayout(getContext());actions.setOrientation(VERTICAL);actions.setPadding(dp(22),0,0,0);
        hero.addView(actions,new LayoutParams(0,-2,1));
        if(!item.summary.isEmpty())actions.addView(text(item.summary,18,MUTED,false));
        Button play=button("播放",()->{library.opened(item);host.play(item,item.url);});
        Button resume=button("继续观看",()->{PlaybackBookmarks.Entry e=bookmarks.forTitle(item);if(e!=null){library.opened(item);host.play(item,e.url);}});
        Runnable refresh=()->{PlaybackBookmarks.Entry e=bookmarks.forTitle(item);resume.setVisibility(e==null?GONE:VISIBLE);if(e!=null)resume.setText("继续观看 · "+ResumePolicy.time(e.position));};
        detailPlaybackLabel=refresh;refresh.run();
        Button favorite=button(library.favorite(item)?"取消收藏":"加入收藏",()->{});
        favorite.setOnClickListener(v->{favoriteChanged=true;favorite.setText(library.toggle(item)?"取消收藏":"加入收藏");});
        for(Button b:new Button[]{resume,play,favorite}){LayoutParams lp=new LayoutParams(-1,dp(52));lp.setMargins(0,dp(8),0,0);actions.addView(b,lp);}
        detailBody.addView(hero,new LayoutParams(-1,-2));

        source.poster(item.image,b->{if(!closed&&detail&&dg==detailGeneration)poster.setImageBitmap(b);});
        if(resume.getVisibility()==VISIBLE)resume.requestFocus();else play.requestFocus();
    }
    private void search(){
        LinearLayout row=new LinearLayout(getContext());row.setGravity(Gravity.CENTER_VERTICAL);
        EditText input=new EditText(getContext());input.setSingleLine(true);input.setTextSize(20);input.setTextColor(Color.WHITE);
        input.setHintTextColor(MUTED);input.setHint("输入影视名称");input.setText(query);
        input.setContentDescription("搜索本机影视库");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        row.addView(input,new LayoutParams(0,dp(52),1));
        Runnable submit=()->{
            query=input.getText().toString().trim();
            android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if(ime!=null)ime.hideSoftInputFromWindow(input.getWindowToken(),0);
            begin(2);search();tabs[2].requestFocus();
            // Local search never transmits the keyword automatically.
        };
        Button go=button("搜索",submit);row.addView(go,new LayoutParams(dp(125),dp(48)));
        input.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_SEARCH){submit.run();return true;}return false;});
        body.addView(row,new LayoutParams(-1,-2));

        if(!query.isEmpty()){
            String q=query.toLowerCase(Locale.ROOT);
            LinkedHashMap<String,TitleItem> matches=new LinkedHashMap<>();
            List<TitleItem> all=new ArrayList<>(index.values());all.addAll(library.items("imported"));all.addAll(library.items("favorites"));all.addAll(library.items("recent"));
            for(TitleItem x:all)if(x.name.toLowerCase(Locale.ROOT).contains(q))matches.put(x.url,x);
            action("优酷官方搜索",()->host.searchWeb(query));

            if(query.equals(remoteQuery)&&!remoteResults.isEmpty()){
                heading("外部搜索结果");grid(remoteResults.subList(0,Math.min(60,remoteResults.size())));
            }
            heading("本机影视结果");
            if(matches.isEmpty())note("暂无本地匹配");else grid(new ArrayList<>(matches.values()).subList(0,Math.min(60,matches.size())));
        }
    }
    private void searchIndex(){
        if(closed||selectedTab!=2||query.isEmpty()||loading)return;
        final int g=generation;final String term=query;loading=true;
        TextView pending=text("正在搜索影视索引…",16,MUTED,false);body.addView(pending);
        source.search(term,(items,failed)->{
            if(closed||g!=generation||selectedTab!=2||!term.equals(query))return;
            loading=false;body.removeView(pending);
            if(failed||items.isEmpty()){
                remoteQuery=term;remoteResults=new ArrayList<>();begin(2);search();tabs[2].requestFocus();
                note(failed?"影视索引不可用，请使用优酷官方搜索。":"未找到可识别的优酷影视链接");return;
            }
            showRemoteSearch(term,items);
        });
    }
    void showWebsiteTitles(List<TitleItem> results){
        if(closed||results.isEmpty())return;
        library.importTitles(results);
        select(1);
        for(TitleItem item:results)if(index.size()<1200||index.containsKey(item.url))index.put(item.url,item);
        View first=cards.get(results.get(0).url);if(first!=null)first.requestFocus();else tabs[1].requestFocus();
    }
    void showRemoteSearch(String term,List<TitleItem> results){
        if(closed||selectedTab!=2||!query.equals(term)||results.isEmpty())return;
        remoteQuery=term;remoteResults=new ArrayList<>(results);begin(2);search();tabs[2].requestFocus();
    }
    private void favorites(){
        displayedHistory=historySignature();
        heading("我的收藏");List<TitleItem> favorites=library.items("favorites");
        if(favorites.isEmpty())note("暂无收藏");else grid(favorites);
        heading("继续观看");List<TitleItem> resume=new ArrayList<>();java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(PlaybackBookmarks.Entry e:bookmarks.all())if(seen.add(e.title.url))resume.add(e.title);
        if(resume.isEmpty())note("暂无保存进度");else grid(resume);
        heading("最近打开");List<TitleItem> recent=library.items("recent");
        if(recent.isEmpty())note("暂无记录");else{
            grid(recent);
            action("清除最近打开",()->new AlertDialog.Builder(getContext()).setTitle("清除最近打开？")
                .setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{library.clearRecent();select(3);}).show());
        }
    }
    private void accountScreen(){
        heading("优酷账号");
        action("从优酷首页登录",()->host.browse(NavigationPolicy.HOME));
        action("官方账号中心",host::account);
        note("请使用网页实际提供的官方登录入口。");
        action("登录设置 / 清除登录",host::settings);
    }
    private void settingsScreen(){
        action("登录设置",host::settings);action("运行诊断",host::diagnostics);
        action("清除播放进度",()->new AlertDialog.Builder(getContext()).setTitle("清除全部本地播放进度？").setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{bookmarks.clear();select(5);tabs[5].requestFocus();}).show());
        action("清除已收录影视",()->new AlertDialog.Builder(getContext()).setTitle("清除本机影视库？").setMessage("保留收藏、最近打开及播放进度。")
            .setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{library.clearImported();index.clear();remoteResults.clear();remoteQuery="";}).show());
        action("打开优酷官方网站",()->host.browse(NavigationPolicy.HOME));
    }
    boolean back(){
        if(detail){
            detail=false;detailPlaybackLabel=null;detailGeneration++;detailScroll.setVisibility(GONE);detailBody.removeAllViews();scroll.setVisibility(VISIBLE);
            if((selectedTab==3&&favoriteChanged)||((selectedTab==0||selectedTab==3)&&!displayedHistory.equals(historySignature()))){
                int tab=selectedTab;select(tab);tabs[tab].requestFocus();
            }
            else if(detailOrigin!=null&&detailOrigin.isShown())detailOrigin.requestFocus();
            else tabs[selectedTab].requestFocus();
            detailOrigin=null;queuePosterRefresh();return true;
        }
        if(selectedTab!=0){select(0);tabs[0].requestFocus();return true;}
        if(!tabs[0].hasFocus()){tabs[0].requestFocus();return true;}
        return false;
    }
    void refreshPlaybackLabels(){
        if(!detail&&(selectedTab==0||selectedTab==3)&&!displayedHistory.equals(historySignature())){select(selectedTab);return;}
        for(Runnable update:playbackLabels)update.run();if(detailPlaybackLabel!=null)detailPlaybackLabel.run();
    }
    void rememberFocus(){lastFocus=findFocus();}
    void restoreFocus(){
        queuePosterRefresh();
        if(lastFocus!=null&&lastFocus.isShown()&&lastFocus.requestFocus())return;
        tabs[selectedTab].requestFocus();
    }
    void close(){closed=true;generation++;removeCallbacks(posterRefresh);posterBindings.clear();source.close();}
}
