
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

import java.util.List;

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
                        "WebView not found in layout",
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
                    "Browser error: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            finish();
        }
    }

    // ==========================================
    // 1. LOAD SELECTED ENCRYPTED IRCTC ACCOUNT
    // ==========================================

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

            List<JSONObject> accounts =
                    store.getAccounts();

            if (accountIndex >= accounts.size()) {
                Log.e(TAG, "Invalid account index");
                return;
            }

            JSONObject account =
                    accounts.get(accountIndex);

            userId = account.optString("userId", "");

            password = store.getPassword(accountIndex);

            Log.d(TAG, "IRCTC account loaded");

        } catch (Exception e) {
            Log.e(TAG, "Secure account error", e);

            userId = "";
            password = "";

            Toast.makeText(
                    this,
                    "Could not read saved IRCTC account",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ==========================================
    // 2. WEBVIEW SETTINGS
    // ==========================================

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

        CookieManager cookies =
                CookieManager.getInstance();

        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(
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

                    progressBar.setProgress(progress);

                    progressBar.setVisibility(
                            progress < 100
                                    ? View.VISIBLE
                                    : View.GONE
                    );
                }
            }

            @Override
            public boolean onConsoleMessage(
                    ConsoleMessage message
            ) {
                Log.d(
                        TAG,
                        message.message()
                                + " Line: "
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
                return false;
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    android.webkit.WebResourceRequest request
            ) {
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

                Log.e(TAG, "Web error: " + description);
            }
        });
    }

    // ==========================================
    // 3. LOGIN PROCESS START
    // ==========================================

    private void startLoginProcess() {
        clickEnglish();
    }

    // ==========================================
    // 4. ENGLISH BUTTON
    // ==========================================

    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span,div');" +

                " for(var i=0;i<els.length;i++) {" +
                "   var e=els[i];" +

                "   var t=(" +
                "       e.innerText || e.textContent || ''" +
                "   ).trim().toLowerCase();" +

                "   if(t==='english' && " +
                "       e.getClientRects().length) {" +
                "       e.click();" +
                "       return 'ENGLISH_CLICKED';" +
                "   }" +
                " }" +

                " return 'ENGLISH_NOT_SHOWN';" +
                "})()";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "English: " + result);

            handler.postDelayed(
                    this::clickProfileIcon,
                    1500
            );
        });
    }

    // ==========================================
    // 5. PROFILE ICON CLICK
    // ==========================================

    private void clickProfileIcon() {

        if (profileClickAttempted) {
            return;
        }

        String js =
                "(function() {" +

                " function visible(e) {" +
                "   if(!e || !e.getClientRects().length) " +
                "       return false;" +

                "   var s=getComputedStyle(e);" +

                "   return s.display!=='none' && " +
                "          s.visibility!=='hidden';" +
                " }" +

                // First try known account/profile selectors.
                " var selectors=[" +

                " 'button[aria-label*=profile i]'," +
                " 'button[aria-label*=account i]'," +
                " 'button[aria-label*=user i]'," +
                " 'a[aria-label*=profile i]'," +
                " 'a[aria-label*=account i]'," +
                " 'button[title*=profile i]'," +
                " 'button[title*=account i]'," +
                " '[class*=profile] button'," +
                " '[class*=user] button'," +
                " '.user-profile'," +
                " '.profile-icon'" +

                " ];" +

                " for(var s=0;s<selectors.length;s++) {" +

                "   var e=document.querySelector(selectors[s]);" +

                "   if(visible(e)) {" +
                "       e.click();" +
                "       return 'PROFILE_SELECTOR_CLICKED';" +
                "   }" +
                " }" +

                // Fallback: inspect visible clickable icons
                // in the top-right area of the IRCTC page.
                " var nodes=document.querySelectorAll(" +
                " 'button,a,[role=button]');" +

                " var best=null;" +
                " var bestX=-1;" +

                " for(var i=0;i<nodes.length;i++) {" +

                "   var e=nodes[i];" +

                "   if(!visible(e)) continue;" +

                "   var r=e.getBoundingClientRect();" +

                "   if(r.top < 0 || r.top > 110) continue;" +

                "   if(r.width < 12 || r.height < 12) continue;" +

                "   if(r.left < window.innerWidth*0.65) continue;" +

                "   var icon=e.querySelector('svg,i,img');" +
                "   if(!icon) continue;" +

                "   if(r.left > bestX) {" +
                "       best=e;" +
                "       bestX=r.left;" +
                "   }" +
                " }" +

                " if(best) {" +
                "   best.click();" +
                "   return 'TOP_RIGHT_ICON_CLICKED';" +
                " }" +

                " return 'PROFILE_NOT_FOUND';" +
                "})()";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "Profile result: " + result);

            if (result != null &&
                    (result.contains("PROFILE_SELECTOR_CLICKED") ||
                     result.contains("TOP_RIGHT_ICON_CLICKED"))) {

                profileClickAttempted = true;

                Toast.makeText(
                        this,
                        "Profile icon clicked",
                        Toast.LENGTH_SHORT
                ).show();

                handler.postDelayed(
                        this::waitForLoginFields,
                        1500
                );

            } else {

                Toast.makeText(
                        this,
                        "Profile icon not found. Please open Login manually.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // ==========================================
    // 6. WAIT FOR LOGIN POPUP
    // ==========================================

    private void waitForLoginFields() {

        if (credentialsFilled) {
            return;
        }

        if (userId == null ||
                userId.trim().isEmpty() ||
                password == null ||
                password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Select a saved IRCTC account first",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        loginFieldAttempts++;

        fillLoginFields();
    }

    // ==========================================
    // 7. FILL USER ID AND PASSWORD
    // ==========================================

    private void fillLoginFields() {

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function() {" +

                " function visible(e) {" +
                "   if(!e || !e.getClientRects().length) " +
                "       return false;" +

                "   var s=getComputedStyle(e);" +

                "   return s.display!=='none' && " +
                "          s.visibility!=='hidden';" +
                " }" +

                " var inputs=document.querySelectorAll('input');" +

                " var user=null;" +
                " var pass=null;" +

                " for(var i=0;i<inputs.length;i++) {" +

                "   var e=inputs[i];" +

                "   if(!visible(e)) continue;" +

                "   var hint=(" +
                "       (e.placeholder||'')+' '+ " +
                "       (e.getAttribute('aria-label')||'')+' '+ " +
                "       (e.getAttribute('formcontrolname')||'')+' '+ " +
                "       (e.name||'')+' '+ " +
                "       (e.id||'')" +
                "   ).toLowerCase();" +

                "   if(e.type==='password') {" +
                "       pass=e;" +
                "   } else if(" +
                "       e.type==='text' || e.type==='email'" +
                "   ) {" +

                "       if(hint.indexOf('user')>=0 || " +
                "          hint.indexOf('login')>=0) {" +
                "           user=e;" +
                "       }" +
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
                "       desc.set.call(el,value);" +
                "   } else {" +
                "       el.value=value;" +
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

            Log.d(TAG, "Login fields: " + result);

            if (result != null &&
                    result.contains("LOGIN_FIELDS_FILLED")) {

                credentialsFilled = true;

                password = "";

                Toast.makeText(
                        this,
                        "ID and Password filled. Complete verification and Sign In manually.",
                        Toast.LENGTH_LONG
                ).show();

            } else if (loginFieldAttempts < 15) {

                handler.postDelayed(
                        this::waitForLoginFields,
                        1000
                );

            } else {

                password = "";

                Toast.makeText(
                        this,
                        "Login fields not identified. Please enter them manually.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // ==========================================
    // 8. BACK BUTTON
    // ==========================================

    @Override
    public void onBackPressed() {

        if (webView != null &&
                webView.canGoBack()) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }

    // ==========================================
    // 9. DESTROY WEBVIEW
    // ==========================================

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

        password = "";

        super.onDestroy();
    }
}
