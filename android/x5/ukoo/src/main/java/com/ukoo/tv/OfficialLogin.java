package com.ukoo.tv;

/**
 * User-triggered activation of the official login UI only.
 * Adapted conceptually from utao web/tv-web/js/youku/detail.js (GPL-3.0).
 * Never reads QR images/URLs, account text, cookies, tokens or iframe contents.
 * ES5-compatible for the verified Sony Chromium 66 WebView.
 */
final class OfficialLogin {
    private OfficialLogin() {}
    static final String OPEN_SCRIPT =
        "(function(){try{"
        + "if(location.protocol!=='https:'||location.hostname!=='www.youku.com'||"
        + "!/^\\/ku\\/usc\\/index\\/?$/.test(location.pathname))return 'unavailable';"
        + "if(/请验证后继续|滑动验证|安全验证/.test((document.body&&document.body.innerText||'').slice(0,4000)))return 'challenge';"
        + "function visible(e){if(!e)return false;var r=e.getBoundingClientRect();"
        + "var s=window.getComputedStyle(e);return r.width>0&&r.height>0&&s.visibility!=='hidden'&&s.display!=='none';}"
        + "var box=document.getElementById('alibaba-login-box');"
        + "if(visible(box))return 'opened';"
        + "var nodes=document.querySelectorAll('button,a,[role=button],span,div');"
        + "for(var i=0;i<nodes.length;i++){var e=nodes[i];"
        + "if(e.children.length===0&&visible(e)&&/^(点击登录|立即登录|登录|扫码登录)$/.test((e.textContent||'').trim())){"
        + "e.click();return 'opened';}}"
        + "var avatar=document.querySelector('[data-spm=usercenter] img,.crmusercenter_avatar img');"
        + "if(visible(avatar)&&/^(登录|点击登录|立即登录)$/.test(avatar.getAttribute('title')||avatar.getAttribute('alt')||'')){avatar.click();return 'opened';}"
        + "return 'not_found';}catch(e){return 'unavailable';}})()";
    static boolean opened(String result) { return "\"opened\"".equals(result); }
}
