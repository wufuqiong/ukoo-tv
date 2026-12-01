package com.ukoo.probe;

import android.app.Activity;
import android.view.View;
import com.tencent.smtt.sdk.QbSdk;
import com.tencent.smtt.sdk.WebView;
import com.tencent.smtt.sdk.WebSettings;
import com.tencent.smtt.sdk.WebViewClient;
import com.tencent.smtt.sdk.WebChromeClient;
import com.tencent.smtt.sdk.CookieManager;
import com.tencent.smtt.export.external.interfaces.SslError;
import com.tencent.smtt.export.external.interfaces.SslErrorHandler;
import com.tencent.smtt.export.external.interfaces.WebResourceRequest;
import com.tencent.smtt.export.external.interfaces.WebResourceResponse;
import com.tencent.smtt.export.external.interfaces.WebResourceError;
import com.tencent.smtt.export.external.interfaces.PermissionRequest;

final class EngineFactory {
    static String name(){return "腾讯 X5 实验";}
    static boolean external(){return true;}
    static void start(Activity activity,ProbeBrowser.Events events){
        java.util.Map<String,Object> settings=new java.util.HashMap<>();
        settings.put("no_sensitive_api",true);
        settings.put("close_clipboard_on_kernel_startup",true);
        QbSdk.initTbsSettings(settings);
        QbSdk.setDownloadWithoutWifi(false);
        QbSdk.initX5Environment(activity.getApplicationContext(),new QbSdk.PreInitCallback(){
            @Override public void onCoreInitFinished(){}
            @Override public void onViewInitFinished(boolean isX5){
                activity.runOnUiThread(()->{
                    if(activity.isFinishing()||activity.isDestroyed())return;
                    if(!isX5){events.ready(null,"X5_NOT_CONFIRMED","callback=false; no fallback test");return;}
                    WebView web=null;
                    try{
                        web=new WebView(activity);
                        int core=QbSdk.getTbsVersion(activity.getApplicationContext());
                        boolean extension=web.getX5WebViewExtension()!=null;
                        if(!ProbePolicy.verifiedX5(isX5,extension,core)){
                            web.destroy();events.ready(null,"X5_NOT_CONFIRMED","core="+core+" / extension="+extension);return;
                        }
                        final WebView view=web;
                        WebSettings s=view.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
                        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(1);
                        s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setGeolocationEnabled(false);
                        CookieManager.getInstance().setAcceptCookie(false);
                        CookieManager.getInstance().setAcceptThirdPartyCookies(view,false);
                        view.setWebViewClient(new WebViewClient(){
                            @Override public boolean shouldOverrideUrlLoading(WebView v,String url){return !ProbePolicy.allows(url);}
                            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !ProbePolicy.allows(r.getUrl().toString());}
                            @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){h.cancel();events.message("TLS 拒绝（未放行）");}
                            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse response){
                                if(r.isForMainFrame())events.message("顶层 HTTP "+response.getStatusCode());
                            }
                            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError error){
                                if(r.isForMainFrame())events.message("顶层加载错误 "+error.getErrorCode());
                            }
                        });
                        view.setWebChromeClient(new WebChromeClient(){
                            @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
                        });
                        events.ready(new ProbeBrowser(){
                            public View view(){return view;}
                            public void load(String url){if(ProbePolicy.allows(url))view.loadUrl(url);}
                            public void fixture(String html){view.loadDataWithBaseURL(null,html,"text/html","UTF-8",null);}
                            public void inspect(java.util.function.Consumer<String> cb){view.evaluateJavascript(ProbeFixture.INSPECT,raw->cb.accept(ProbeFixture.sanitized(raw)));}
                            public void close(){view.stopLoading();view.destroy();}
                        },"X5_CONFIRMED","SDK "+QbSdk.getTbsSdkVersion()+" / core "+core);
                    }catch(RuntimeException|LinkageError e){
                        if(web!=null)web.destroy();events.ready(null,"X5_NOT_CONFIRMED",e.getClass().getSimpleName());
                    }
                });
            }
        });
    }
}
