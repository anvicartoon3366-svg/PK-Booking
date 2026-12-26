package com.pkbooking.app;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class WebViewActivity extends AppCompatActivity {

    private static final String TAG = "PK_BOOKING";

    private WebView webView;
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private boolean englishClicked = false;
    private boolean loginClicked = false;
    private boolean loginFilled = false;
    private boolean signInClicked = false;

    private final Runnable loginWatcher = new Runnable() {
        @Override
        public void run() {
            if (webView == null) return;

            if (!englishClicked) {
                clickEnglish();
                handler.postDelayed(this, 2500);
                return;
            }

            if (!loginClicked) {
                clickLoginRegister();
                handler.postDelayed(this, 2500);
                return;
            }

            if (!loginFilled) {
                fillLoginDetails();
                handler.postDelayed(this, 2500);
                return;
            }

            if (!signInClicked) {
                clickSignIn();
                return;
            }
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        userId = getSharedPreferences(
                "PK_BOOKING",
                MODE_PRIVATE
        ).getString("userId", "");

        password = getSharedPreferences(
                "PK_BOOKING",
                MODE_PRIVATE
        ).getString("password", "");

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(true);

        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                Log.d(TAG, "Page Loaded: " + url);

                if (url.contains("irctc.co.in")) {
                    englishClicked = false;
                    loginClicked = false;
                    loginFilled = false;
                    signInClicked = false;

                    handler.removeCallbacks(loginWatcher);
                    handler.postDelayed(loginWatcher, 2000);
                }
            }
        });

        webView.addJavascriptInterface(
                new AndroidBridge(),
                "AndroidBridge"
        );

        webView.loadUrl(
                "https://www.irctc.co.in/nget/train-search"
        );
    }

    private void clickEnglish() {
        String js =
                "(function() {" +
                " let els=document.querySelectorAll('button,a');" +
                " for(let e of els) {" +
                "  let t=(e.innerText||'').trim().toLowerCase();" +
                "  if(t==='english') {" +
                "   e.click();" +
                "   AndroidBridge.result('ENGLISH_CLICKED');" +
                "   return;" +
                "  }" +
                " }" +
                " AndroidBridge.result('ENGLISH_NOT_FOUND');" +
                "})();";

        webView.evaluateJavascript(js, value -> {
            if ("\"ENGLISH_CLICKED\"".equals(value)) {
                englishClicked = true;
            }
        });
    }

    private void clickLoginRegister() {
        String js =
                "(function() {" +
                " let els=document.querySelectorAll('button,a,[role=button]');" +
                " for(let e of els) {" +
                "  let t=((e.innerText||'')+' '+" +
                "  (e.getAttribute('aria-label')||'')+' '+" +
                "  (e.getAttribute('title')||'')).toLowerCase();" +
                "  if(t.includes('login') || t.includes('profile')) {" +
                "   e.click();" +
                "   AndroidBridge.result('LOGIN_CLICKED');" +
                "   return;" +
                "  }" +
                " }" +
                " let x=Math.floor(window.innerWidth*0.94);" +
                " let y=45;" +
                " let e=document.elementFromPoint(x,y);" +
                " if(e) {" +
                "  e.click();" +
                "  AndroidBridge.result('PROFILE_COORDINATE_CLICKED');" +
                "  return;" +
                " }" +
                " AndroidBridge.result('LOGIN_NOT_FOUND');" +
                "})();";

        webView.evaluateJavascript(js, value -> {
            Log.d(TAG, "Login result: " + value);
            if (value != null &&
                    (value.contains("LOGIN_CLICKED") ||
                     value.contains("PROFILE_COORDINATE_CLICKED"))) {
                loginClicked = true;
            }
        });
    }

    private void fillLoginDetails() {

        if (userId.isEmpty() || password.isEmpty()) {
            Toast.makeText(
                    this,
                    "IRCTC ID/Password save karein",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String js =
                "(function() {" +
                " let inputs=document.querySelectorAll('input');" +
                " let user=null, pass=null;" +
                " for(let e of inputs) {" +
                "  let type=(e.type||'').toLowerCase();" +
                "  let name=((e.name||'')+' '+(e.placeholder||'')+' '+" +
                "  (e.getAttribute('aria-label')||'')).toLowerCase();" +
                "  if(type==='password') pass=e;" +
                "  else if(type==='text' || type==='email') {" +
                "   if(name.includes('user') || name.includes('login') || " +
                "      name.includes('email')) user=e;" +
                "  }" +
                " }" +
                " function setValue(e,v) {" +
                "  if(!e) return false;" +
                "  let setter=Object.getOwnPropertyDescriptor(" +
                "   HTMLInputElement.prototype,'value').set;" +
                "  setter.call(e,v);" +
                "  e.dispatchEvent(new Event('input',{bubbles:true}));" +
                "  e.dispatchEvent(new Event('change',{bubbles:true}));" +
                "  return true;" +
                " }" +
                " let a=setValue(user, " +
                "  AndroidBridge.getUserId());" +
                " let b=setValue(pass, " +
                "  AndroidBridge.getPassword());" +
                " if(a && b) {" +
                "  AndroidBridge.result('LOGIN_FILLED');" +
                " } else {" +
                "  AndroidBridge.result('INPUT_NOT_FOUND');" +
                " }" +
                "})();";

        webView.evaluateJavascript(js, value -> {
            Log.d(TAG, "Autofill result: " + value);

            if (value != null && value.contains("LOGIN_FILLED")) {
                loginFilled = true;
                handler.postDelayed(() -> {
                    Toast.makeText(
                            this,
                            "ID Password fill ho gaya. Sign In taiyar hai.",
                            Toast.LENGTH_LONG
                    ).show();
                }, 500);
            }
        });
    }

    private void clickSignIn() {
        String js =
                "(function() {" +
                " let els=document.querySelectorAll('button');" +
                " for(let e of els) {" +
                "  let t=(e.innerText||'').trim().toLowerCase();" +
                "  if(t==='sign in' || t==='login') {" +
                "   e.click();" +
                "   AndroidBridge.result('SIGN_IN_CLICKED');" +
                "   return;" +
                "  }" +
                " }" +
                " AndroidBridge.result('SIGN_IN_NOT_FOUND');" +
                "})();";

        webView.evaluateJavascript(js, value -> {
            Log.d(TAG, "Sign In: " + value);

            if (value != null && value.contains("SIGN_IN_CLICKED")) {
                signInClicked = true;
                Toast.makeText(
                        this,
                        "Sign In click kiya gaya.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    public class AndroidBridge {

        @JavascriptInterface
        public String getUserId() {
            return userId;
        }

        @JavascriptInterface
        public String getPassword() {
            return password;
        }

        @JavascriptInterface
        public void result(String message) {
            Log.d(TAG, message);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}

