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

        // Read saved journey JSON as fallback

        String journeyJson =
                getIntent().getStringExtra("journey");

        if (journeyJson != null && !journeyJson.trim().isEmpty()) {

            try {
                JSONObject journey =
                        new JSONObject(journeyJson);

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
                Log.d(TAG, message.message());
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
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span,div');" +
                " for(var i=0;i<els.length;i++) {" +
                " var e=els[i];" +
                " var t=(e.innerText||e.textContent||'')" +
                " .trim().toLowerCase();" +
                " if(t==='english' && e.getClientRects().length) {" +
                " e.click();" +
                " return 'ENGLISH_CLICKED';" +
                " }" +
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
                " '.user-profile'," +
                " '.profile-icon'" +
                " ];" +

                " for(var i=0;i<selectors.length;i++) {" +
                " var e=document.querySelector(selectors[i]);" +
                " if(visible(e)) {" +
                " e.click();" +
                " return 'PROFILE_CLICKED';" +
                " }" +
                " }" +

                " return 'PROFILE_NOT_FOUND';" +
                " })()";

        webView.evaluateJavascript(js, result -> {

            if (result != null &&
                    result.contains("PROFILE_CLICKED")) {

                profileClickAttempted = true;

                handler.postDelayed(
                        this::waitForLoginFields,
                        1500
                );

            } else {

                showMessage(
                        "Please open IRCTC Login manually."
                );
            }
        });
    }

    // WAIT FOR LOGIN FIELDS

    private void waitForLoginFields() {

        if (credentialsFilled) return;

        if (userId.trim().isEmpty() || password.isEmpty()) {

            showMessage(
                    "Select a saved IRCTC account first."
            );

            return;
        }

        loginFieldAttempts++;

        fillLoginFields();
    }

    // FILL IRCTC ID AND PASSWORD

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
                " var e=inputs[i];" +
                " if(!visible(e)) continue;" +

                " var hint=(" +
                " (e.placeholder||'')+' '+" +
                " (e.getAttribute('aria-label')||'')+' '+" +
                " (e.getAttribute('formcontrolname')||'')+' '+" +
                " (e.name||'')+' '+(e.id||'')" +
                " ).toLowerCase();" +

                " if(e.type==='password') pass=e;" +

                " else if((e.type==='text'||e.type==='email') &&" +
                " (hint.indexOf('user')>=0||" +
                " hint.indexOf('login')>=0)) user=e;" +
                " }" +

                " if(!user||!pass) return 'FIELDS_NOT_FOUND';" +

                " function setValue(el,value) {" +
                " var p=Object.getPrototypeOf(el);" +
                " var d=Object.getOwnPropertyDescriptor(p,'value');" +
                " if(d&&d.set) d.set.call(el,value);" +
                " else el.value=value;" +

                " el.dispatchEvent(new Event('input'," +
                " {bubbles:true}));" +

                " el.dispatchEvent(new Event('change'," +
                " {bubbles:true}));" +
                " }" +

                " setValue(user," + safeUser + ");" +
                " setValue(pass," + safePassword + ");" +

                " return 'FIELDS_FILLED';" +
                " })()";

        webView.evaluateJavascript(js, result -> {

            if (result != null &&
                    result.contains("FIELDS_FILLED")) {

                credentialsFilled = true;

                password = "";

                showMessage(
                        "ID and Password filled."
                );

                handler.postDelayed(
                        this::clickSignInIfSafe,
                        700
                );

            } else if (loginFieldAttempts < 15) {

                handler.postDelayed(
                        this::waitForLoginFields,
                        1000
                );

            } else {

                password = "";

                showMessage(
                        "Enter login details manually."
                );
            }
        });
    }

    // PART 2 CONTINUES BELOW
    // -------- SAFE SIGN IN --------

    private void clickSignInIfSafe() {
        if (signInAttempted || webView == null) {
            return;
        }

        signInAttempted = true;

        String js =
                "(function() {" +
                "  var text = (document.body.innerText || '').toLowerCase();" +
                "  var verificationWords = [" +
                "    'captcha', 'enter captcha', 'otp', 'one time password'," +
                "    'verification code', 'verify you are human'," +
                "    'security verification'" +
                "  ];" +
                "  for (var i = 0; i < verificationWords.length; i++) {" +
                "    if (text.indexOf(verificationWords[i]) !== -1) {" +
                "      return 'VERIFICATION';" +
                "    }" +
                "  }" +
                "  var buttons = Array.from(document.querySelectorAll('button, input[type=submit]'));" +
                "  buttons = buttons.filter(function(b) {" +
                "    var r = b.getBoundingClientRect();" +
                "    var visible = r.width > 0 && r.height > 0 &&" +
                "      getComputedStyle(b).visibility !== 'hidden' &&" +
                "      getComputedStyle(b).display !== 'none';" +
                "    var label = ((b.innerText || b.value || b.getAttribute('aria-label') || '')" +
                "      .trim().toLowerCase());" +
                "    return visible && !b.disabled && label === 'sign in';" +
                "  });" +
                "  if (buttons.length !== 1) return 'AMBIGUOUS';" +
                "  buttons[0].click();" +
                "  return 'CLICKED';" +
                "})();";

        webView.evaluateJavascript(js, value -> {
            if (value == null) {
                showMessage("Sign In manually check karein.");
                return;
            }

            if (value.contains("VERIFICATION")) {
                showMessage("CAPTCHA/OTP verification ko manually complete karein.");
            } else if (value.contains("AMBIGUOUS")) {
                showMessage("Sign In button confirm nahi hua. Kripya manually click karein.");
            } else if (value.contains("CLICKED")) {
                showMessage("Sign In click kiya gaya. IRCTC ka response check karein.");
                handler.postDelayed(this::checkLoginStatus, 2500);
            } else {
                showMessage("Login manually complete karein.");
            }
        });
    }

    // -------- LOGIN STATUS --------

    private void checkLoginStatus() {
        if (webView == null) {
            return;
        }

        showMessage(
                "IRCTC login status check karein. " +
                "Agar CAPTCHA, OTP ya verification aaye to manually complete karein."
        );
    }

    // -------- JOURNEY DATA STATUS --------

    private boolean isJourneyDataAvailable() {
        return fromStation != null && !fromStation.trim().isEmpty()
                && toStation != null && !toStation.trim().isEmpty()
                && journeyDate != null && !journeyDate.trim().isEmpty();
    }

    private void showJourneyDataStatus() {
        if (isJourneyDataAvailable()) {
            String message = "Journey details received:\n"
                    + "From: " + fromStation
                    + "\nTo: " + toStation
                    + "\nDate: " + journeyDate
                    + "\nClass: " + (travelClass == null ? "" : travelClass)
                    + "\nQuota: " + (travelQuota == null ? "" : travelQuota);

            Log.d("PK_BOOKING", message);
            showMessage("Journey details PK Booking mein load ho gayi hain.");
        } else {
            showMessage("Journey details incomplete hain. Wapas jaakar details save karein.");
        }
    }

    // -------- MESSAGE --------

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

    // -------- BACK BUTTON --------

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // -------- ACTIVITY CLEANUP --------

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
