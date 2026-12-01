package com.ukoo.probe;

import android.app.Activity;
import android.webkit.*;
import android.graphics.Bitmap;
import android.view.View;
import android.net.http.SslError;

final class EngineFactory {
    static String name(){return "系统 WebView";}
    static boolean external(){return false;}
    static void start(Activity activity,ProbeBrowser.Events events){
        WebView web=new WebView(activity);
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setGeolocationEnabled(false);
        CookieManager.getInstance().setAcceptCookie(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient(){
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
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
        });
        android.content.pm.PackageInfo provider=WebView.getCurrentWebViewPackage();
        events.ready(new ProbeBrowser(){
            public View view(){return web;}
            public void load(String url){if(ProbePolicy.allows(url))web.loadUrl(url);}
            public void fixture(String html){web.loadDataWithBaseURL(null,html,"text/html","UTF-8",null);}
            public void inspect(java.util.function.Consumer<String> cb){web.evaluateJavascript(ProbeFixture.INSPECT,raw->cb.accept(ProbeFixture.sanitized(raw)));}
            public void close(){web.stopLoading();web.destroy();}
        },"SYSTEM",provider==null?"provider unknown":provider.versionName);
    }
}
