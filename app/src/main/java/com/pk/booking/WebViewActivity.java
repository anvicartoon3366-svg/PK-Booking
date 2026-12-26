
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
import android.webkit.WebResourceRequest;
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

    private String fromStation = "";
    private String toStation = "";
    private String journeyDate = "";
    private String travelClass = "";
    private String travelQuota = "";

    private boolean loginProcessStarted = false;
    private boolean profileClickAttempted = false;
    private boolean credentialsFilled = false;
    private boolean signInAttempted = false;
    private boolean loginConfirmed = false;

    private int loginFieldAttempts = 0;
    private int loginCheckAttempts = 0;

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

            readJourneyData();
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

    // READ SAVED JOURNEY DATA

    private void readJourneyData() {

        fromStation = getIntent().getStringExtra("from_station");
        toStation = getIntent().getStringExtra("to_station");
        journeyDate = getIntent().getStringExtra("journey_date");
        travelClass = getIntent().getStringExtra("travel_class");
        travelQuota = getIntent().getStringExtra("travel_quota");

        String journeyJson =
                getIntent().getStringExtra("journey");

        if (journeyJson != null && !journeyJson.trim().isEmpty()) {
            try {
                JSONObject journey = new JSONObject(journeyJson);

                if (fromStation == null || fromStation.isEmpty()) {
                    fromStation = journey.optString("from", "");
                }

                if (toStation == null || toStation.isEmpty()) {
                    toStation = journey.optString("to", "");
                }

                if (journeyDate == null || journeyDate.isEmpty()) {
                    journeyDate = journey.optString("date", "");
                }

                if (travelClass == null || travelClass.isEmpty()) {
                    travelClass = journey.optString(
                            "travelClass",
                            journey.optString("class", "")
                    );
                }

                if (travelQuota == null || travelQuota.isEmpty()) {
                    travelQuota = journey.optString("quota", "");
                }

            } catch (Exception e) {
                Log.e(TAG, "Journey JSON error", e);
            }
        }

        if (fromStation == null) fromStation = "";
        if (toStation == null) toStation = "";
        if (journeyDate == null) journeyDate = "";
        if (travelClass == null) travelClass = "";
        if (travelQuota == null) travelQuota = "";
    }

    // LOAD SELECTED ENCRYPTED IRCTC ACCOUNT

    private void loadSelectedIrctcAccount() {

        int accountIndex = getIntent().getIntExtra(
                "selected_account_index",
                -1
        );

        if (accountIndex < 0) return;

        try {
            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            List<JSONObject> accounts =
                    store.getAccounts();

            if (accountIndex >= accounts.size()) return;

            JSONObject account = accounts.get(accountIndex);

            userId = account.optString("userId", "");
            password = store.getPassword(accountIndex);

            if (password == null) password = "";

        } catch (Exception e) {
            Log.e(TAG, "Secure account error", e);

            userId = "";
            password = "";

            showMessage("Could not read saved IRCTC account");
        }
    }

    // WEBVIEW SETTINGS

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

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onProgressChanged(WebView view, int progress) {
                super.onProgressChanged(view, progress);

                if (progressBar != null) {
                    progressBar.setProgress(progress);
                    progressBar.setVisibility(
                            progress < 100 ? View.VISIBLE : View.GONE
                    );
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                Log.d(TAG, message.message());
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                if (!loginProcessStarted
                        && url != null
                        && url.startsWith("https://www.irctc.co.in/")) {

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
                    WebResourceRequest request
            ) {
                return false;
            }
        });
    }

    // START LOGIN PROCESS

    private void startLoginProcess() {
        clickEnglish();
    }

    // ENGLISH BUTTON

    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll('button,a,[role=button],span,div');" +
                " for(var i=0;i<els.length;i++) {" +
                "   var e=els[i];" +
                "   var t=(e.innerText||e.textContent||'').trim().toLowerCase();" +
                "   if(t==='english' && e.getClientRects().length) {" +
                "     e.click();" +
                "     return 'ENGLISH_CLICKED';" +
                "   }" +
                " }" +
                " return 'NOT_FOUND';" +
                " })()";

        webView.evaluateJavascript(js, result -> {
            handler.postDelayed(
                    this::clickProfileIcon,
                    1500
            );
        });
    }

    // PROFILE / LOGIN BUTTON

    private void clickProfileIcon() {

        if (profileClickAttempted || webView == null) return;

        String js =
                "(function() {" +
                " function visible(e) {" +
                "   if(!e) return false;" +
                "   var r=e.getBoundingClientRect();" +
                "   var s=getComputedStyle(e);" +
                "   return r.width>0 && r.height>0 &&" +
                "     s.display!=='none' && s.visibility!=='hidden';" +
                " }" +

                " var selectors=[" +
                "   'button[aria-label*=profile i]'," +
                "   'button[aria-label*=account i]'," +
                "   'button[aria-label*=user i]'," +
                "   'a[aria-label*=profile i]'," +
                "   'a[aria-label*=account i]'," +
                "   'button[title*=profile i]'," +
                "   'button[title*=account i]'," +
                "   '[class*=profile] button'," +
                "   '[class*=user] button'," +
                "   '.user-profile'," +
                "   '.profile-icon'" +
                " ];" +

                " for(var i=0;i<selectors.length;i++) {" +
                "   var e=document.querySelector(selectors[i]);" +
                "   if(visible(e)) {" +
                "     e.click();" +
                "     return 'PROFILE_CLICKED';" +
                "   }" +
                " }" +

                " var els=document.querySelectorAll('button,a,[role=button]');" +
                " for(var j=0;j<els.length;j++) {" +
                "   var e=els[j];" +
                "   if(!visible(e)) continue;" +
                "   var t=(e.innerText||e.textContent||'').trim();" +
                "   if(/^(login|login\\/register)$/i.test(t)) {" +
                "     e.click();" +
                "     return 'PROFILE_CLICKED';" +
                "   }" +
                " }" +

                " return 'PROFILE_NOT_FOUND';" +
                " })()";

        webView.evaluateJavascript(js, result -> {

            if (result != null && result.contains("PROFILE_CLICKED")) {

                profileClickAttempted = true;

                handler.postDelayed(
                        this::waitForLoginFields,
                        1800
                );

            } else {
                showMessage(
                        "Profile/Login button nahi mila. Manually open karein."
                );
            }
        });
    }

    // WAIT FOR LOGIN FIELDS

    private void waitForLoginFields() {

        if (credentialsFilled) return;

        if (userId.trim().isEmpty() || password.isEmpty()) {
            showMessage("Select a saved IRCTC account first.");
            return;
        }

        loginFieldAttempts++;

        if (loginFieldAttempts > 20) {
            showMessage("Login fields nahi mile. Manually login karein.");
            return;
        }

        fillLoginFields();
    }

    // FILL IRCTC ID AND PASSWORD

    private void fillLoginFields() {

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function() {" +

                " function visible(e) {" +
                "   if(!e) return false;" +
                "   var r=e.getBoundingClientRect();" +
                "   var s=getComputedStyle(e);" +
                "   return r.width>0 && r.height>0 &&" +
                "     s.display!=='none' && s.visibility!=='hidden';" +
                " }" +

                " var inputs=document.querySelectorAll('input');" +
                " var user=null,pass=null;" +

                " for(var i=0;i<inputs.length;i++) {" +
                "   var e=inputs[i];" +
                "   if(!visible(e)) continue;" +

                "   var hint=(" +
                "     (e.placeholder||'')+' '+" +
                "     (e.getAttribute('aria-label')||'')+' '+" +
                "     (e.getAttribute('formcontrolname')||'')+' '+" +
                "     (e.name||'')+' '+(e.id||'')" +
                "   ).toLowerCase();" +

                "   if(e.type==='password') pass=e;" +
                "   else if((e.type==='text'||e.type==='email') &&" +
                "     (hint.indexOf('user')>=0||hint.indexOf('login')>=0)) user=e;" +
                " }" +

                " if(!user||!pass) return 'FIELDS_NOT_FOUND';" +

                " function setValue(el,value) {" +
                "   var p=Object.getPrototypeOf(el);" +
                "   var d=Object.getOwnPropertyDescriptor(p,'value');" +
                "   if(d&&d.set) d.set.call(el,value);" +
                "   else el.value=value;" +
                "   el.dispatchEvent(new Event('input',{bubbles:true}));" +
                "   el.dispatchEvent(new Event('change',{bubbles:true}));" +
                " }" +

                " setValue(user," + safeUser + ");" +
                " setValue(pass," + safePassword + ");" +

                " return 'FIELDS_FILLED';" +
                " })()";

        webView.evaluateJavascript(js, result -> {

            if (result != null && result.contains("FIELDS_FILLED")) {

                credentialsFilled = true;
                password = "";

                showMessage("IRCTC ID and Password filled.");

                handler.postDelayed(
                        this::clickSignInIfSafe,
                        1200
                );

            } else {
                handler.postDelayed(
                        this::waitForLoginFields,
                        1000
                );
            }
        });
    }

    // PART 2 CONTINUES BELOW
    // SAFE SIGN IN BUTTON CLICK

    private void clickSignInIfSafe() {

        if (signInAttempted || webView == null) return;

        String js =
                "(function() {" +

                " function visible(e) {" +
                "   if(!e) return false;" +
                "   var r=e.getBoundingClientRect();" +
                "   var s=getComputedStyle(e);" +
                "   return r.width>0 && r.height>0 &&" +
                "     s.display!=='none' && s.visibility!=='hidden';" +
                " }" +

                // Check actual visible CAPTCHA / OTP fields only

                " var captcha=document.querySelectorAll(" +
                "   'input[name*=captcha i],input[id*=captcha i]');" +

                " for(var i=0;i<captcha.length;i++) {" +
                "   if(visible(captcha[i])) return 'CAPTCHA';" +
                " }" +

                " var otp=document.querySelectorAll(" +
                "   'input[autocomplete=one-time-code],input[name*=otp i],input[id*=otp i]');" +

                " for(var j=0;j<otp.length;j++) {" +
                "   if(visible(otp[j])) return 'OTP';" +
                " }" +

                // Find visible SIGN IN button

                " var all=document.querySelectorAll(" +
                "   'button,input[type=submit],input[type=button],[role=button]');" +

                " var matches=[];" +

                " for(var k=0;k<all.length;k++) {" +
                "   var e=all[k];" +
                "   if(!visible(e) || e.disabled) continue;" +

                "   var t=(" +
                "     e.innerText || e.value ||" +
                "     e.getAttribute('aria-label') || ''" +
                "   ).trim();" +

                "   if(/^sign\\\\s*in$/i.test(t)) matches.push(e);" +
                " }" +

                " if(matches.length===0) return 'NOT_FOUND';" +
                " if(matches.length!==1) return 'AMBIGUOUS';" +

                " matches[0].click();" +
                " return 'CLICKED';" +

                " })()";

        webView.evaluateJavascript(js, result -> {

            if (result == null) {
                showMessage("SIGN IN button nahi mila.");
                return;
            }

            if (result.contains("CAPTCHA")) {
                showMessage("CAPTCHA manually complete karein.");
                return;
            }

            if (result.contains("OTP")) {
                showMessage("OTP manually enter karein.");
                return;
            }

            if (result.contains("CLICKED")) {

                signInAttempted = true;

                showMessage(
                        "SIGN IN click kiya gaya. IRCTC response check karein."
                );

                handler.postDelayed(
                        this::checkLoginStatus,
                        3000
                );

            } else if (result.contains("NOT_FOUND")
                    || result.contains("AMBIGUOUS")) {

                showMessage(
                        "SIGN IN button confirm nahi hua. Kripya manually click karein."
                );
            }
        });
    }

    // LOGIN STATUS

    private void checkLoginStatus() {

        if (webView == null) return;

        showMessage(
                "IRCTC login status check karein. " +
                "Verification aaye to manually complete karein."
        );
    }

    // JOURNEY DATA STATUS

    private boolean isJourneyDataAvailable() {

        return fromStation != null
                && !fromStation.trim().isEmpty()
                && toStation != null
                && !toStation.trim().isEmpty()
                && journeyDate != null
                && !journeyDate.trim().isEmpty();
    }

    private void showJourneyDataStatus() {

        if (isJourneyDataAvailable()) {

            String message =
                    "Journey details received:\n"
                    + "From: " + fromStation
                    + "\nTo: " + toStation
                    + "\nDate: " + journeyDate
                    + "\nClass: " + travelClass
                    + "\nQuota: " + travelQuota;

            Log.d(TAG, message);

            showMessage(
                    "Journey details PK Booking mein load ho gayi hain."
            );

        } else {

            showMessage(
                    "Journey details incomplete hain. Wapas jaakar details save karein."
            );
        }
    }

    // SHOW MESSAGE

    private void showMessage(String message) {

        if (message == null || message.trim().isEmpty()) {
            return;
        }

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // BACK BUTTON

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // CLEANUP

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (webView != null) {

            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.removeJavascriptInterface("AndroidBridge");
            webView.destroy();

            webView = null;
        }

        password = null;

        super.onDestroy();
    }
}
