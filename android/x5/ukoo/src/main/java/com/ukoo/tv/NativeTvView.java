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
        void web(String url); void play(TitleItem title,String url); void searchWeb(String query); void signIn(); void account(); void settings(); void diagnostics();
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
    private final List<TitleItem> catalog=new ArrayList<>();
    private final int columns,posterHeight;
    private int page=1,category=0,generation=0,selectedTab=0,detailGeneration=0;
    private boolean loading,closed,detail;
    private String query="";
    private String remoteQuery="";
    private List<TitleItem> remoteResults=new ArrayList<>();
    private View lastFocus;
    private View detailOrigin;
    private boolean favoriteChanged;
    private String displayedHistory="";
    private Button loadMoreButton;
    private final Button[] categoryButtons=new Button[6];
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
        String[] labels={"首页","分类","搜索","收藏","账号","设置"};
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
        body.removeAllViews();detailPlaybackLabel=null;playbackLabels.clear();cards.clear();loadMoreButton=null;scroll.scrollTo(0,0);
        for(int i=0;i<tabs.length;i++)tabs[i].setBackground(focusBackground(i==tab));
    }
    void select(int tab){
        begin(tab);
        switch(tab){
            case 0: home();break;
            case 1: categories();break;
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
        List<TitleItem> resume=new ArrayList<>();java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(PlaybackBookmarks.Entry e:bookmarks.all())if(seen.add(e.title.url))resume.add(e.title);
        if(!resume.isEmpty()){heading("继续观看");grid(resume.subList(0,Math.min(columns,resume.size())));}
        categoryStrip(true);
        if(source.accessDenied()){directoryUnavailable();return;}
        homeSection(0,new int[]{0,1,2,3});
    }
    private void homeSection(int offset,int[] sections){
        if(closed||selectedTab!=0||offset>=sections.length)return;
        int c=sections[offset],g=generation;
        TextView pending=text("正在加载…",16,MUTED,false);body.addView(pending);
        source.page(c,1,(items,failed)->{
            if(closed||g!=generation)return;
            body.removeView(pending);
            if(failed&&source.accessDenied()){directoryUnavailable();return;}
            if(!failed&&!items.isEmpty()){
                heading("热门"+CatalogPolicy.CATEGORIES[c]);
                for(TitleItem item:items)if(index.size()<1200||index.containsKey(item.url))index.put(item.url,item);
                grid(items.subList(0,Math.min(columns,items.size())));
            }else if(!failed){homeSection(offset+1,sections);return;}
            else {note("目录暂不可用");}
            action("更多"+CatalogPolicy.CATEGORIES[c],()->{category=c;begin(1);categories();categoryButtons[c].requestFocus();});
            if(failed)action("打开官方分类",()->host.web(TvRoutes.category(c)));
            homeSection(offset+1,sections);
        });
    }
    private void directoryUnavailable(){
        note("优酷暂未开放原生目录，请使用官方页面浏览。");
        action("打开优酷",()->host.web(NavigationPolicy.HOME));
        action("重试目录",()->{source.allowRetry();select(selectedTab);tabs[selectedTab].requestFocus();});
    }
    private void categories(){
        categoryStrip(false);
        heading(CatalogPolicy.CATEGORIES[category]);
        page=1;catalog.clear();
        if(source.accessDenied()){
            note("原生目录暂不可用");action("打开官方分类",()->host.web(TvRoutes.category(category)));
            action("重试目录",()->{source.allowRetry();select(1);categoryButtons[category].requestFocus();});return;
        }
        requestPage(false);
    }
    private void categoryStrip(boolean home){
        LinearLayout row=new LinearLayout(getContext());
        for(int i=0;i<CatalogPolicy.CATEGORIES.length;i++){
            final int n=i;Button b=button(CatalogPolicy.CATEGORIES[i],()->{
                category=n;begin(1);categories();categoryButtons[n].requestFocus();
            });
            categoryButtons[i]=b;
            b.setBackground(focusBackground(!home&&i==category));
            LayoutParams lp=new LayoutParams(0,dp(46),1);lp.setMargins(dp(3),0,dp(3),0);row.addView(b,lp);
        }
        body.addView(row,new LayoutParams(-1,dp(52)));
    }
    private void requestPage(boolean append){
        if(loading||closed)return;
        loading=true;final int g=generation,c=category,p=page;
        TextView loadingView=text("正在加载…",16,MUTED,false);
        if(append&&loadMoreButton!=null)loadMoreButton.setText("正在加载…");else body.addView(loadingView);
        source.page(c,p,(items,failed)->{
            if(closed||g!=generation)return;
            loading=false;body.removeView(loadingView);
            boolean restore=loadMoreButton!=null&&loadMoreButton.hasFocus();
            if(loadMoreButton!=null){body.removeView(loadMoreButton);loadMoreButton=null;}
            if(failed){
                LinearLayout errorBox=new LinearLayout(getContext());errorBox.setOrientation(VERTICAL);
                errorBox.addView(text(source.accessDenied()?"优酷暂未开放原生目录":"影视目录暂不可用",16,MUTED,false));
                Button retry=button("重试",()->{});errorBox.addView(retry,new LayoutParams(-1,dp(48)));
                Button official=button("打开优酷官方分类",()->host.web(TvRoutes.category(c)));
                errorBox.addView(official,new LayoutParams(-1,dp(48)));body.addView(errorBox);
                retry.setOnClickListener(v->{source.allowRetry();body.removeView(errorBox);page=p;loadMoreButton=button("正在加载…",()->{});body.addView(loadMoreButton,new LayoutParams(-1,dp(48)));loadMoreButton.requestFocus();requestPage(true);});
                if(restore&&!detail)retry.requestFocus();
                return;
            }
            List<TitleItem> added=new ArrayList<>();
            for(TitleItem item:items){
                if(index.size()<1200||index.containsKey(item.url))index.put(item.url,item);
                boolean duplicate=false;for(TitleItem x:catalog)if(x.url.equals(item.url)){duplicate=true;break;}
                if(!duplicate&&catalog.size()<120){catalog.add(item);added.add(item);}
            }
            if(added.isEmpty()){
                note(append?"没有更多内容":"暂无影视内容");
                action("打开优酷官方分类",()->host.web(TvRoutes.category(c)));
                if(restore&&!detail)tabs[selectedTab].requestFocus();return;
            }
            grid(added);
            if(restore&&!detail){View target=cards.get(added.get(0).url);if(target!=null)target.requestFocus();}
            if(page<5&&catalog.size()<120){
                Button more=button("加载更多",()->{});LayoutParams lp=new LayoutParams(-1,dp(48));
                lp.setMargins(0,dp(8),0,0);body.addView(more,lp);
                loadMoreButton=more;
                more.setOnClickListener(v->{if(!loading){page++;requestPage(true);}});
            }
        });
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
        input.setContentDescription("影视索引搜索（360），仅显示优酷官方链接");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        row.addView(input,new LayoutParams(0,dp(52),1));
        Runnable submit=()->{
            query=input.getText().toString().trim();
            android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if(ime!=null)ime.hideSoftInputFromWindow(input.getWindowToken(),0);
            begin(2);search();tabs[2].requestFocus();
            if(TvRoutes.search(query)!=null)searchIndex();
        };
        Button go=button("360 搜索",submit);row.addView(go,new LayoutParams(dp(125),dp(48)));
        input.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_SEARCH){submit.run();return true;}return false;});
        body.addView(row,new LayoutParams(-1,-2));
        note("影视名称发送至 360 影视索引，仅返回优酷链接。");

        if(!query.isEmpty()){
            String q=query.toLowerCase(Locale.ROOT);
            LinkedHashMap<String,TitleItem> matches=new LinkedHashMap<>();
            List<TitleItem> all=new ArrayList<>(index.values());all.addAll(library.items("favorites"));all.addAll(library.items("recent"));
            for(TitleItem x:all)if(x.name.toLowerCase(Locale.ROOT).contains(q))matches.put(x.url,x);
            action("优酷官方搜索",()->host.searchWeb(query));
            if(query.equals(remoteQuery)&&!remoteResults.isEmpty()){
                heading("影视搜索结果");grid(remoteResults.subList(0,Math.min(60,remoteResults.size())));
            }
            heading("本地目录结果");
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
        begin(1);categoryStrip(false);heading("官方网页影视");
        for(TitleItem item:results)if(index.size()<1200||index.containsKey(item.url))index.put(item.url,item);
        grid(results.subList(0,Math.min(60,results.size())));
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
        action("扫码登录",host::signIn);action("官方账号中心",host::account);
        action("从优酷首页登录",()->host.web(NavigationPolicy.HOME));
        note("使用手机优酷扫描官方二维码。");
        action("登录设置 / 清除登录",host::settings);
    }
    private void settingsScreen(){
        action("登录设置",host::settings);action("运行诊断",host::diagnostics);
        action("清除播放进度",()->new AlertDialog.Builder(getContext()).setTitle("清除全部本地播放进度？").setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{bookmarks.clear();select(5);tabs[5].requestFocus();}).show());
        action("打开优酷官方网站",()->host.web(NavigationPolicy.HOME));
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
