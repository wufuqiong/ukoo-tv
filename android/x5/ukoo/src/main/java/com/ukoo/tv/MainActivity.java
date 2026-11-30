package com.ukoo.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.http.SslError;
import android.os.Bundle;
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
    private LinearLayout column, toolbar;
    private WebView browser;
    private CursorOverlay cursor;
    private Button homeButton;
    private View fullscreen;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private boolean mouseMode, resetting, destroyed, blocking;
    private boolean mouseConfirmDown;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(18,25,35));
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        root.addView(column, new FrameLayout.LayoutParams(-1,-1));
        toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setPadding(dp(12), dp(4), dp(12), dp(4));
        homeButton = button(R.string.home, v -> openHome());
        button(R.string.cursor, v -> setMouseMode(!mouseMode));
        button(R.string.reset, v -> confirmReset());
        column.addView(toolbar, new LinearLayout.LayoutParams(-1,-2));
        browserFrame = new FrameLayout(this);
        column.addView(browserFrame, new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        try {
            createBrowser();
            openHome();
            homeButton.requestFocus();
        } catch (RuntimeException unavailable) {
            disposeBrowser();
            TextView notice = new TextView(this);
            notice.setText(R.string.webview_error);
            notice.setTextSize(22);
            notice.setPadding(dp(24),dp(24),dp(24),dp(24));
            browserFrame.addView(notice);
            toolbar.setVisibility(View.GONE);
        }
    }

    private Button button(int label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label);
        b.setFocusable(true);
        b.setOnClickListener(action);
        toolbar.addView(b,new LinearLayout.LayoutParams(-2,-2));
        return b;
    }

    @SuppressWarnings("deprecation")
    private void createBrowser() {
        WebView.setWebContentsDebuggingEnabled(false);
        browser = new WebView(this);
        WebSettings s = browser.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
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
        cookies.setAcceptThirdPartyCookies(browser,false);
        browser.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                if (!req.isForMainFrame()) {
                    return !"https".equalsIgnoreCase(req.getUrl().getScheme());
                }
                if (NavigationPolicy.allows(req.getUrl().toString())) return false;
                notice(R.string.blocked);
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
                if ("about:blank".equals(url)) return;
                if (!NavigationPolicy.allows(url)) {
                    view.stopLoading();
                    if (!blocking) {
                        blocking = true;
                        notice(R.string.blocked);
                        view.loadUrl("about:blank");
                        blocking = false;
                    }
                }
            }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler handler,SslError error) {
                handler.cancel();
                notice(R.string.tls_error);
            }
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error) {
                if (request.isForMainFrame()) notice(R.string.load_error);
            }
        });
        browser.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest request) { request.deny(); }
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreen != null) { callback.onCustomViewHidden(); return; }
                setMouseMode(false);
                fullscreen = view;
                fullscreenCallback = callback;
                column.setVisibility(View.GONE);
                root.addView(view,new FrameLayout.LayoutParams(-1,-1));
                view.requestFocus();
            }
            @Override public void onHideCustomView() { exitFullscreen(); }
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
    private void openHome() {
        if (browser == null || resetting) return;
        exitFullscreen();
        setMouseMode(false);
        browser.loadUrl(NavigationPolicy.HOME);
    }

    private void exitFullscreen() {
        if (fullscreen == null) return;
        View old = fullscreen;
        WebChromeClient.CustomViewCallback callback = fullscreenCallback;
        fullscreen = null;
        fullscreenCallback = null;
        root.removeView(old);
        column.setVisibility(View.VISIBLE);
        if (callback != null) callback.onCustomViewHidden();
        if (browser != null) browser.requestFocus();
    }

    private void setMouseMode(boolean active) {
        if (cursor == null || browser == null) return;
        mouseMode = active && fullscreen == null && !resetting;
        mouseConfirmDown = false;
        cursor.setVisibility(mouseMode ? View.VISIBLE : View.GONE);
        if (mouseMode) {
            cursor.center();
            browser.requestFocus();
            notice(R.string.cursor_hint);
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (!mouseMode || cursor == null || browser == null) return super.dispatchKeyEvent(event);
        int key = event.getKeyCode();
        boolean confirm = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        boolean direction = key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN
            || key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (key == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                setMouseMode(false);
                homeButton.requestFocus();
            }
            return true;
        }
        if (confirm) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) mouseConfirmDown = true;
            if (event.getAction() == KeyEvent.ACTION_UP && mouseConfirmDown) {
                mouseConfirmDown = false;
                cursor.click();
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
        if (fullscreen != null) { exitFullscreen(); return; }
        if (mouseMode) { setMouseMode(false); homeButton.requestFocus(); return; }
        if (browser != null && browser.hasFocus()) { homeButton.requestFocus(); return; }
        if (browser != null && browser.canGoBack()) {
            android.webkit.WebBackForwardList history = browser.copyBackForwardList();
            int previous = history.getCurrentIndex()-1;
            if (previous >= 0 && NavigationPolicy.allows(history.getItemAtIndex(previous).getUrl())) {
                browser.goBack();
                return;
            }
        }
        super.onBackPressed();
    }

    private void confirmReset() {
        if (browser == null || resetting) return;
        new AlertDialog.Builder(this).setTitle(R.string.reset_title)
            .setMessage(R.string.reset_message)
            .setNegativeButton(R.string.cancel,null)
            .setPositiveButton(R.string.confirm,(d,w) -> resetSession()).show();
    }

    private void resetSession() {
        if (browser == null || resetting) return;
        resetting = true;
        setMouseMode(false);
        exitFullscreen();
        disposeBrowser();
        WebStorage.getInstance().deleteAllData();
        CookieManager.getInstance().removeAllCookies(removed -> {
            CookieManager.getInstance().flush();
            if (destroyed) return;
            resetting = false;
            try {
                createBrowser();
                openHome();
                homeButton.requestFocus();
                notice(R.string.reset_done);
            } catch (RuntimeException unavailable) { notice(R.string.webview_error); }
        });
    }

    private void disposeBrowser() {
        if (browser != null) {
            browser.stopLoading();
            if (resetting) {
                browser.clearHistory();
                browser.clearCache(true);
                browser.clearFormData();
            }
            browserFrame.removeView(browser);
            browser.destroy();
            browser = null;
        }
        if (cursor != null) { browserFrame.removeView(cursor); cursor = null; }
    }
    @Override protected void onPause() {
        if (browser != null) browser.onPause();
        CookieManager.getInstance().flush();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        if (browser != null) browser.onResume();
    }
    @Override protected void onDestroy() {
        destroyed = true;
        exitFullscreen();
        disposeBrowser();
        super.onDestroy();
    }

    private final class CursorOverlay extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float x,y;
        CursorOverlay() { super(MainActivity.this); setFocusable(false); setClickable(false); }
        void center() { x=getWidth()/2f; y=getHeight()/2f; invalidate(); }
        void move(int key,int repeat) {
            float step=dp(repeat>4?32:16), margin=dp(12);
            if (key==KeyEvent.KEYCODE_DPAD_LEFT) x-=step;
            if (key==KeyEvent.KEYCODE_DPAD_RIGHT) x+=step;
            if (key==KeyEvent.KEYCODE_DPAD_UP) y-=step;
            if (key==KeyEvent.KEYCODE_DPAD_DOWN) y+=step;
            if (x<margin) browser.scrollBy(-(int)step,0);
            if (x>getWidth()-margin) browser.scrollBy((int)step,0);
            if (y<margin) browser.scrollBy(0,-(int)(step*3));
            if (y>getHeight()-margin) browser.scrollBy(0,(int)(step*3));
            x=Math.max(margin,Math.min(x,Math.max(margin,getWidth()-margin)));
            y=Math.max(margin,Math.min(y,Math.max(margin,getHeight()-margin)));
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
            paint.setColor(Color.rgb(30,125,210));
            canvas.drawCircle(x,y,dp(4),paint);
        }
    }
}
