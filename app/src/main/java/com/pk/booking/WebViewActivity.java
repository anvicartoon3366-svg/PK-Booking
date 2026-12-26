package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import org.json.JSONObject;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";
    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private WebView webView;
    private ProgressBar progressBar;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private boolean loginProcessStarted = false;
    private boolean profileClickAttempted = false;
    private boolean credentialsFilled = false;

    private int loginFieldAttempts = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            setContentView(R.layout.activity_webview);

            webView = findViewById(R.id.webView);
            progressBar = findViewById(R.id.progressBar);

            if (webView == null) {
                Toast.makeText(
                        this,
                        "WebView layout not found",
                        Toast.LENGTH_LONG
                ).show();
                finish();
                return;
            }

            loadSelectedIrctcAccount();
            configureWebView();

            webView.loadUrl(IRCTC_URL);

        } catch (Exception e) {
            Log.e(TAG, "Activity startup error", e);

            Toast.makeText(
                    this,
                    "Browser start error: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            finish();
        }
    }

    // Read selected account and decrypt its password.
    private void loadSelectedIrctcAccount() {

        int accountIndex = getIntent().getIntExtra(
                "selected_account_index",
                -1
        );

        if (accountIndex < 0) {
            Log.w(TAG, "No selected IRCTC account");
            return;
        }

        try {
            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            java.util.List<JSONObject> accounts =
                    store.getAccounts();

            if (accountIndex >= accounts.size()) {
                Log.e(TAG, "Selected account index invalid");
                return;
            }

            JSONObject account =
                    accounts.get(accountIndex);

            userId = account.optString("userId", "");

            // Password is decrypted only for this login attempt.
            password = store.getPassword(accountIndex);

            Log.d(TAG, "Selected IRCTC account loaded");

        } catch (Exception e) {
            Log.e(TAG, "Secure account read failed", e);

            userId = "";
            password = "";

            Toast.makeText(
                    this,
                    "IRCTC account could not be opened",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // Configure the in-app browser.
    private void configureWebView() {

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        CookieManager cookieManager =
                CookieManager.getInstance();

        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(
                webView,
                true
        );

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onProgressChanged(
                    WebView view,
                    int progress
            ) {
                super.onProgressChanged(view, progress);

                if (progressBar != null) {
                    progressBar.setVisibility(
                            progress < 100
                                    ? View.VISIBLE
                                    : View.GONE
                    );

                    progressBar.setProgress(progress);
                }
            }

            @Override
            public boolean onConsoleMessage(
                    ConsoleMessage message
            ) {
                Log.d(
                        TAG,
                        message.message()
                                + " line "
                                + message.lineNumber()
                );

                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(
                    WebView view,
                    String url
            ) {
                super.onPageFinished(view, url);

                Log.d(TAG, "Page loaded: " + url);

                if (!loginProcessStarted &&
                        url != null &&
                        url.startsWith(
                                "https://www.irctc.co.in/"
                        )) {

                    loginProcessStarted = true;

                    handler.postDelayed(
                            WebViewActivity.this::startLoginProcess,
                            5000
                    );
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    String url
            ) {
                // Keep website navigation inside this WebView.
                return false;
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    android.webkit.WebResourceRequest request
            ) {
                // Keep IRCTC navigation inside this WebView.
                return false;
            }

            @Override
            public void onReceivedError(
                    WebView view,
                    int errorCode,
                    String description,
                    String failingUrl
            ) {
                super.onReceivedError(
                        view,
                        errorCode,
                        description,
                        failingUrl
                );

                Log.e(
                        TAG,
                        "Web error: " + description
                );
            }
        });
    }

    // Step 1: Click English only when a visible option exists.
    private void startLoginProcess() {

        clickEnglish();
    }

    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span,div');" +
                " for(var i=0;i<els.length;i++) {" +
                "   var e=els[i];" +
                "   var t=(e.innerText||e.textContent||'')" +
                "       .trim().toLowerCase();" +
                "   if(t==='english' && e.getClientRects().length) {" +
                "     e.click();" +
                "     return 'ENGLISH_CLICKED';" +
                "   }" +
                " }" +
                " return 'ENGLISH_NOT_SHOWN';" +
                "})()";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "English result: " + result);

            handler.postDelayed(
                    this::clickProfileIcon,
                    1200
            );
        });
    }

    // Step 2: Try to identify the visible profile/account icon.
    private void clickProfileIcon() {

        if (profileClickAttempted) {
            return;
        }

        String js =
                "(function() {" +
                " var selectors=[" +
                " 'button[aria-label*=profile i]'," +
                " 'button[aria-label*=account i]'," +
                " 'button[aria-label*=user i]'," +
                " 'a[aria-label*=profile i]'," +
                " 'a[aria-label*=account i]'," +
                " 'button[title*=profile i]'," +
                " 'button[title*=account i]'," +
                " '.user-profile'," +
                " '.profile-icon'" +
                " ];" +
                " for(var s=0;s<selectors.length;s++) {" +
                "   var e=document.querySelector(selectors[s]);" +
                "   if(e && e.getClientRects().length) {" +
                "     e.click();" +
                "     return 'PROFILE_CLICKED';" +
                "   }" +
                " }" +
                " return 'PROFILE_SELECTOR_NOT_FOUND';" +
                "})()";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "Profile result: " + result);

            if (result != null &&
                    result.contains("PROFILE_CLICKED")) {

                profileClickAttempted = true;

                handler.postDelayed(
                        this::waitForLoginFields,
                        1200
                );

            } else {

                Toast.makeText(
                        this,
                        "Profile icon not identified. Please open Login manually.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // Step 3: Wait for the Login popup fields to appear.
    private void waitForLoginFields() {

        if (credentialsFilled) {
            return;
        }

        if (userId == null || userId.isEmpty() ||
                password == null || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please select and save an IRCTC account first.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        loginFieldAttempts++;

        fillLoginFields();
    }

    // Step 4: Fill visible username and password fields.
    private void fillLoginFields() {

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function() {" +

                " function visible(e) {" +
                "   return e && e.getClientRects().length > 0 &&" +
                "   getComputedStyle(e).visibility !== 'hidden' &&" +
                "   getComputedStyle(e).display !== 'none';" +
                " }" +

                " var inputs=document.querySelectorAll('input');" +
                " var user=null;" +
                " var pass=null;" +

                " for(var i=0;i<inputs.length;i++) {" +
                "   var e=inputs[i];" +
                "   if(!visible(e)) continue;" +

                "   var hint=(" +
                "     (e.placeholder||'')+' '+ " +
                "     (e.getAttribute('aria-label')||'')+' '+ " +
                "     (e.getAttribute('formcontrolname')||'')+' '+ " +
                "     (e.name||'')+' '+(e.id||'')" +
                "   ).toLowerCase();" +

                "   if(e.type==='password') {" +
                "     pass=e;" +
                "   } else if(" +
                "     e.type==='text' || e.type==='email'" +
                "   ) {" +
                "     if(hint.indexOf('user')>=0 ||" +
                "        hint.indexOf('login')>=0) {" +
                "       user=e;" +
                "     }" +
                "   }" +
                " }" +

                " if(!user || !pass) {" +
                "   return 'LOGIN_FIELDS_NOT_FOUND';" +
                " }" +

                " function setValue(el,value) {" +
                "   var proto=Object.getPrototypeOf(el);" +
                "   var desc=Object.getOwnPropertyDescriptor(" +
                "       proto,'value');" +
                "   if(desc && desc.set) {" +
                "     desc.set.call(el,value);" +
                "   } else {" +
                "     el.value=value;" +
                "   }" +
                "   el.dispatchEvent(new Event(" +
                "       'input',{bubbles:true}));" +
                "   el.dispatchEvent(new Event(" +
                "       'change',{bubbles:true}));" +
                " }" +

                " setValue(user," + safeUser + ");" +
                " setValue(pass," + safePassword + ");" +

                " return 'LOGIN_FIELDS_FILLED';" +
                "})()";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "Login field result: " + result);

            if (result != null &&
                    result.contains("LOGIN_FIELDS_FILLED")) {

                credentialsFilled = true;

                // Clear Java password after filling.
                password = "";

                Toast.makeText(
                        this,
                        "IRCTC ID and Password filled. Check the page and continue manually.",
                        Toast.LENGTH_LONG
                ).show();

            } else if (loginFieldAttempts < 15) {

                handler.postDelayed(
                        this::waitForLoginFields,
                        1000
                );

            } else {

                Toast.makeText(
                        this,
                        "Login fields not found. Please enter details manually.",
                        Toast.LENGTH_LONG
                ).show();

                password = "";
            }
        });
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
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.clearHistory();
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }

        // Do not keep the password in memory longer than needed.
        password = "";

        super.onDestroy();
    }
}

