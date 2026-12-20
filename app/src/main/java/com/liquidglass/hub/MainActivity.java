package com.liquidglass.hub;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Liquid Glass Hub: man hinh chinh (HTML trong assets) + WebView toan man hinh cho tung app,
 * tu dong chen assets/glass.css len moi trang, va nut Home noi de ve man hinh chinh.
 */
public class MainActivity extends Activity {

    private static final int PEARL = 0xFFE8F0F8;
    private static final int REQ_FILE = 7;
    private static final String HUB_URL = "file:///android_asset/index.html";

    /** key, url, do dam cua lop kinh phu len (video thi nhe hon). */
    private static final String[][] SITES = {
            {"facebook", "https://m.facebook.com/", "0.45"},
            {"youtube", "https://m.youtube.com/", "0.2"},
            {"tiktok", "https://www.tiktok.com/", "0.2"},
            {"chatgpt", "https://chatgpt.com/", "0.45"},
            {"claude", "https://claude.ai/", "0.45"},
    };

    private static final String INJECT_BODY =
            "try{var w=window;"
                    + "if(w.__lgSheet){w.__lgSheet.replaceSync(css);return;}"
                    + "if(w.CSSStyleSheet&&document.adoptedStyleSheets!==undefined){"
                    + "var s=new CSSStyleSheet();s.replaceSync(css);w.__lgSheet=s;"
                    + "document.adoptedStyleSheets=[...document.adoptedStyleSheets,s];"
                    + "setInterval(function(){try{if(document.adoptedStyleSheets.indexOf(s)<0){"
                    + "document.adoptedStyleSheets=[...document.adoptedStyleSheets,s];}}catch(e){}},3000);"
                    + "}else{var el=document.createElement('style');el.textContent=css;"
                    + "(document.head||document.documentElement).appendChild(el);}"
                    + "}catch(e){}";

    private FrameLayout root;
    private WebView hub;
    private WebView current;
    private View homeBtn;
    private final Map<String, WebView> sites = new HashMap<>();
    private String glassCss = "";

    private ValueCallback<Uri[]> fileCallback;
    private View customView;
    private WebChromeClient.CustomViewCallback customCb;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(PEARL);
        getWindow().setNavigationBarColor(PEARL);
        restoreBars();

        glassCss = readAsset("glass.css");

        root = new FrameLayout(this);
        root.setBackgroundColor(PEARL);

        hub = makeHub();
        root.addView(hub, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homeBtn = makeHomeButton();
        homeBtn.setVisibility(View.GONE);
        root.addView(homeBtn);

        setContentView(root);
    }

