
package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";

    private WebView webView;
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private IrctcAccountStore accountStore;

    private String userId = "";
    private String password = "";

    private boolean englishClicked = false;
    private boolean loginClicked = false;
    private boolean loginFilled = false;
    private boolean loginFlowStarted = false;

    private int attempts = 0;
    private static final int MAX_ATTEMPTS = 20;

    private final Runnable loginWatcher = new Runnable() {
        @Override
        public void run() {

            if (webView == null || isFinishing()) return;

            if (attempts++ >= MAX_ATTEMPTS) {
                showMessage("IRCTC page ready nahi hua. Aap manually continue karein.");
                return;
            }

            if (!englishClicked) {
                clickEnglish();
                handler.postDelayed(this, 1500);
                return;
            }

            if (!loginClicked) {
                clickProfileLogin();
                handler.postDelayed(this, 1800);
                return;
            }

            if (!loginFilled) {
                fillLoginDetails();
                handler.postDelayed(this, 1800);
            }
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        try {
            accountStore = new IrctcAccountStore(this);

            int accountIndex = getIntent().getIntExtra(
                    "selected_account_index", -1
            );

            JSONArray accounts = new JSONArray(
                    accountStore.getAccounts().toString()
            );

            if (accountIndex < 0 ||
                    accountIndex >= accounts.length()) {
                showMessage("Saved IRCTC account nahi mila.");
                return;
            }

            JSONObject account =
                    accounts.getJSONObject(accountIndex);

            userId = account.optString("userId", "");

            // Password Android Keystore encrypted storage se milega.
            password = accountStore.getPassword(accountIndex);

            if (userId.isEmpty() || password.isEmpty()) {
                showMessage("IRCTC ID/Password available nahi hai.");
                return;
            }

        } catch (Exception e) {
            Log.e(TAG, "Account loading failed", e);
            showMessage("Secure IRCTC account load nahi hua.");
            return;
        }

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                if (url == null ||
                        !url.startsWith("https://www.irctc.co.in/")) {
                    return;
                }

                Log.d(TAG, "IRCTC page loaded: " + url);

                if (!loginFlowStarted) {
                    loginFlowStarted = true;
                    attempts = 0;
                    handler.postDelayed(loginWatcher, 1800);
                }
            }
        });

        webView.loadUrl(
                "https://www.irctc.co.in/nget/train-search"
        );
    }

    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll('button,a');" +
                " for(var e of els) {" +
                "  var t=(e.innerText||'').trim().toLowerCase();" +
                "  if(t==='english') {" +
                "   e.click();" +
                "   return 'CLICKED';" +
                "  }" +
                " }" +
                " return 'NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {
            if (value != null && value.contains("CLICKED")) {
                englishClicked = true;
                Log.d(TAG, "English clicked");
            }
        });
    }

    private void clickProfileLogin() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span,i');" +
                " for(var e of els) {" +
                "  var t=(" +
                "   (e.innerText||'')+' '+ " +
                "   (e.getAttribute('aria-label')||'')+' '+ " +
                "   (e.getAttribute('title')||'')" +
                "  ).toLowerCase();" +
                "  if(t.includes('login') || t.includes('profile')) {" +
                "   e.click();" +
                "   return 'CLICKED';" +
                "  }" +
                " }" +
                " var x=Math.floor(window.innerWidth*0.94);" +
                " var y=45;" +
                " var target=document.elementFromPoint(x,y);" +
                " if(target) {" +
                "  target.click();" +
                "  return 'COORDINATE_CLICKED';" +
                " }" +
                " return 'NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            if (value != null &&
                    (value.contains("CLICKED") ||
                     value.contains("COORDINATE_CLICKED"))) {

                loginClicked = true;
                Log.d(TAG, "Profile/Login clicked");
            }
        });
    }

    private void fillLoginDetails() {

        // JavaScript string escaping
        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function() {" +

                " var inputs=document.querySelectorAll('input');" +
                " var user=null, pass=null;" +

                " for(var e of inputs) {" +
                "  var type=(e.type||'').toLowerCase();" +
                "  var name=(" +
                "   (e.name||'')+' '+ " +
                "   (e.placeholder||'')+' '+ " +
                "   (e.getAttribute('aria-label')||'')" +
                "  ).toLowerCase();" +

                "  if(type==='password') pass=e;" +
                "  else if(type==='text' || type==='email') {" +
                "   if(name.includes('user') || " +
                "      name.includes('login') || " +
                "      name.includes('email')) user=e;" +
                "  }" +
                " }" +

                " if(!user || !pass) return 'INPUT_NOT_FOUND';" +

                " function setValue(e,v) {" +
                "  var setter=Object.getOwnPropertyDescriptor(" +
                "   HTMLInputElement.prototype,'value').set;" +
                "  setter.call(e,v);" +
                "  e.dispatchEvent(new Event('input',{bubbles:true}));" +
                "  e.dispatchEvent(new Event('change',{bubbles:true}));" +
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

                // Password ko memory se hata dein.
                password = "";

                showMessage(
                    "IRCTC ID aur Password fill ho gaye. " +
                    "CAPTCHA/OTP bharein aur Sign In khud dabayein."
                );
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
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        // Memory cleanup
        userId = "";
        password = "";

        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
