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

    // READ SAVED JOURNEY

    private void readJourneyData() {

        fromStation = getIntent().getStringExtra("from_station");
        toStation = getIntent().getStringExtra("to_station");
        journeyDate = getIntent().getStringExtra("journey_date");
        travelClass = getIntent().getStringExtra("travel_class");
        travelQuota = getIntent().getStringExtra("travel_quota");

        if (fromStation == null) fromStation = "";
        if (toStation == null) toStation = "";
        if (journeyDate == null) journeyDate = "";
        if (travelClass == null) travelClass = "";
        if (travelQuota == null) travelQuota = "";
    }

    // LOAD ENCRYPTED IRCTC ACCOUNT

    private void loadSelectedIrctcAccount() {

        int accountIndex = getIntent().getIntExtra(
                "selected_account_index", -1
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
            public void onProgressChanged(
                    WebView view, int progress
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
                Log.d(TAG, message.message());
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(
                    WebView view, String url
            ) {
                super.onPageFinished(view, url);

                if (!loginProcessStarted
                        && url != null
                        && url.startsWith(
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
                    WebView view, String url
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

    // START LOGIN

    private void startLoginProcess() {
        clickEnglish();
    }

    // ENGLISH BUTTON

    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span,div');" +
                " for(var i=0;i<els.length;i++) {" +
                " var e=els[i];" +
                " var t=(e.innerText||e.textContent||'')" +
                " .trim().toLowerCase();" +
                " if(t==='english' && e.getClientRects().length) {" +
                " e.click(); return 'ENGLISH_CLICKED';" +
                " } } return 'NOT_FOUND'; })()";

        webView.evaluateJavascript(js, result -> {
            handler.postDelayed(this::clickProfileIcon, 1500);
        });
    }

    // PROFILE ICON

    private void clickProfileIcon() {

        if (profileClickAttempted) return;

        String js =
                "(function() {" +
                " function visible(e) {" +
                " return e && e.getClientRects().length &&" +
                " getComputedStyle(e).display!=='none' &&" +
                " getComputedStyle(e).visibility!=='hidden';" +
                " }" +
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
                " '.user-profile','.profile-icon'" +
                " ];" +
                " for(var i=0;i<selectors.length;i++) {" +
                " var e=document.querySelector(selectors[i]);" +
                " if(visible(e)) {" +
                " e.click(); return 'PROFILE_CLICKED';" +
                " } } return 'PROFILE_NOT_FOUND'; })()";

        webView.evaluateJavascript(js, result -> {

            if (result != null &&
                    result.contains("PROFILE_CLICKED")) {

                profileClickAttempted = true;

                handler.postDelayed(
                        this::waitForLoginFields, 1500
                );

            } else {
                Toast.makeText(
                        this,
                        "Please open IRCTC Login manually.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // WAIT FOR LOGIN FIELDS

    private void waitForLoginFields() {

        if (credentialsFilled) return;

        if (userId.trim().isEmpty() || password.isEmpty()) {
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

    // FILL ID AND PASSWORD

    private void fillLoginFields() {

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function() {" +
                " function visible(e) {" +
                " return e && e.getClientRects().length &&" +
                " getComputedStyle(e).display!=='none' &&" +
                " getComputedStyle(e).visibility!=='hidden';" +
                " }" +
                " var inputs=document.querySelectorAll('input');" +
                " var user=null,pass=null;" +
                " for(var i=0;i<inputs.length;i++) {" +
                " var e=inputs[i]; if(!visible(e)) continue;" +
                " var hint=((e.placeholder||'')+' '+ " +
                " (e.getAttribute('aria-label')||'')+' '+ " +
                " (e.getAttribute('formcontrolname')||'')+' '+ " +
                " (e.name||'')+' '+(e.id||'' )).toLowerCase();" +
                " if(e.type==='password') pass=e;" +
                " else if((e.type==='text'||e.type==='email') &&" +
                " (hint.indexOf('user')>=0||hint.indexOf('login')>=0))" +
                " user=e;" +
                " }" +
                " if(!user||!pass) return 'FIELDS_NOT_FOUND';" +
                " function setValue(el,value) {" +
                " var p=Object.getPrototypeOf(el);" +
                " var d=Object.getOwnPropertyDescriptor(p,'value');" +
                " if(d&&d.set) d.set.call(el,value);" +
                " else el.value=value;" +
                " el.dispatchEvent(new Event('input',{bubbles:true}));" +
                " el.dispatchEvent(new Event('change',{bubbles:true}));" +
                " }" +
                " setValue(user," + safeUser + ");" +
                " setValue(pass," + safePassword + ");" +
                " return 'FIELDS_FILLED'; })()";

        webView.evaluateJavascript(js, result -> {

            if (result != null && result.contains("FIELDS_FILLED")) {

                credentialsFilled = true;
                password = "";

                Toast.makeText(
                        this,
                        "ID and Password filled.",
                        Toast.LENGTH_SHORT
                ).show();

                handler.postDelayed(
                        this::clickSignInIfSafe, 700
                );

            } else if (loginFieldAttempts < 15) {

                handler.postDelayed(
                        this::waitForLoginFields, 1000
                );

            } else {

                password = "";

                Toast.makeText(
                        this,
                        "Enter login details manually.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // -------- PART 2 CONTINUES BELOW --------
// -------- PART 2/2 STARTS HERE --------

private void clickSignInIfSafe() {

    if (webView == null || isFinishing()) return;

    String javascript =
            "(function() {" +
            "  var body = (document.body.innerText || '').toLowerCase();" +

            // CAPTCHA, OTP या verification दिखे तो Sign In अपने आप न दबाएँ
            "  var verification = /captcha|enter otp|one time password|verification code|security code/.test(body);" +
            "  if (verification) return 'VERIFICATION_REQUIRED';" +

            "  var buttons = Array.from(document.querySelectorAll('button,input[type=submit],input[type=button]'));" +
            "  buttons = buttons.filter(function(b) {" +
            "    var r = b.getBoundingClientRect();" +
            "    var s = window.getComputedStyle(b);" +
            "    var label = (b.innerText || b.value || b.getAttribute('aria-label') || '').trim().toLowerCase();" +
            "    return r.width > 0 && r.height > 0 && s.display !== 'none' && s.visibility !== 'hidden' && !b.disabled && label === 'sign in';" +
            "  });" +

            "  if (buttons.length === 1) {" +
            "    buttons[0].click();" +
            "    return 'CLICKED';" +
            "  }" +

            "  if (buttons.length > 1) return 'MULTIPLE_BUTTONS';" +
            "  return 'NOT_FOUND';" +
            "})();";

    webView.evaluateJavascript(javascript, result -> {

        if (result == null) {
            showMessage("Sign In manually करें।");
            return;
        }

        switch (result.replace("\"", "")) {

            case "VERIFICATION_REQUIRED":
                showMessage("CAPTCHA/OTP verification manually पूरा करें।");
                break;

            case "CLICKED":
                showMessage("Sign In दबाया गया। Login status जाँचें।");
                handler.postDelayed(this::checkLoginStatus, 3000);
                break;

            case "MULTIPLE_BUTTONS":
                showMessage("एक से अधिक Sign In बटन मिले। कृपया manually दबाएँ।");
                break;

            default:
                showMessage("Sign In बटन नहीं मिला। कृपया manually दबाएँ।");
                break;
        }
    });
}


private void checkLoginStatus() {

    if (webView == null || isFinishing()) return;

    String javascript =
            "(function() {" +
            "  var passwordField = Array.from(document.querySelectorAll('input[type=password]'))" +
            "    .some(function(e) {" +
            "      var r=e.getBoundingClientRect();" +
            "      return r.width>0 && r.height>0;" +
            "    });" +

            "  var text=(document.body.innerText || '').toLowerCase();" +
            "  var verification=/captcha|enter otp|one time password|verification code/.test(text);" +

            "  if (verification) return 'VERIFICATION';" +
            "  if (passwordField) return 'LOGIN_PENDING';" +
            "  return 'CHECK_MANUALLY';" +
            "})();";

    webView.evaluateJavascript(javascript, result -> {

        if (result == null) {
            showMessage("IRCTC पर अपना Login status जाँचें।");
            return;
        }

        String status = result.replace("\"", "");

        if ("VERIFICATION".equals(status)) {
            showMessage("IRCTC verification बाकी है। इसे manually पूरा करें।");
        } else if ("LOGIN_PENDING".equals(status)) {
            showMessage("Login अभी पूरा नहीं हुआ है।");
        } else {
            showMessage("कृपया IRCTC पेज पर Login सफल हुआ है या नहीं जाँचें।");
        }
    });
}


private boolean isJourneyDataAvailable() {

    return journeyData != null
            && !journeyData.optString("from", "").trim().isEmpty()
            && !journeyData.optString("to", "").trim().isEmpty()
            && !journeyData.optString("date", "").trim().isEmpty();
}


private void showJourneyDataStatus() {

    if (isJourneyDataAvailable()) {

        String from = journeyData.optString("from", "");
        String to = journeyData.optString("to", "");
        String date = journeyData.optString("date", "");

        showMessage(
                "Saved Journey: " + from
                        + " to " + to
                        + " | Date: " + date
        );

    } else {
        showMessage("Saved Journey data उपलब्ध नहीं है।");
    }
}


private void showMessage(String message) {

    if (isFinishing()) return;

    runOnUiThread(() ->
            Toast.makeText(
                    WebViewActivity.this,
                    message,
                    Toast.LENGTH_LONG
            ).show()
    );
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

    // Memory में मौजूद password साफ करें
    password = "";

    super.onDestroy();
}

// -------- PART 2/2 ENDS HERE --------

}
