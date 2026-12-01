package com.ukoo.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.net.http.SslError;
import android.os.Bundle;
import android.os.Build;
import android.content.pm.PackageInfo;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.GeolocationPermissions;
import android.widget.ProgressBar;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayInputStream;

public final class MainActivity extends Activity {
    private FrameLayout root, browserFrame;
    private NativeTvView nativeTv;
    private boolean webMode,pageReady;
    private int loadRequestId,episodeRequestId;
    private AlertDialog episodeDialog;
    private PlayerPanel playerPanel;
    private PlaybackBookmarks bookmarks;
    private TitleItem activeTitle;
    private String selectedPlaybackUrl;
    private PlaybackState playbackState;
    private String observedVideo,trackedVideo;
    private String autoFrom,autoTarget;
    private int autoDuration;
    private int trackedDuration,lastSavedPosition=-1;
    private boolean resumedActivity,pollInFlight,officialFullscreenKeys;
    private int pollEpoch;
    private final android.os.Handler playbackHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable playbackPoll=()->pollPlayback();
    private String lastWebUrl=NavigationPolicy.HOME;
    private String publicSearchQuery;
    private int publicSearchId;
    private LinearLayout column, toolbar;
    private WebView browser;
    private CursorOverlay cursor;
    private Button homeButton;
    private Button lastNavButton;
    private boolean qrRequested;
    private boolean qrActionInFlight;
    private int qrAttempts;
    private int qrRequestId;
    private static final int QR_MAX_ATTEMPTS = 12;
    private ProgressBar progress;
    private TextView status;
    private AlertDialog mediaDialog;
    private PermissionRequest pendingMedia;
    private boolean compatibilityCookies;
    private boolean failed;
    private boolean cookieAvailable;
    private int navigationGeneration;
    private String pageState = "未加载";
    private String failure = "无";
    private View fullscreen;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private boolean mouseMode, resetting, destroyed, blocking;
    private boolean mouseConfirmDown;
    private long mouseConfirmAt;
    private int[] lastVideoDimensions;
    private int fitGeneration=-1,diagnosticId;
    private int rejectedTlsResources;
    private String pendingTopUrl;
    private boolean fitRequested,displayRestored,theaterMode;
    private int qualityRequestId,autoFitEpoch,autoFitAttempts;
    private boolean autoFitInFlight;
    private static final int MAX_AUTO_FIT_ATTEMPTS=30;
    private boolean playbackIntent,officialTheater,autoFitDone;
    private final Runnable autoFitProbe=()->probeAutoFit();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(18,25,35));
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        root.addView(column, new FrameLayout.LayoutParams(-1,-1));
        toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(16), dp(8), dp(16), dp(8));
        toolbar.setBackgroundColor(Color.rgb(18,25,35));
        homeButton = button(R.string.native_return, v -> returnToNative());
        button(R.string.native_player, v -> showPlaybackControls());
        button(R.string.official_fullscreen, v -> toggleTheater());
        button(R.string.collect_titles, v -> importVisibleTitles());
        button(R.string.cursor, v -> setMouseMode(true));
        button(R.string.tv_more, v -> showTools());
        lastNavButton=homeButton;
        column.addView(toolbar, new LinearLayout.LayoutParams(-1,-2));
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        column.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        status = new TextView(this);
        status.setTextSize(14);
        status.setTextColor(Color.rgb(203,218,235));
        status.setPadding(dp(12),0,dp(12),dp(3));
        status.setText(R.string.loading);
        column.addView(status,new LinearLayout.LayoutParams(-1,-2));
        browserFrame = new FrameLayout(this);
        column.addView(browserFrame, new LinearLayout.LayoutParams(-1,0,1));
        bookmarks=new PlaybackBookmarks(this);
        nativeTv=new NativeTvView(this,new NativeTvView.Host(){
            @Override public void browse(String url){activeTitle=null;selectedPlaybackUrl=null;openOfficial(url,false);if(browser!=null)browser.requestFocus();}
            @Override public void web(String url){activeTitle=null;selectedPlaybackUrl=null;openOfficial(url,true);}
            @Override public void play(TitleItem title,String url){activeTitle=title;selectedPlaybackUrl=url;openOfficial(url,false);if(browser!=null)browser.requestFocus();}
            @Override public void searchWeb(String query){openPublicSearch(query);}
            @Override public void signIn(){startQr();}
            @Override public void account(){openAccount();}
            @Override public void settings(){showSettings();}
            @Override public void diagnostics(){showDiagnostics();}
        });
        root.addView(nativeTv,new FrameLayout.LayoutParams(-1,-1));
        playerPanel=new PlayerPanel(this,new PlayerPanel.Host(){
            @Override public void command(int action){runPlayerCommand(action);}
            @Override public void episodes(){showOfficialEpisodes();}
            @Override public void speed(){showSpeed();}
            @Override public void next(){findNext(false);}
            @Override public void autoNext(){if(autoTarget!=null){cancelAutoNext();renderPlayerPanel();}else findNext(true);}
            @Override public void official(){showVideoTools();}
            @Override public void quality(){showQuality();}
            @Override public void bookmark(){toggleTracking();}
            @Override public void resume(){resumeBookmark();}
            @Override public void close(){hidePlayerPanel();}
            @Override public void leave(){returnToNative();}
        });
        playerPanel.setVisibility(View.GONE);
        root.addView(playerPanel,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        column.setVisibility(View.GONE);
        setContentView(root);
        nativeTv.restoreFocus();
    }

    private void enterWeb(){
        if(!webMode){
            nativeTv.rememberFocus();
            nativeTv.setVisibility(View.GONE);
            column.setVisibility(View.VISIBLE);
            webMode=true;
        }
    }
    private void returnToNative(){
        if(!webMode||resetting)return;
        hidePlayerPanel();stopPlaybackPolling();stopTracking();activeTitle=null;
        invalidatePage();
        cancelPublicSearch();cancelQr();cancelMediaRequest();exitFullscreen();setMouseMode(false);
        flushCookies();
        // Destroy the player when leaving, not merely hide a still-playing view.
        disposeBrowser();
        browserFrame.removeAllViews();
        column.setVisibility(View.GONE);webMode=false;
        nativeTv.setVisibility(View.VISIBLE);nativeTv.refreshPlaybackLabels();nativeTv.restoreFocus();
    }
    private void cancelPublicSearch(){publicSearchQuery=null;publicSearchId++;}
    private void openPublicSearch(String query){
        String url=TvRoutes.search(query);if(url==null)return;
        activeTitle=null;selectedPlaybackUrl=null;
        // Keep the visible official search page. Collection is an explicit user action.
        openOfficial(url,false);if(browser!=null)browser.requestFocus();
    }
    private void probePublicSearch(WebView view,int g,int id,int attempt){
        if(destroyed||!webMode||view!=browser||g!=navigationGeneration||id!=publicSearchId||publicSearchQuery==null||failed||!pageReady||!PublicLinks.matchesSearch(view.getUrl(),publicSearchQuery))return;
        view.evaluateJavascript(PublicLinks.SEARCH,raw->{
            if(destroyed||!webMode||view!=browser||g!=navigationGeneration||id!=publicSearchId||publicSearchQuery==null||!PublicLinks.matchesSearch(view.getUrl(),publicSearchQuery))return;
            java.util.List<TitleItem> result=PublicLinks.parse(raw);
            if(!result.isEmpty()){
                String query=publicSearchQuery;
                returnToNative();nativeTv.showRemoteSearch(query,result);
            }else if(attempt<3)view.postDelayed(()->probePublicSearch(view,g,id,attempt+1),900);
            else cancelPublicSearch();
        });
    }
    private interface EpisodeResult {void accept(java.util.List<TitleItem> items);}
    private void readEpisodes(EpisodeResult result){
        if(!playerPage()){officialEpisodeFallback();return;}
        WebView current=browser;int g=navigationGeneration;String key=ResumePolicy.key(current.getUrl());
        int id=++episodeRequestId;
        current.evaluateJavascript(PlayerPageGuard.bind(key,PublicLinks.EPISODES),raw->{
            if(destroyed||!resumedActivity||!webMode||!panelVisible()||!pageReady||id!=episodeRequestId||browser!=current||g!=navigationGeneration
                ||!key.equals(ResumePolicy.key(current.getUrl())))return;
            result.accept(PublicLinks.parse(raw));
        });
    }
    private void officialEpisodeFallback(){
        notice(R.string.native_episodes_unavailable);hidePlayerPanel();
        if(fullscreen!=null)exitFullscreen();setMouseMode(true);
    }
    private void showOfficialEpisodes(){
        readEpisodes(episodes->{
            if(episodes.isEmpty()){officialEpisodeFallback();return;}
            WebView current=browser;int g=navigationGeneration;String key=ResumePolicy.key(current.getUrl());
            episodeDialog=EpisodePicker.show(this,episodes,key,item->{
                if(samePage(current,g,key))openEpisode(item.url);
            });
        });
    }
    private void showSpeed(){
        if(!officialPlayer()){notice(R.string.native_player_unavailable);return;}
        WebView current=browser;int g=navigationGeneration;String url=current.getUrl();
        new AlertDialog.Builder(this).setTitle("播放倍速")
            .setItems(PlaybackRate.LABELS,(d,i)->{if(sameOfficial(current,g,url))officialControl(YoukuControls.speed(i));})
            .setNegativeButton(R.string.cancel,null).show();
    }
    private void findNext(boolean automatic){
        if(automatic&&(playbackState==null||!playerPage()||activeTitle==null
            ||!ResumePolicy.key(browser.getUrl()).equals(observedVideo)||playbackState.ended
            ||trackedVideo==null||!trackedVideo.equals(observedVideo))){
            notice(R.string.auto_requires_tracking);return;
        }
        readEpisodes(items->{
            java.util.List<String> labels=new java.util.ArrayList<>(),urls=new java.util.ArrayList<>();
            for(TitleItem item:items){labels.add(item.name);urls.add(item.url);}
            String key=ResumePolicy.key(browser.getUrl());
            int i=EpisodeOrder.nextIndex(labels,urls,key);
            if(i<0){notice(R.string.next_unavailable);return;}
            TitleItem next=items.get(i);
            if(!automatic){openEpisode(next.url);return;}
            final WebView current=browser;final int g=navigationGeneration;
            new AlertDialog.Builder(this).setTitle("本集结束后连播")
                .setMessage("确认正片结束后打开 "+next.name+"？仅本集有效，下一集仍由官方播放器授权播放。")
                .setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.allow,(d,w)->{
                    if(destroyed||!resumedActivity||browser!=current||g!=navigationGeneration||playbackState==null
                        ||!key.equals(ResumePolicy.key(current.getUrl()))||!key.equals(trackedVideo)
                        ||!ResumePolicy.sameDuration(trackedDuration,playbackState.duration))return;
                    autoFrom=key;autoTarget=next.url;autoDuration=trackedDuration;renderPlayerPanel();schedulePlayback(0);
                }).show();
        });
    }
    private void cancelAutoNext(){autoFrom=null;autoTarget=null;autoDuration=0;}
    private boolean maybeAutoNext(){
        if(autoTarget==null)return false;
        if(playbackState==null||trackedVideo==null||!autoFrom.equals(trackedVideo)||!autoFrom.equals(observedVideo)||!ResumePolicy.sameDuration(autoDuration,playbackState.duration)){
            cancelAutoNext();return false;
        }
        // Do not infer completion from a near-end timestamp or skip credits/ads.
        if(!playbackState.ended||playbackState.position<playbackState.duration-2)return false;
        if(!hasWindowFocus()){cancelAutoNext();return false;}
        String target=autoTarget;cancelAutoNext();
        bookmarks.remove(observedVideo);
        openEpisode(target);return true;
    }
    private void openEpisode(String url){selectedPlaybackUrl=url;openOfficial(url,true);}
    private boolean playerPage(){return pageReady&&!failed&&browser!=null&&ResumePolicy.key(browser.getUrl())!=null;}
    private boolean samePage(WebView view,int generation,String key){
        return !destroyed&&resumedActivity&&playerPage()&&browser==view&&navigationGeneration==generation&&key!=null&&key.equals(ResumePolicy.key(view.getUrl()));
    }
    private void invalidatePage(){
        stopAutoFit();playbackIntent=false;autoFitDone=false;autoFitAttempts=0;
        leaveTheater();
        pendingTopUrl=null;pageReady=false;navigationGeneration++;loadRequestId++;episodeRequestId++;
        cancelPointerGesture();lastVideoDimensions=null;fitGeneration=-1;fitRequested=false;displayRestored=false;diagnosticId++;rejectedTlsResources=0;
        if(episodeDialog!=null){episodeDialog.dismiss();episodeDialog=null;}
    }
    private boolean panelVisible(){return playerPanel!=null&&playerPanel.getVisibility()==View.VISIBLE;}
    private boolean officialPlayer(){return browser!=null&&pageReady&&!failed&&YoukuControls.playerHost(browser.getUrl());}
    private void showPlaybackControls(){
        if(!officialPlayer()){notice(R.string.native_player_unavailable);return;}
        if(!playbackIntent||autoFitAttempts>=MAX_AUTO_FIT_ATTEMPTS){playbackIntent=true;autoFitAttempts=0;}scheduleAutoFit(0);
        officialFullscreenKeys=false;setMouseMode(false);playerPanel.bringToFront();
        playerPanel.open(activeTitle==null?null:activeTitle.name);renderPlayerPanel();
        schedulePlayback(0);
    }
    private void hidePlayerPanel(){
        qualityRequestId++;
        if(!panelVisible())return;
        episodeRequestId++;
        if(episodeDialog!=null){episodeDialog.dismiss();episodeDialog=null;}
        playerPanel.setVisibility(View.GONE);
        if(fullscreen!=null)fullscreen.requestFocus();
        else if(browser!=null)browser.requestFocus();
    }
    private void renderPlayerPanel(){
        if(!panelVisible())return;
        boolean available=playerPage()&&bookmarks.forVideo(browser.getUrl())!=null;
        playerPanel.update(playbackState,trackedVideo!=null,available,autoTarget!=null,playerPage());
    }
    private void runPlayerCommand(int action){
        if(!officialPlayer()){notice(R.string.native_player_unavailable);return;}
        if(action==0)officialControl(YoukuControls.PLAY);
        else if(action==1||action==2)officialControl(YoukuControls.seek(action==1?-10:10));
    }
    private boolean sameOfficial(WebView view,int generation,String url){
        return !destroyed&&resumedActivity&&webMode&&browser==view&&generation==navigationGeneration
            &&officialPlayer()&&url.equals(view.getUrl());
    }
    private void officialControl(String action){
        if(!officialPlayer()||action==null){notice(R.string.native_player_unavailable);return;}
        WebView current=browser;int g=navigationGeneration;String url=current.getUrl();
        String script=YoukuControls.bind(url,action);if(script==null)return;
        current.evaluateJavascript(script,raw->{
            if(!sameOfficial(current,g,url))return;
            if(!YoukuControls.ok(raw)){
                notice(R.string.native_player_unavailable);
            }else if(YoukuControls.WEB_FULL.equals(action)){hidePlayerPanel();setMouseMode(false);if(theaterMode)leaveTheater();else{officialTheater=true;enterTheater();}}
            else if(YoukuControls.FULL.equals(action)){hidePlayerPanel();setMouseMode(false);}
            schedulePlayback(0);
        });
    }
    private void toggleTheater(){
        if(!officialPlayer()){notice(R.string.native_player_unavailable);return;}
        if(theaterMode){exitTheater();return;}
        if(fullscreen!=null){exitFullscreen();return;}
        WebView current=browser;int g=navigationGeneration;String url=current.getUrl();
        // App-owned immersive layout, independent of provider-specific fullscreen selectors.
        current.evaluateJavascript(VideoGeometry.READ,raw->{
            if(!sameOfficial(current,g,url))return;
            if(VideoGeometry.dimensions(VideoGeometry.parse(raw))==null){notice(R.string.fit_unavailable);return;}
            hidePlayerPanel();setMouseMode(false);playbackIntent=true;displayRestored=false;officialTheater=false;enterTheater();
            // Explicit immersive request also fits paused video after the new measured layout.
            current.postDelayed(()->{if(sameOfficial(current,g,url)&&theaterMode&&!displayRestored&&fullscreen==null)fitVideo(false);},350);
        });
    }
    private void exitTheater(){
        WebView current=browser;
        if(officialTheater&&officialPlayer())current.evaluateJavascript(YoukuControls.bind(current.getUrl(),YoukuControls.WEB_FULL),null);
        leaveTheater();restoreNavFocus();refitAfterLayout();
        if(current!=null&&!displayRestored){int g=navigationGeneration;String url=current.getUrl();
            current.postDelayed(()->{if(sameOfficial(current,g,url)&&!theaterMode&&fullscreen==null&&!displayRestored)fitVideo(false);},350);}
    }
    private void refitAfterLayout(){
        stopAutoFit();autoFitDone=false;autoFitAttempts=0;
        if(browser!=null)browser.post(()->{if(!destroyed&&webMode&&playbackIntent&&!displayRestored)scheduleAutoFit(250);});
    }
    private void enterTheater(){
        if(fullscreen!=null||theaterMode)return;
        theaterMode=true;toolbar.setVisibility(View.GONE);progress.setVisibility(View.GONE);status.setVisibility(View.GONE);
        if(browser!=null)browser.requestFocus();refitAfterLayout();
    }
    private void leaveTheater(){
        if(!theaterMode)return;
        theaterMode=false;officialTheater=false;toolbar.setVisibility(View.VISIBLE);updateStatus();
    }
    private void showQuality(){
        if(!officialPlayer()){notice(R.string.native_player_unavailable);return;}
        final int request=++qualityRequestId;
        WebView current=browser;int g=navigationGeneration;String url=current.getUrl();
        current.evaluateJavascript(YoukuControls.bind(url,YoukuControls.OPEN_QUALITY),raw->{
            if(!sameOfficial(current,g,url)||request!=qualityRequestId)return;
            current.postDelayed(()->readQuality(current,g,url,request,0),350);
        });
    }
    private void readQuality(WebView current,int g,String url,int request,int attempt){
        if(!sameOfficial(current,g,url)||request!=qualityRequestId)return;
        current.evaluateJavascript(YoukuControls.bind(url,YoukuControls.QUALITY_LIST),raw->{
            if(!sameOfficial(current,g,url)||request!=qualityRequestId)return;
            java.util.List<String> labels=YoukuControls.labels(raw);
            if(labels.isEmpty()){
                if(attempt<2)current.postDelayed(()->readQuality(current,g,url,request,attempt+1),400);
                else {notice(R.string.native_player_unavailable);hidePlayerPanel();if(fullscreen==null)setMouseMode(true);}
                return;
            }
            String[] choices=labels.toArray(new String[0]);
            new AlertDialog.Builder(this).setTitle("官方画质")
                .setItems(choices,(d,i)->{if(sameOfficial(current,g,url)&&request==qualityRequestId)officialControl(YoukuControls.quality(choices[i]));})
                .setNegativeButton(R.string.cancel,null).show();
        });
    }
    private void executePlayer(String script){
        if(!playerPage()||script==null||!resumedActivity)return;
        WebView current=browser;int g=navigationGeneration;String key=ResumePolicy.key(current.getUrl());
        current.evaluateJavascript(PlayerPageGuard.bind(key,script),result->{
            if(!samePage(current,g,key))return;
            if(!"\"ok\"".equals(result))notice(R.string.native_player_unavailable);
            schedulePlayback(0);
        });
    }
    private void toggleTracking(){
        if(trackedVideo!=null){cancelAutoNext();stopTracking();renderPlayerPanel();return;}
        if(activeTitle==null||!playerPage()||!PlayerPageGuard.owns(selectedPlaybackUrl,browser.getUrl())||playbackState==null||!ResumePolicy.valid(playbackState.position,playbackState.duration)
            ||!ResumePolicy.key(browser.getUrl()).equals(observedVideo)){
            notice(R.string.bookmark_unavailable);return;
        }
        final WebView current=browser;final int g=navigationGeneration;final String key=observedVideo;final int duration=playbackState.duration;
        new AlertDialog.Builder(this).setTitle(R.string.bookmark_confirm)
            .setMessage(R.string.bookmark_message).setNegativeButton(R.string.cancel,null)
            .setPositiveButton(R.string.allow,(d,w)->{
                if(!samePage(current,g,key)||playbackState==null||!key.equals(observedVideo)
                    ||!key.equals(ResumePolicy.key(current.getUrl()))||!ResumePolicy.sameDuration(duration,playbackState.duration))return;
                trackedVideo=key;trackedDuration=duration;lastSavedPosition=-1;
                persistPlayback();renderPlayerPanel();schedulePlayback(0);
            }).show();
    }
    private void resumeBookmark(){
        if(!playerPage()||playbackState==null){notice(R.string.bookmark_unavailable);return;}
        PlaybackBookmarks.Entry entry=bookmarks.forVideo(browser.getUrl());
        if(entry==null||!entry.url.equals(observedVideo)||!ResumePolicy.sameDuration(entry.duration,playbackState.duration)){
            notice(R.string.bookmark_unavailable);return;
        }
        final WebView current=browser;final int g=navigationGeneration;
        new AlertDialog.Builder(this).setTitle(R.string.resume_confirm)
            .setMessage(getString(R.string.resume_message,ResumePolicy.time(entry.position)))
            .setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.allow,(d,w)->{
                if(samePage(current,g,entry.url))
                    executePlayer(PlaybackState.resume(entry.position,entry.duration));
            }).show();
    }
    private void stopTracking(){cancelAutoNext();trackedVideo=null;trackedDuration=0;lastSavedPosition=-1;}
    private void persistPlayback(){
        if(trackedVideo==null||playbackState==null||activeTitle==null)return;
        if(!playerPage()||!PlayerPageGuard.owns(selectedPlaybackUrl,browser.getUrl())){stopTracking();return;}
        if(!trackedVideo.equals(observedVideo)||!ResumePolicy.sameDuration(trackedDuration,playbackState.duration)){
            stopTracking();return;
        }
        if(playbackState.ended){
            bookmarks.remove(trackedVideo);stopTracking();return;
        }
        if(ResumePolicy.valid(playbackState.position,playbackState.duration)
            &&(lastSavedPosition<0||Math.abs(playbackState.position-lastSavedPosition)>=5)){
            bookmarks.save(activeTitle,trackedVideo,playbackState.position,playbackState.duration);
            lastSavedPosition=playbackState.position;
        }
    }
    private void stopPlaybackPolling(){
        cancelAutoNext();pollEpoch++;pollInFlight=false;playbackHandler.removeCallbacks(playbackPoll);
        playbackState=null;observedVideo=null;
    }
    private void schedulePlayback(long delay){
        playbackHandler.removeCallbacks(playbackPoll);
        if(!destroyed&&resumedActivity&&webMode&&officialPlayer()&&(panelVisible()||trackedVideo!=null||autoTarget!=null))
            playbackHandler.postDelayed(playbackPoll,delay);
    }
    private void pollPlayback(){
        if(destroyed||!resumedActivity||!webMode||!officialPlayer()||(!panelVisible()&&trackedVideo==null&&autoTarget==null))return;
        if(pollInFlight){schedulePlayback(1000);return;}
        WebView current=browser;int g=navigationGeneration,epoch=++pollEpoch;
        String url=current.getUrl(),key=ResumePolicy.key(url);pollInFlight=true;
        // Recover from a renderer that never returns the evaluateJavascript callback.
        playbackHandler.postDelayed(()->{
            if(epoch==pollEpoch&&pollInFlight){pollEpoch++;pollInFlight=false;playbackState=null;observedVideo=null;stopTracking();renderPlayerPanel();schedulePlayback(1000);}
        },6000);
        current.evaluateJavascript(YoukuControls.bind(url,YoukuControls.STATUS),raw->{
            if(epoch!=pollEpoch||destroyed||browser!=current||g!=navigationGeneration)return;
            pollInFlight=false;
            if(!url.equals(current.getUrl())){cancelAutoNext();stopTracking();playbackState=null;observedVideo=null;renderPlayerPanel();schedulePlayback(1000);return;}
            playbackState=PlaybackState.parseBasic(raw);observedVideo=key;
            if(playbackState==null&&trackedVideo!=null)stopTracking();
            if(maybeAutoNext())return;
            persistPlayback();renderPlayerPanel();schedulePlayback(panelVisible()?1000:5000);
        });
    }

    private Button button(int label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setId(View.generateViewId());
        b.setText(label);
        b.setTextSize(17);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setTextColor(Color.WHITE);
        b.setGravity(Gravity.CENTER);
        b.setFocusable(true);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(8),0,dp(8),0);
        StateListDrawable bg=new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused},navBackground(0xff225c8d,0xffb8dfff));
        bg.addState(new int[]{android.R.attr.state_pressed},navBackground(0xff225c8d,0xffb8dfff));
        bg.addState(new int[]{},navBackground(0xff283442,0xff283442));
        b.setBackground(bg);
        b.setOnClickListener(v -> {
            lastNavButton=b;
            action.onClick(v);
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1f);
        lp.setMargins(dp(4),0,dp(4),0);
        toolbar.addView(b,lp);
        return b;
    }
    private GradientDrawable navBackground(int color,int stroke) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(8));
        d.setStroke(dp(2),stroke);
        return d;
    }

    @SuppressWarnings("deprecation")
    private void createBrowser() {
        WebView.setWebContentsDebuggingEnabled(false);
        browser = new WebView(this);
        WebSettings s = browser.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setGeolocationEnabled(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setSafeBrowsingEnabled(true);
        // Use the actual system WebView identity, not a spoofed desktop device.
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookieAvailable = true;
        cookies.setAcceptThirdPartyCookies(browser,compatibilityCookies);
        browser.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                if (view != browser || destroyed) return true;
                if (!req.isForMainFrame()) {
                    return !"https".equalsIgnoreCase(req.getUrl().getScheme());
                }
                if (NavigationPolicy.allows(req.getUrl().toString())) return false;
                markFailure("已阻止非优酷顶层跳转",R.string.blocked);
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                if (req.isForMainFrame() && !NavigationPolicy.allows(req.getUrl().toString())) {
                    return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",
                        java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                if(view!=browser||destroyed)return;
                stopAutoFit();autoFitDone=false;autoFitAttempts=0;
                playbackIntent=CatalogPolicy.video(url)!=null||(playbackIntent&&!pageReady&&NavigationPolicy.allows(url)&&!TvRoutes.isAccountPage(url)&&!PublicLinks.searchPage(url));
                cancelPointerGesture();lastVideoDimensions=null;fitGeneration=-1;fitRequested=false;displayRestored=false;diagnosticId++;rejectedTlsResources=0;
                leaveTheater();pendingTopUrl=url;pageReady=false;navigationGeneration++;episodeRequestId++;
                hidePlayerPanel();stopPlaybackPolling();stopTracking();
                qrActionInFlight=false;
                if (qrRequested && !TvRoutes.isAccountPage(url)) cancelQr();
                if(publicSearchQuery!=null&&!PublicLinks.matchesSearch(url,publicSearchQuery))cancelPublicSearch();
                cancelMediaRequest();
                if ("about:blank".equals(url)) return;
                failed = false;
                failure = "无";
                pageState = "加载中";
                updateStatus();
                if (!NavigationPolicy.allows(url)) {
                    view.stopLoading();
                    if (!blocking) {
                        blocking = true;
                        markFailure("非优酷顶层页面",R.string.blocked);
                        view.loadUrl("about:blank");
                        blocking = false;
                    }
                }
            }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler handler,SslError error) {
                handler.cancel();
                if(view!=browser||destroyed)return;
                String rejected=error.getUrl();
                // All certificate failures are canceled; a failed subresource does not establish top-level failure.
                if(rejected!=null&&(rejected.equals(view.getUrl())||(!pageReady&&(rejected.equals(pendingTopUrl)||rejected.equals(lastWebUrl)))))markFailure("TLS 证书验证失败",R.string.tls_error);
                else rejectedTlsResources++;
            }
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error) {
                if (view==browser&&!destroyed&&request.isForMainFrame()) markFailure("网络错误 " + error.getErrorCode(),R.string.load_error);
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (view==browser&&!destroyed&&request.isForMainFrame()) markFailure("HTTP " + response.getStatusCode(),R.string.load_error);
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (destroyed || view != browser || !NavigationPolicy.allows(url)||!url.equals(view.getUrl())) return;
                flushCookies();
                if (!failed) {
                    pageReady=true;
                    if(ResumePolicy.key(url)!=null&&activeTitle!=null&&!PlayerPageGuard.owns(selectedPlaybackUrl,url)){activeTitle=null;selectedPlaybackUrl=null;}
                    pageState = "页面已加载";
                    updateStatus();scheduleAutoFit(500);
                    if (qrRequested && TvRoutes.isAccountPage(url)) attemptQr(view,navigationGeneration);
                    if(publicSearchQuery!=null&&PublicLinks.matchesSearch(url,publicSearchQuery)){
                        final int g=navigationGeneration,id=publicSearchId;
                        view.postDelayed(()->probePublicSearch(view,g,id,1),900);
                    }
                }
            }
            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                if (view != browser) return true; // Old WebView was already removed and destroyed.
                invalidatePage();
                hidePlayerPanel();stopPlaybackPolling();stopTracking();
                cancelQr();
                cancelMediaRequest();
                exitFullscreen();
                setMouseMode(false);
                // Android requires removing and destroying the unusable WebView.
                browserFrame.removeView(view);
                view.destroy();
                browser = null;
                if (cursor != null) { browserFrame.removeView(cursor); cursor=null; }
                markFailure("WebView 渲染进程退出",R.string.renderer_error);
                homeButton.requestFocus();
                return true;
            }
        });
        final WebView owner=browser;
        browser.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest request) {
                // Only normal protected-media permission, explicitly approved by the viewer.
                // Never request or grant camera, microphone, location or unknown resources.
                if(owner!=browser||destroyed||failed){request.deny();return;}
                requestProtectedMedia(request);
            }
            @Override public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingMedia == request) {
                    pendingMedia=null;
                    if (mediaDialog != null) { mediaDialog.dismiss(); mediaDialog=null; }
                }
            }
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin,false,false);
            }
            @Override public void onProgressChanged(WebView view,int value) {
                if (view != browser) return;
                progress.setProgress(value);
                progress.setVisibility(!theaterMode&&value < 100 && !failed ? View.VISIBLE : View.GONE);
            }
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (owner!=browser||destroyed||!webMode||fullscreen != null) { callback.onCustomViewHidden(); return; }
                hidePlayerPanel();officialFullscreenKeys=false;
                setMouseMode(false);
                stopAutoFit();fullscreen = view;
                fullscreenCallback = callback;
                column.setVisibility(View.GONE);
                root.setBackgroundColor(Color.BLACK);
                root.addView(view,new FrameLayout.LayoutParams(-1,-1));
                view.requestFocus();
                final int g=navigationGeneration;final String url=owner.getUrl();
                if(fitRequested&&!displayRestored&&NavigationPolicy.allows(url)){
                    if(fitRequested&&lastVideoDimensions!=null&&fitGeneration==g)view.post(()->{if(fullscreen==view&&g==navigationGeneration&&!displayRestored)fitFullscreen(lastVideoDimensions,false);});
                    owner.evaluateJavascript(VideoGeometry.READ,raw->{
                        if(destroyed||owner!=browser||fullscreen!=view||g!=navigationGeneration||displayRestored||!url.equals(owner.getUrl()))return;
                        int[] dims=VideoGeometry.dimensions(VideoGeometry.parse(raw));
                        if(dims!=null){lastVideoDimensions=dims;fitGeneration=g;fitFullscreen(dims,false);}
                    });
                }
            }
            @Override public void onHideCustomView() { if(owner==browser)exitFullscreen(); }
        });
        browser.setDownloadListener((url,ua,disposition,mime,length) -> notice(R.string.blocked));
        browser.setFocusable(true);
        browser.setFocusableInTouchMode(true);
        browserFrame.addView(browser,new FrameLayout.LayoutParams(-1,-1));
        cursor = new CursorOverlay();
        browserFrame.addView(cursor,new FrameLayout.LayoutParams(-1,-1));
        cursor.setVisibility(View.GONE);
    }

    private int dp(float n) { return (int)(n*getResources().getDisplayMetrics().density+0.5f); }
    private void notice(int res) { if (!destroyed) Toast.makeText(this,res,Toast.LENGTH_SHORT).show(); }
    private void openHome() { openOfficial(NavigationPolicy.HOME,false); }
    private void openAccount() { openOfficial(NavigationPolicy.ACCOUNT,false); if(browser!=null)browser.requestFocus(); }
    private void restoreNavFocus() {
        (lastNavButton == null ? homeButton : lastNavButton).requestFocus();
    }
    private void loginOnCurrentPage(){
        WebView current=browser;
        if(current==null||failed||!pageReady){notice(R.string.qr_manual);return;}
        String url=current.getUrl(),script=OfficialLogin.onPage(url);
        if(script==null){notice(R.string.qr_manual);return;}
        int g=navigationGeneration;
        current.evaluateJavascript(script,result->{
            if(destroyed||!resumedActivity||current!=browser||g!=navigationGeneration||!url.equals(current.getUrl()))return;
            if(OfficialLogin.opened(result)){notice(R.string.qr_opened);}
            else if("\"activated\"".equals(result)){notice(R.string.login_activated);}
            else if("\"challenge\"".equals(result)){notice(R.string.official_challenge);}
            else notice(R.string.qr_manual);
        });
    }
    private void loginFromPlayer(){
        if(!officialPlayer()){notice(R.string.native_player_unavailable);return;}
        hidePlayerPanel();if(fullscreen!=null)exitFullscreen();leaveTheater();
        loginOnCurrentPage();
    }
    private void startQr() {
        openOfficial(NavigationPolicy.ACCOUNT,true,true);
    }
    private void cancelQr() {
        qrRequestId++;
        qrRequested=false;
        qrActionInFlight=false;
        qrAttempts=0;
    }
    private void attemptQr(WebView view,int generation) {
        if (!qrRequested || qrActionInFlight || destroyed || resetting || failed || view!=browser
                || generation!=navigationGeneration || !TvRoutes.isAccountPage(view.getUrl())) return;
        final int requestId=qrRequestId;
        qrActionInFlight=true;
        qrAttempts++;
        view.evaluateJavascript(OfficialLogin.OPEN_SCRIPT,result->{
            if (!qrRequested || destroyed || resetting || view!=browser || generation!=navigationGeneration || requestId!=qrRequestId) return;
            qrActionInFlight=false;
            if ("\"challenge\"".equals(result)) {cancelQr();status.setText(R.string.qr_manual);status.setVisibility(View.VISIBLE);return;}
            if (OfficialLogin.opened(result)) {
                cancelQr();
                status.setText(R.string.qr_opened);
                status.setVisibility(View.VISIBLE);
                return;
            }
            if (qrAttempts>=QR_MAX_ATTEMPTS) {
                cancelQr();
                status.setText(R.string.qr_manual);
                status.setVisibility(View.VISIBLE);
                return;
            }
            view.postDelayed(()->{
                if(requestId==qrRequestId) attemptQr(view,generation);
            },500);
        });
    }
    private void showTools() {
        setMouseMode(false);
        new AlertDialog.Builder(this).setTitle(R.string.tv_more)
            .setItems(R.array.tool_actions,(d,index)->{
                switch(index) {
                    case 0: setMouseMode(true); break;
                    case 1: retryPage(); break;
                    case 2: if(browser!=null) { browser.zoomIn(); setMouseMode(true); } break;
                    case 3: if(browser!=null) { browser.zoomOut(); setMouseMode(true); } break;
                    case 4: showDiagnostics(); break;
                    case 5: showSettings(); break;
                    case 6: fitVideo(); break;
                    case 7: importVisibleTitles(); break;
                    case 8: loginOnCurrentPage(); break;
                    default: break;
                }
            }).setNegativeButton(R.string.cancel,null).show();
    }
    private void openOfficial(String url,boolean pointer) { openOfficial(url,pointer,false); }
    private void openOfficial(String url,boolean pointer,boolean qr) {openOfficial(url,pointer,qr,null);}
    private void openOfficial(String url,boolean pointer,boolean qr,String searchQuery) {
        if (resetting || destroyed || !NavigationPolicy.allows(url)) return;
        invalidatePage();cancelMediaRequest();
        enterWeb();
        cancelPublicSearch();
        hidePlayerPanel();stopPlaybackPolling();stopTracking();
        lastWebUrl=url;
        cancelQr();
        if (browser == null) {
            try {
                browserFrame.removeAllViews();
                createBrowser();
            } catch (RuntimeException unavailable) {
                disposeBrowser();
                markFailure("WebView 初始化失败",R.string.webview_error);
                return;
            }
        }
        exitFullscreen();
        setMouseMode(false);
        qrRequested=qr;
        publicSearchQuery=searchQuery;
        failed=false;failure="无";pageState="加载中";updateStatus();
        if (qr) {
            status.setText(R.string.qr_wait);
            status.setVisibility(View.VISIBLE);
        }
        playbackIntent=CatalogPolicy.video(url)!=null;
        pendingTopUrl=url;browser.loadUrl(url);
        homeButton.requestFocus();
        if (qr) {
            final int requestId=qrRequestId;
            WebView current=browser;
            current.postDelayed(()->{
                if(!destroyed && browser==current && qrRequested && requestId==qrRequestId) {
                    cancelQr();
                    status.setText(R.string.qr_manual);
                    status.setVisibility(View.VISIBLE);
                }
            },15000);
        }
        if (pointer) {
            WebView current=browser;int request=loadRequestId;
            current.post(() -> {
                if (browser == current && request==loadRequestId && !destroyed && !resetting) setMouseMode(true);
            });
        }
    }
    private void retryPage() {
        if (resetting) return;
        if (qrRequested) { cancelQr(); return; }
        String current = browser == null ? null : browser.getUrl();
        openOfficial(NavigationPolicy.allows(current) ? current : lastWebUrl,false);
    }
    private void flushCookies() {
        if (cookieAvailable) CookieManager.getInstance().flush();
    }
    private void updateStatus() {
        status.setText(pageState + (failed ? " · " + failure : ""));
        status.setVisibility(!theaterMode&&(failed || qrRequested || "加载中".equals(pageState)) ? View.VISIBLE : View.GONE);
        if (failed) { stopAutoFit();progress.setVisibility(View.INVISIBLE); cancelQr();cancelPublicSearch();hidePlayerPanel();stopPlaybackPolling();stopTracking(); }
    }
    private void markFailure(String reason,int message) {
        pageReady=false;failed=true;
        failure=reason;
        pageState="加载异常";
        updateStatus();
        notice(message);
    }
    private void cancelMediaRequest() {
        PermissionRequest old=pendingMedia;
        pendingMedia=null;
        if (mediaDialog != null) { mediaDialog.dismiss(); mediaDialog=null; }
        if (old != null) old.deny();
    }
    private void requestProtectedMedia(PermissionRequest request) {
        if (destroyed || resetting || failed || !resumedActivity || browser == null
                || !NavigationPolicy.allowsProtectedMedia(browser.getUrl(),request.getOrigin().toString(),request.getResources())) {
            request.deny();
            return;
        }
        cancelMediaRequest();
        setMouseMode(false);
        pendingMedia=request;
        mediaDialog=new AlertDialog.Builder(this)
            .setTitle(R.string.media_title).setMessage(R.string.media_message)
            .setPositiveButton(R.string.allow,(d,w)->finishMediaRequest(request,true))
            .setNegativeButton(R.string.cancel,(d,w)->finishMediaRequest(request,false))
            .setOnCancelListener(d->finishMediaRequest(request,false)).create();
        mediaDialog.show();
    }
    private void finishMediaRequest(PermissionRequest request,boolean allow) {
        if (pendingMedia != request) return;
        pendingMedia=null;
        mediaDialog=null;
        if (allow && !destroyed && !resetting && resumedActivity && !failed && browser != null
            && NavigationPolicy.allowsProtectedMedia(browser.getUrl(),request.getOrigin().toString(),request.getResources())) {
            request.grant(new String[]{PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID});
        } else request.deny();
    }
    private void showSettings() {
        String[] options = {getString(R.string.cookie_compat) + (compatibilityCookies ? "：开" : "：关"),getString(R.string.reset)};
        new AlertDialog.Builder(this).setTitle(R.string.settings).setItems(options,(d,index)->{
            if (index==1) { confirmReset(); return; }
            if (compatibilityCookies) { setCompatibilityCookies(false); return; }
            new AlertDialog.Builder(this).setTitle(R.string.cookie_compat)
                .setMessage(R.string.cookie_message).setNegativeButton(R.string.cancel,null)
                .setPositiveButton(R.string.allow,(dialog,w)->setCompatibilityCookies(true)).show();
        }).setNegativeButton(R.string.cancel,null).show();
    }
    private void setCompatibilityCookies(boolean enabled) {
        compatibilityCookies=enabled;
        if (browser != null) CookieManager.getInstance().setAcceptThirdPartyCookies(browser,enabled);
        notice(enabled ? R.string.cookie_on : R.string.cookie_off);
    }
    private void importVisibleTitles(){
        WebView current=browser;
        if(current==null||failed||!pageReady||!NavigationPolicy.allows(current.getUrl())){notice(R.string.import_unavailable);return;}
        final int g=navigationGeneration;
        final String url=current.getUrl();
        current.evaluateJavascript(PublicLinks.BROWSE,raw->{
            if(destroyed||!resumedActivity||current!=browser||g!=navigationGeneration||!url.equals(current.getUrl()))return;
            java.util.List<TitleItem> items=PublicLinks.parse(raw);
            if(items.isEmpty()){notice(R.string.import_unavailable);return;}
            returnToNative();nativeTv.showWebsiteTitles(items);
        });
    }
    private void showVideoTools(){
        setMouseMode(false);
        new AlertDialog.Builder(this).setTitle("视频显示")
            .setItems(new String[]{"适应屏幕","显示诊断","画质 / 字幕（官方控制）","恢复原始显示","沉浸播放","优酷播放器全屏","登录优酷（当前页面）","优酷网页全屏"},(d,i)->{
                if(i==0){hidePlayerPanel();fitVideo();}else if(i==1)showDiagnostics();
                else if(i==3){hidePlayerPanel();restoreVideoDisplay();}
                else if(i==4){toggleTheater();}
                else if(i==5){officialControl(YoukuControls.FULL);}
                else if(i==6){loginFromPlayer();}
                else if(i==7){officialControl(YoukuControls.WEB_FULL);}
                else{hidePlayerPanel();if(fullscreen!=null){officialFullscreenKeys=true;fullscreen.requestFocus();notice(R.string.official_fullscreen_keys);}else setMouseMode(true);}
            }).setNegativeButton(R.string.cancel,null).show();
    }
    private void stopAutoFit(){
        autoFitEpoch++;autoFitInFlight=false;playbackHandler.removeCallbacks(autoFitProbe);
    }
    private void scheduleAutoFit(long delay){
        playbackHandler.removeCallbacks(autoFitProbe);
        if(!destroyed&&resumedActivity&&webMode&&pageReady&&!failed&&browser!=null&&fullscreen==null
            &&playbackIntent&&!displayRestored&&!autoFitDone&&!autoFitInFlight&&autoFitAttempts<MAX_AUTO_FIT_ATTEMPTS)playbackHandler.postDelayed(autoFitProbe,delay);
    }
    private void probeAutoFit(){
        WebView current=browser;
        if(current==null||!resumedActivity||!webMode||!pageReady||failed||fullscreen!=null||!playbackIntent||displayRestored||autoFitDone||autoFitInFlight||autoFitAttempts>=MAX_AUTO_FIT_ATTEMPTS)return;
        String url=current.getUrl();if(!NavigationPolicy.allows(url))return;
        int g=navigationGeneration,epoch=++autoFitEpoch;autoFitAttempts++;autoFitInFlight=true;
        try{
            java.net.URI uri=new java.net.URI(url);
            String script=VideoGeometry.fit(uri.getHost(),uri.getRawPath(),current.getWidth(),current.getHeight(),true);
            if(script==null){autoFitInFlight=false;scheduleAutoFit(1500);return;}
            playbackHandler.postDelayed(()->{if(epoch==autoFitEpoch){autoFitEpoch++;autoFitInFlight=false;scheduleAutoFit(2000);}},5000);
            current.evaluateJavascript(script,raw->{
                if(epoch!=autoFitEpoch||!sameOfficial(current,g,url)||displayRestored||fullscreen!=null)return;
                autoFitEpoch++;autoFitInFlight=false;
                org.json.JSONObject geometry=VideoGeometry.parse(raw);
                if(geometry!=null&&geometry.optBoolean("challenge")){playbackIntent=false;stopAutoFit();return;}
                int[] dims=VideoGeometry.dimensions(geometry);
                if(dims!=null){autoFitDone=true;lastVideoDimensions=dims;fitGeneration=g;}
                else scheduleAutoFit(2000);
            });
        }catch(Exception ignored){autoFitInFlight=false;scheduleAutoFit(2000);}
    }
    private void fitVideo(){fitVideo(true);}
    private void fitVideo(boolean notify){
        WebView current=browser;
        if(current==null||failed||!NavigationPolicy.allows(current.getUrl())){if(notify)notice(R.string.fit_unavailable);return;}
        final int g=navigationGeneration;
        final String url=current.getUrl();
        stopAutoFit();final int request=autoFitEpoch;displayRestored=false;fitRequested=notify;autoFitDone=false;
        if(fullscreen!=null&&lastVideoDimensions!=null&&fitGeneration==g){
            fitFullscreen(lastVideoDimensions,notify);return;
        }
        try{
            java.net.URI uri=new java.net.URI(url);
            // URI path is encoded in JS as a literal; query/credentials are never read or logged.
            String script=fullscreen!=null?VideoGeometry.READ:VideoGeometry.fit(uri.getHost(),uri.getRawPath(),current.getWidth(),current.getHeight());
            current.evaluateJavascript(script,raw->{
                if(destroyed||!resumedActivity||current!=browser||g!=navigationGeneration||request!=autoFitEpoch||!url.equals(current.getUrl()))return;
                int[] dims=VideoGeometry.dimensions(VideoGeometry.parse(raw));
                if(dims==null){if(notify)notice(R.string.fit_unavailable);else scheduleAutoFit(1500);return;}
                lastVideoDimensions=dims;fitGeneration=g;
                if(displayRestored)return;autoFitDone=true;
                if(fullscreen!=null)fitFullscreen(dims,notify);else if(notify)notice(R.string.fit_applied);
            });
        }catch(Exception ignored){if(notify)notice(R.string.fit_unavailable);}
    }
    private void restoreVideoDisplay(){
        stopAutoFit();displayRestored=true;fitRequested=false;autoFitDone=false;
        if(fullscreen!=null)fullscreen.setLayoutParams(new FrameLayout.LayoutParams(-1,-1));
        WebView current=browser;
        if(current==null||!NavigationPolicy.allows(current.getUrl()))return;
        try{java.net.URI uri=new java.net.URI(current.getUrl());current.evaluateJavascript(VideoGeometry.restore(uri.getHost(),uri.getRawPath()),null);}
        catch(Exception ignored){}
    }
    private void fitFullscreen(int[] dimensions,boolean notify){
        View view=fullscreen;if(view==null||dimensions==null)return;
        int[] size=VideoLayoutPolicy.fit(root.getWidth(),root.getHeight(),dimensions[0],dimensions[1]);
        if(size==null){if(notify)notice(R.string.fit_unavailable);return;}
        root.setBackgroundColor(Color.BLACK);
        view.setLayoutParams(new FrameLayout.LayoutParams(size[0],size[1],Gravity.CENTER));
        view.requestLayout();if(notify)notice(R.string.fit_applied);
    }
    private void showDiagnostics() {
        String summary=diagnosticBase();
        WebView current=browser;
        if(current==null||!NavigationPolicy.allows(current.getUrl())){
            showDiagnosticDialog(summary+"\n视频布局：没有打开官方网页");return;
        }
        final int g=navigationGeneration,id=++diagnosticId;final String url=current.getUrl();
        playbackHandler.postDelayed(()->{if(!destroyed&&resumedActivity&&current==browser&&g==navigationGeneration&&id==diagnosticId){diagnosticId++;showDiagnosticDialog(summary+"\n视频布局：网页未返回诊断（可能为独立播放器）");}},5000);
        current.evaluateJavascript(VideoGeometry.READ,raw->{
            if(destroyed||!resumedActivity||current!=browser||g!=navigationGeneration||id!=diagnosticId||!url.equals(current.getUrl()))return;
            diagnosticId++;
            org.json.JSONObject geometry=VideoGeometry.parse(raw);
            int[] dims=VideoGeometry.dimensions(geometry);
            if(dims!=null){lastVideoDimensions=dims;fitGeneration=g;}
            showDiagnosticDialog(summary+"\n"+VideoGeometry.describe(geometry));
        });
    }
    private String diagnosticBase() {
        PackageInfo info = WebView.getCurrentWebViewPackage();
        android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
        Runtime runtime=Runtime.getRuntime();
        return "Android "+Build.VERSION.RELEASE+" / API "+Build.VERSION.SDK_INT
            +"\nWebView："+(info==null?"未知":info.packageName+" "+info.versionName)
            +"\n屏幕："+metrics.widthPixels+" × "+metrics.heightPixels
            +"\n根布局："+root.getWidth()+" × "+root.getHeight()
            +"\n网页容器："+browserFrame.getWidth()+" × "+browserFrame.getHeight()
            +"\n全屏容器："+(fullscreen==null?"未进入":fullscreen.getWidth()+" × "+fullscreen.getHeight())
            +"\n沉浸显示："+theaterMode+" / 适屏已尝试："+autoFitDone
            +"\n页面类型："+(browser==null?"无":ResumePolicy.key(browser.getUrl())!=null?"标准剧集":NavigationPolicy.allowsPlayerPage(browser.getUrl())?"其他官方播放域页面":"官方网页")
            +"\nJava 堆使用："+((runtime.totalMemory()-runtime.freeMemory())/1048576)+" MiB"
            +"\n页面："+pageState+"\n异常："+failure
            +"\n被拒绝的 TLS 子资源："+rejectedTlsResources
            +"\n第三方 Cookie："+(compatibilityCookies?"本次运行允许":"默认禁止")
            +"\n会员权限：由优酷官方页面确认";
    }
    private void showDiagnosticDialog(String message) {
        if (!destroyed && !isFinishing()) new AlertDialog.Builder(this)
            .setTitle(R.string.diagnostics).setMessage(message)
            .setPositiveButton(R.string.close,null).show();
    }

    private void exitFullscreen() {
        if (fullscreen == null) return;
        hidePlayerPanel();
        View old = fullscreen;
        WebChromeClient.CustomViewCallback callback = fullscreenCallback;
        fullscreen = null;
        fullscreenCallback = null;officialFullscreenKeys=false;
        root.removeView(old);
        root.setBackgroundColor(Color.rgb(18,25,35));
        column.setVisibility(View.VISIBLE);
        if (callback != null) callback.onCustomViewHidden();
        if (browser != null) browser.requestFocus();refitAfterLayout();
    }

    private void cancelPointerGesture(){mouseConfirmDown=false;if(cursor!=null)cursor.cancelDrag();}
    private void setMouseMode(boolean active) {
        cancelPointerGesture();
        if (cursor == null || browser == null) {mouseMode=false;mouseConfirmDown=false;return;}
        mouseMode = active && fullscreen == null && !resetting;
        mouseConfirmDown = false;
        cursor.setVisibility(mouseMode ? View.VISIBLE : View.GONE);
        if (mouseMode) {
            cursor.post(() -> { if (cursor != null && mouseMode) cursor.center(); });
            browser.requestFocus();
            notice(R.string.cursor_hint);
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        if(webMode&&hasWindowFocus()&&!panelVisible()&&(key==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE||key==KeyEvent.KEYCODE_MEDIA_REWIND||key==KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)){
            if(event.getAction()==KeyEvent.ACTION_UP)runPlayerCommand(key==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE?0:key==KeyEvent.KEYCODE_MEDIA_REWIND?1:2);return true;
        }
        if(panelVisible()&&hasWindowFocus()&&event.getAction()==KeyEvent.ACTION_DOWN
            &&(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT)){
            View focused=getCurrentFocus();
            if(focused==null||!playerPanel.containsFocusView(focused))playerPanel.requestControlFocus();
            else {
                int direction=key==KeyEvent.KEYCODE_DPAD_UP?View.FOCUS_UP:key==KeyEvent.KEYCODE_DPAD_DOWN?View.FOCUS_DOWN:key==KeyEvent.KEYCODE_DPAD_LEFT?View.FOCUS_LEFT:View.FOCUS_RIGHT;
                View next=android.view.FocusFinder.getInstance().findNextFocus(playerPanel,focused,direction);
                if(next!=null&&playerPanel.containsFocusView(next))next.requestFocus();
            }
            return true;
        }
        if(hasWindowFocus()&&(fullscreen!=null||theaterMode)&&!panelVisible()&&(key==KeyEvent.KEYCODE_MENU||key==KeyEvent.KEYCODE_INFO)){
            if(event.getAction()==KeyEvent.ACTION_UP)showVideoTools();return true;
        }
        if(hasWindowFocus()&&browser!=null&&!mouseMode&&!panelVisible()&&(fullscreen!=null||theaterMode)
            &&(key==KeyEvent.KEYCODE_MENU||key==KeyEvent.KEYCODE_INFO||
               (!officialFullscreenKeys&&(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER)))){
            if(event.getAction()==KeyEvent.ACTION_UP)showPlaybackControls();return true;
        }
        if (!mouseMode || cursor == null || browser == null || !hasWindowFocus()) return super.dispatchKeyEvent(event);
        boolean confirm = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        boolean direction = key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN
            || key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (key == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                cancelPublicSearch();
                if(qrRequested) { cancelQr(); updateStatus(); }
                setMouseMode(false);
                restoreNavFocus();
            }
            return true;
        }
        if (confirm) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0){mouseConfirmDown=true;mouseConfirmAt=SystemClock.uptimeMillis();}
            if (event.getAction() == KeyEvent.ACTION_UP && mouseConfirmDown) {
                mouseConfirmDown=false;
                if(event.isCanceled())cursor.cancelDrag();
                else if(cursor.dragging())cursor.endDrag();
                else if(SystemClock.uptimeMillis()-mouseConfirmAt>=650)cursor.startDrag();
                else cursor.click();
            }
            return true;
        }
        if (direction) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) cursor.move(key,event.getRepeatCount());
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override public void onBackPressed() {
        if (resetting) return;
        if(panelVisible()){hidePlayerPanel();return;}
        if (!webMode) { if(!nativeTv.back())super.onBackPressed(); return; }
        if (fullscreen != null) { exitFullscreen(); return; }
        if(theaterMode){exitTheater();return;}
        cancelPublicSearch();
        if (qrRequested) { cancelQr(); updateStatus(); }
        if (mouseMode) { setMouseMode(false); restoreNavFocus(); return; }
        if (browser != null && browser.hasFocus()) { restoreNavFocus(); return; }
        if(browser!=null&&browser.canGoBack()){
            android.webkit.WebBackForwardList history=browser.copyBackForwardList();
            int previous=history.getCurrentIndex()-1;
            if(previous>=0&&NavigationPolicy.allows(history.getItemAtIndex(previous).getUrl())){
                invalidatePage();cancelMediaRequest();hidePlayerPanel();stopPlaybackPolling();stopTracking();activeTitle=null;selectedPlaybackUrl=null;
                browser.goBack();browser.requestFocus();return;
            }
        }
        returnToNative();
    }

    private void confirmReset() {
        if (resetting) return;
        new AlertDialog.Builder(this).setTitle(R.string.reset_title)
            .setMessage(R.string.reset_message)
            .setNegativeButton(R.string.cancel,null)
            .setPositiveButton(R.string.confirm,(d,w) -> resetSession()).show();
    }

    private void resetSession() {
        if (resetting) return;
        if(browser==null){
            try{createBrowser();}catch(RuntimeException unavailable){disposeBrowser();notice(R.string.webview_error);return;}
        }
        resetting = true;
        invalidatePage();cancelPublicSearch();activeTitle=null;
        hidePlayerPanel();stopPlaybackPolling();stopTracking();
        cancelQr();
        compatibilityCookies=false;
        cancelMediaRequest();
        setMouseMode(false);
        exitFullscreen();
        disposeBrowser();
        WebStorage.getInstance().deleteAllData();
        CookieManager.getInstance().removeAllCookies(removed -> {
            CookieManager.getInstance().flush();
            if (destroyed) return;
            resetting = false;
            try {
                if(webMode){createBrowser();openOfficial(NavigationPolicy.HOME,false);homeButton.requestFocus();}
                else nativeTv.restoreFocus();
                notice(R.string.reset_done);
            } catch (RuntimeException unavailable) { notice(R.string.webview_error); }
        });
    }

    private void disposeBrowser() {
        invalidatePage();stopPlaybackPolling();stopTracking();
        if (browser != null) {
            WebView old=browser;
            browser=null;
            old.stopLoading();
            if (resetting) {
                old.clearHistory();
                old.clearCache(true);
                old.clearFormData();
            }
            browserFrame.removeView(old);
            old.destroy();
        }
        if (cursor != null) { browserFrame.removeView(cursor); cursor = null; }
    }
    @Override public void onWindowFocusChanged(boolean hasFocus){super.onWindowFocusChanged(hasFocus);if(!hasFocus)cancelPointerGesture();}
    @Override protected void onPause() {
        cancelPointerGesture();
        stopAutoFit();resumedActivity=false;cancelPublicSearch();cancelQr();cancelMediaRequest();stopPlaybackPolling();stopTracking();
        if (browser != null) browser.onPause();
        flushCookies();
        super.onPause();
    }
    @Override protected void onStop() {
        // WebView.onPause alone does not guarantee HTML media has stopped.
        if(webMode&&!resetting&&!destroyed)returnToNative();
        super.onStop();
    }
    @Override protected void onResume() {
        super.onResume();resumedActivity=true;
        if (browser != null) browser.onResume();
        schedulePlayback(0);scheduleAutoFit(500);
    }
    @Override protected void onDestroy() {
        destroyed = true;
        playbackHandler.removeCallbacksAndMessages(null);stopPlaybackPolling();stopTracking();
        if(nativeTv!=null)nativeTv.close();
        cancelQr();
        cancelMediaRequest();
        flushCookies();
        exitFullscreen();
        disposeBrowser();
        super.onDestroy();
    }

    private final class CursorOverlay extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float x,y;
        private long downTime;
        private WebView dragOwner;
        boolean dragging(){return dragOwner!=null;}
        void startDrag(){
            if(browser==null||getWidth()==0||getHeight()==0)return;
            downTime=SystemClock.uptimeMillis();dragOwner=browser;send(MotionEvent.ACTION_DOWN);invalidate();notice(R.string.drag_started);
        }
        void endDrag(){finishDrag(MotionEvent.ACTION_UP);}
        void cancelDrag(){finishDrag(MotionEvent.ACTION_CANCEL);}
        private void finishDrag(int action){
            WebView owner=dragOwner;dragOwner=null;
            if(owner!=null){send(owner,action);invalidate();}
        }
        private void send(int action){send(dragOwner,action);}
        private void send(WebView owner,int action){
            if(owner==null||owner!=browser)return;
            MotionEvent e=MotionEvent.obtain(downTime,SystemClock.uptimeMillis(),action,x,y,0);
            e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            try{owner.dispatchTouchEvent(e);}finally{e.recycle();}
        }
        CursorOverlay() { super(MainActivity.this); setFocusable(false); setClickable(false); }
        void center() { x=getWidth()/2f; y=getHeight()/2f; invalidate(); }
        void move(int key,int repeat) {
            float step=dp(repeat>4?32:16), margin=dp(12);
            if (key==KeyEvent.KEYCODE_DPAD_LEFT) x-=step;
            if (key==KeyEvent.KEYCODE_DPAD_RIGHT) x+=step;
            if (key==KeyEvent.KEYCODE_DPAD_UP) y-=step;
            if (key==KeyEvent.KEYCODE_DPAD_DOWN) y+=step;
            if(!dragging()){
                if (x<margin) browser.scrollBy(-(int)step,0);
                if (x>getWidth()-margin) browser.scrollBy((int)step,0);
                if (y<margin) browser.scrollBy(0,-(int)(step*3));
                if (y>getHeight()-margin) browser.scrollBy(0,(int)(step*3));
            }
            x=Math.max(margin,Math.min(x,Math.max(margin,getWidth()-margin)));
            y=Math.max(margin,Math.min(y,Math.max(margin,getHeight()-margin)));
            if(dragging())send(MotionEvent.ACTION_MOVE);
            invalidate();
        }
        void click() {
            if (getWidth()==0 || getHeight()==0) return;
            long now=SystemClock.uptimeMillis();
            MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,x,y,0);
            MotionEvent up=MotionEvent.obtain(now,now+1,MotionEvent.ACTION_UP,x,y,0);
            try { browser.dispatchTouchEvent(down); browser.dispatchTouchEvent(up); }
            finally { down.recycle(); up.recycle(); }
        }
        @Override protected void onDraw(Canvas canvas) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.BLACK);
            canvas.drawCircle(x,y,dp(11),paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(x,y,dp(8),paint);
            paint.setColor(dragging()?Color.rgb(255,170,50):Color.rgb(30,125,210));
            canvas.drawCircle(x,y,dp(4),paint);
        }
    }
}