    // ---------------------------------------------------------------- hub

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private WebView makeHub() {
        WebView w = new WebView(this);
        w.setBackgroundColor(PEARL);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        w.addJavascriptInterface(new HubBridge(), "LGHub");
        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                // man hinh chinh chi duoc o trong assets, moi link khac bi chan
                return !r.getUrl().toString().startsWith("file:///android_asset/");
            }
        });
        w.loadUrl(HUB_URL);
        return w;
    }

    private class HubBridge {
        @JavascriptInterface
        public void open(final String key) {
            runOnUiThread(() -> openSite(key));
        }
    }

    // ---------------------------------------------------------------- sites

    private void openSite(String key) {
        String pkg = null;
if (key.equals("facebook")) pkg = "com.facebook.katana";
else if (key.equals("youtube")) pkg = "com.google.android.youtube";
else if (key.equals("tiktok")) pkg = "com.zhiliaoapp.musically";
else if (key.equals("chatgpt")) pkg = "com.openai.chatgpt";
else if (key.equals("claude")) pkg = "com.anthropic.claude";
if (pkg != null) {
    try {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) { startActivity(i); return; }
    } catch (Exception e) {}
}
        String[] cfg = null;
        for (String[] s : SITES) {
            if (s[0].equals(key)) {
                cfg = s;
            }
        }
        if (cfg == null) {
            return;
        }
        WebView w = sites.get(key);
        if (w == null) {
            w = makeSite(cfg[1], cfg[2]);
            sites.put(key, w);
            root.addView(w, 1, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        if (current != null && current != w) {
            current.setVisibility(View.GONE);
        }
        w.setVisibility(View.VISIBLE);
        w.onResume();
        current = w;
        hub.setVisibility(View.GONE);
        homeBtn.setVisibility(View.VISIBLE);
        homeBtn.bringToFront();
    }

    private void goHome() {
        if (customView != null) {
            hideCustom();
        }
        if (current != null) {
            current.evaluateJavascript(
                    "document.querySelectorAll('video,audio').forEach(function(m){try{m.pause()}catch(e){}})",
                    null);
            current.onPause();
            current.setVisibility(View.GONE);
            current = null;
        }
        hub.setVisibility(View.VISIBLE);
        homeBtn.setVisibility(View.GONE);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private WebView makeSite(String url, final String wash) {
        WebView w = new WebView(this);
        w.setBackgroundColor(PEARL);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBuiltInZoomControls(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        // bo dau "; wv" de cac trang phuc vu ban mobile binh thuong nhu trinh duyet
        s.setUserAgentString(s.getUserAgentString().replace("; wv", ""));

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(w, true);

        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String sch = u.getScheme();
                if ("http".equals(sch) || "https".equals(sch)) {
                    return false;
                }
                if ("mailto".equals(sch) || "tel".equals(sch)) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, u));
                    } catch (ActivityNotFoundException ignored) {
                        // khong co app xu ly
                    }
                }
                return true; // chan deep link mo app goc (fb://, tiktok://, intent://...)
            }

            @Override
            public void onPageStarted(WebView v, String u, Bitmap icon) {
                inject(v, wash);
            }

            @Override
            public void onPageFinished(WebView v, String u) {
                inject(v, wash);
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                Iterator<Map.Entry<String, WebView>> it = sites.entrySet().iterator();
                while (it.hasNext()) {
                    if (it.next().getValue() == v) {
                        it.remove();
                    }
                }
                root.removeView(v);
                v.destroy();
                if (current == v) {
                    current = null;
                    goHome();
                }
                return true;
            }
        });
        w.setWebChromeClient(new ChromeClient());
        w.setDownloadListener((dl, ua, cd, mime, len) -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(dl)));
            } catch (Exception ignored) {
                // bo qua
            }
        });
        w.loadUrl(url);
        return w;
    }

    /** Chen CSS Liquid Glass bang stylesheet tao qua CSSOM (khong bi CSP chan nhu the style inline). */
    private void inject(WebView v, String wash) {
        String css = ":root{--lg-wash:" + wash + "}\n" + glassCss;
        String js = "(function(){var css=" + JSONObject.quote(css) + ";" + INJECT_BODY + "})();";
        v.evaluateJavascript(js, null);
    }

    private class ChromeClient extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(null);
            }
            fileCallback = cb;
            try {
                startActivityForResult(p.createIntent(), REQ_FILE);
            } catch (ActivityNotFoundException e) {
                fileCallback = null;
                return false;
            }
            return true;
        }

        @Override
        public void onShowCustomView(View view, CustomViewCallback cb) {
            if (customView != null) {
                cb.onCustomViewHidden();
                return;
            }
            customView = view;
            customCb = cb;
            root.addView(view, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            homeBtn.setVisibility(View.GONE);
            enterImmersive();
        }

        @Override
        public void onHideCustomView() {
            hideCustom();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCallback = null;
            return;
        }
        super.onActivityResult(req, res, data);
    }

    private void hideCustom() {
        if (customView == null) {
            return;
        }
        root.removeView(customView);
        customView = null;
        if (customCb != null) {
            customCb.onCustomViewHidden();
            customCb = null;
        }
        restoreBars();
        if (current != null) {
            homeBtn.setVisibility(View.VISIBLE);
            homeBtn.bringToFront();
        }
    }

    // ---------------------------------------------------------------- home button

    @SuppressLint("ClickableViewAccessibility")
    private View makeHomeButton() {
        ImageView b = new ImageView(this);
        b.setImageResource(R.drawable.ic_home);
        int pad = dp(13);
        b.setPadding(pad, pad, pad, pad);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xB3FFFFFF);
        bg.setStroke(dp(1), 0xE6FFFFFF);
        b.setBackground(bg);
        b.setElevation(dp(8));
        b.setContentDescription("Home");

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(52), dp(52),
                Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, dp(16), dp(96));
        b.setLayoutParams(lp);

        b.setOnClickListener(v -> goHome());
        // keo nut di cho khac neu no che noi dung, cham nhe de ve Home
        b.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy, tx, ty;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = e.getRawX();
                        sy = e.getRawY();
                        tx = v.getTranslationX();
                        ty = v.getTranslationY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float mx = e.getRawX() - sx;
                        float my = e.getRawY() - sy;
                        if (Math.abs(mx) > dp(6) || Math.abs(my) > dp(6)) {
                            moved = true;
                        }
                        if (moved) {
                            v.setTranslationX(tx + mx);
                            v.setTranslationY(ty + my);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            v.performClick();
                        }
                        return true;
                    default:
                        return false;
                }
            }
        });
        return b;
    }

    // ---------------------------------------------------------------- lifecycle & helpers

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (customView != null) {
            hideCustom();
            return;
        }
        if (current != null) {
            if (current.canGoBack()) {
                current.goBack();
            } else {
                goHome();
            }
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        hub.onPause();
        if (current != null) {
            current.onPause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hub.onResume();
        if (current != null) {
            current.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        for (WebView w : sites.values()) {
            w.destroy();
        }
        sites.clear();
        hub.destroy();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    private void restoreBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    @SuppressWarnings("deprecation")
    private void enterImmersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String readAsset(String name) {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }
}
