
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

import org.json.JSONObject;

import java.util.List;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";

    private WebView webView;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private boolean englishClicked = false;
    private boolean loginClicked = false;
    private boolean loginFilled = false;
    private boolean loginFlowStarted = false;

    private int attempts = 0;

    private static final int MAX_ATTEMPTS = 30;

    private final Runnable loginWatcher = new Runnable() {

        @Override
        public void run() {

            if (webView == null || isFinishing()) {
                return;
            }

            if (attempts >= MAX_ATTEMPTS) {
                showMessage(
                        "IRCTC page ready nahi hua. " +
                        "Manually continue karein."
                );
                return;
            }

            attempts++;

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

                showMessage("Saved IRCTC account nahi mila.");
                finish();
                return;
            }

            JSONObject account =
                    accounts.get(accountIndex);

            userId = account.optString("userId", "");

            password =
                    accountStore.getPassword(accountIndex);

            if (userId.trim().isEmpty() ||
                    password.isEmpty()) {

                showMessage(
                        "IRCTC ID/Password available nahi hai."
                );

                finish();
                return;
            }

        } catch (Exception e) {

            Log.e(TAG, "Account loading failed", e);

            showMessage(
                    "Secure IRCTC account load nahi hua."
            );

            finish();
            return;
        }

        webView = new WebView(this);

        // No extra bottom SIGN IN button.
        setContentView(webView);

        WebSettings settings =
                webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);

        webView.setWebChromeClient(
                new WebChromeClient()
        );

        webView.setWebViewClient(
                new WebViewClient() {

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

                            if (!loginFlowStarted) {

                                loginFlowStarted = true;
                                attempts = 0;

                                handler.postDelayed(
                                        loginWatcher,
                                        1800
                                );
                            }
                        }
                    }
                }
        );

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

            if (value != null &&
                    value.contains("CLICKED")) {

                englishClicked = true;

                Log.d(TAG, "English clicked");
            }
        });
    }

    private void clickProfileLogin() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button]');" +
                " for(var e of els) {" +
                "  var t=(" +
                "   (e.innerText||'')+' '+" +
                "   (e.getAttribute('aria-label')||'')+' '+" +
                "   (e.getAttribute('title')||'')" +
                "  ).toLowerCase();" +
                "  if(t.includes('login') || " +
                "     t.includes('profile')) {" +
                "   e.click();" +
                "   return 'CLICKED';" +
                "  }" +
                " }" +
                " return 'NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Profile result: " + value);

            if (value != null &&
                    value.contains("CLICKED")) {

                loginClicked = true;
            }
        });
    }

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

                " var inputs=document.querySelectorAll('input');" +
                " var user=null, pass=null;" +

                " for(var e of inputs) {" +

                "  var type=(e.type||'').toLowerCase();" +

                "  var name=(" +
                "   (e.name||'')+' '+" +
                "   (e.placeholder||'')+' '+" +
                "   (e.getAttribute('aria-label')||'')" +
                "  ).toLowerCase();" +

                "  if(type==='password') {" +
                "   pass=e;" +
                "  } else if(type==='text' || type==='email') {" +
                "   if(name.includes('user') || " +
                "      name.includes('login') || " +
                "      name.includes('email')) {" +
                "    user=e;" +
                "   }" +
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

                password = "";

                showMessage(
                        "ID aur Password fill ho gaye. " +
                        "CAPTCHA bharein aur IRCTC ke " +
                        "beech wale SIGN IN button ko khud dabayein."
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
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
