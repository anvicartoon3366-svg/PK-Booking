
package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";
    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private static final int RETRY_DELAY = 1500;
    private static final int MAX_ATTEMPTS = 60;

    private WebView webView;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private boolean englishClicked = false;
    private boolean loginClicked = false;
    private boolean loginFilled = false;
    private boolean pageReady = false;
    private boolean watcherStarted = false;

    private int attempts = 0;

    private final Runnable loginWatcher = new Runnable() {
        @Override
        public void run() {

            if (webView == null || isFinishing()) {
                return;
            }

            if (loginFilled) {
                return;
            }

            if (attempts >= MAX_ATTEMPTS) {
                showMessage(
                        "Login form nahi mila. IRCTC par manually login karein."
                );
                return;
            }

            attempts++;

            if (!englishClicked) {
                clickEnglish();
                return;
            }

            if (!loginClicked) {
                clickProfileLogin();
                return;
            }

            if (!loginFilled) {
                fillLoginDetails();
            }
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!loadSelectedAccount()) {
            return;
        }

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);

        CookieManager cookieManager =
                CookieManager.getInstance();

        cookieManager.setAcceptCookie(true);

        if (android.os.Build.VERSION.SDK_INT >=
                android.os.Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.setAcceptThirdPartyCookies(
                    webView, true
            );
        }

        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(
                    WebView view,
                    String url
            ) {
                super.onPageFinished(view, url);

                Log.d(TAG, "Page loaded: " + url);

                if (url != null &&
                        url.startsWith(
                                "https://www.irctc.co.in/"
                        )) {

                    pageReady = true;

                    if (!watcherStarted) {
                        watcherStarted = true;

                        handler.postDelayed(
                                loginWatcher,
                                2000
                        );
                    }
                }
            }
        });

        webView.loadUrl(IRCTC_URL);
    }

    private boolean loadSelectedAccount() {

        try {
            IrctcAccountStore accountStore =
                    new IrctcAccountStore(this);

            int accountIndex =
                    getIntent().getIntExtra(
                            "selected_account_index",
                            -1
                    );

            List<JSONObject> accounts =
                    accountStore.getAccounts();

            if (accountIndex < 0 ||
                    accountIndex >= accounts.size()) {

                showMessage(
                        "Saved IRCTC account nahi mila."
                );

                finish();
                return false;
            }

            JSONObject account =
                    accounts.get(accountIndex);

            userId = account.optString("userId", "");

            password =
                    accountStore.getPassword(accountIndex);

            if (userId.trim().isEmpty() ||
                    password.isEmpty()) {

                showMessage(
                        "IRCTC ID ya Password khali hai."
                );

                finish();
                return false;
            }

            return true;

        } catch (Exception e) {

            Log.e(TAG, "Secure account loading failed", e);

            showMessage(
                    "Secure IRCTC account load nahi hua."
            );

            finish();
            return false;
        }
    }

    private void scheduleNextAttempt() {

        if (webView != null &&
                !isFinishing() &&
                !loginFilled) {

            handler.postDelayed(
                    loginWatcher,
                    RETRY_DELAY
            );
        }
    }

    // STEP 1: Select English
    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span');" +
                " for(var e of els) {" +
                "  var t=(e.innerText||e.textContent||'')" +
                "       .trim().toLowerCase();" +
                "  if(t==='english') {" +
                "   e.click();" +
                "   return 'CLICKED';" +
                "  }" +
                " }" +
                " return 'NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "English result: " + value);

            if (value != null &&
                    value.contains("CLICKED")) {

                englishClicked = true;

                Log.d(TAG, "English selected");

                scheduleNextAttempt();

            } else {

                // Retry English detection; do not skip this step.
                scheduleNextAttempt();
            }
        });
    }

    // STEP 2: Open Profile / Login
    private void clickProfileLogin() {

        String js =
                "(function() {" +

                " function visible(e) {" +
                "  var r=e.getBoundingClientRect();" +
                "  var s=getComputedStyle(e);" +
                "  return r.width>0 && r.height>0 &&" +
                "   s.display!=='none' &&" +
                "   s.visibility!=='hidden';" +
                " }" +

                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button]');" +

                " var candidates=[];" +

                " for(var e of els) {" +
                "  if(!visible(e)) continue;" +

                "  var t=(" +
                "   (e.innerText||e.textContent||'')+' '+" +
                "   (e.getAttribute('aria-label')||'')+' '+" +
                "   (e.getAttribute('title')||'')" +
                "  ).trim().toLowerCase();" +

                "  if(t==='login' || t==='log in' ||" +
                "     t==='profile' ||" +
                "     t.includes('login / register') ||" +
                "     t.includes('login/register') ||" +
                "     t.includes('my account')) {" +
                "    candidates.push(e);" +
                "  }" +
                " }" +

                " if(candidates.length>0) {" +
                "  candidates[0].click();" +
                "  return 'CLICKED';" +
                " }" +

                " return 'NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Profile/Login result: " + value);

            if (value != null &&
                    value.contains("CLICKED")) {

                loginClicked = true;

                Log.d(TAG, "Profile/Login clicked");

                scheduleNextAttempt();

            } else {

                scheduleNextAttempt();
            }
        });
    }

    // STEP 3: Fill ID and Password
    private void fillLoginDetails() {

        if (userId.isEmpty() || password.isEmpty()) {
            return;
        }

        String safeUser =
                JSONObject.quote(userId);

        String safePassword =
                JSONObject.quote(password);

        String js =
                "(function() {" +

                " function visible(e) {" +
                "  var r=e.getBoundingClientRect();" +
                "  var s=getComputedStyle(e);" +
                "  return r.width>0 && r.height>0 &&" +
                "   s.display!=='none' &&" +
                "   s.visibility!=='hidden';" +
                " }" +

                " var inputs=Array.from(" +
                " document.querySelectorAll('input')" +
                " ).filter(visible);" +

                " var pass=null;" +

                " for(var e of inputs) {" +
                "  if((e.type||'').toLowerCase()==='password') {" +
                "   pass=e;" +
                "   break;" +
                "  }" +
                " }" +

                " if(!pass) return 'PASSWORD_NOT_FOUND';" +

                " var container=pass.closest('form');" +

                " if(!container) {" +
                "  container=pass.parentElement;" +
                "  for(var i=0;i<5 && container;i++) {" +
                "   if(container.querySelector(" +
                "       'input[type=password]')) break;" +
                "   container=container.parentElement;" +
                "  }" +
                " }" +

                " if(!container) return 'FORM_NOT_FOUND';" +

                " var candidates=Array.from(" +
                " container.querySelectorAll('input')" +
                " ).filter(visible);" +

                " var user=null;" +

                " for(var e of candidates) {" +
                "  var type=(e.type||'').toLowerCase();" +
                "  var info=(" +
                "   (e.name||'')+' '+" +
                "   (e.id||'')+' '+" +
                "   (e.placeholder||'')+' '+" +
                "   (e.getAttribute('aria-label')||'')" +
                "  ).toLowerCase();" +

                "  if(e===pass) continue;" +

                "  if(type==='text' || type==='email') {" +
                "   if(info.includes('user') ||" +
                "      info.includes('login') ||" +
                "      info.includes('email') ||" +
                "      info.includes('userid')) {" +
                "     user=e;" +
                "     break;" +
                "   }" +
                "  }" +
                " }" +

                " if(!user) {" +
                "  for(var e of candidates) {" +
                "   var type=(e.type||'').toLowerCase();" +
                "   if(e!==pass &&" +
                "      (type==='text' || type==='email')) {" +
                "     user=e;" +
                "     break;" +
                "   }" +
                "  }" +
                " }" +

                " if(!user) return 'USER_NOT_FOUND';" +

                " function setValue(e,v) {" +
                "  var setter=Object.getOwnPropertyDescriptor(" +
                "   HTMLInputElement.prototype,'value').set;" +
                "  setter.call(e,v);" +
                "  e.dispatchEvent(new Event(" +
                "   'input',{bubbles:true}));" +
                "  e.dispatchEvent(new Event(" +
                "   'change',{bubbles:true}));" +
                "  e.dispatchEvent(new Event(" +
                "   'blur',{bubbles:true}));" +
                " }" +

                " setValue(user," + safeUser + ");" +
                " setValue(pass," + safePassword + ");" +

                " return 'LOGIN_FILLED';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Autofill result: " + value);

            if (value != null &&
                    value.contains("LOGIN_FILLED")) {

                loginFilled = true;

                // Clear the in-memory password after filling.
                password = "";

                showMessage(
                        "IRCTC ID aur Password fill ho gaye. " +
                        "Ab CAPTCHA bharein aur IRCTC ka " +
                        "SIGN IN button khud dabayein."
                );

                Log.d(TAG, "Login fields filled");

            } else {

                scheduleNextAttempt();
            }
        });
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    public void onBackPressed() {

        if (webView != null &&
                webView.canGoBack()) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        userId = "";
        password = "";

        if (webView != null) {

            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();

            webView = null;
        }

        super.onDestroy();
    }
}
