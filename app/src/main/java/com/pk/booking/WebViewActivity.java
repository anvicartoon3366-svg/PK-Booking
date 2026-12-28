package com.pk.booking;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

public class WebViewActivity extends AppCompatActivity {

    private static final String TAG = "PK_WEBVIEW";
    private static final long RETRY_DELAY = 1500L;
    private static final String PREFS_NAME = "PK_BOOKING_PREFS";

    private WebView webView;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";
    private JSONObject savedJourney;

    private boolean englishDone = false;
    private boolean profileDone = false;
    private boolean loginPopupReady = false;
    private boolean credentialsFilled = false;
    private boolean signInClicked = false;
    private boolean journeyStarted = false;
    private boolean actionRunning = false;

    private IrctcLoginMonitor loginMonitor;
    private IrctcJourneyAutomation journeyAutomation;
    private IrctcTrainSelectionAutomation trainSelectionAutomation;

    private final Runnable loginWatcher = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || webView == null || signInClicked) return;
            if (actionRunning) return;
            if (!englishDone) { clickEnglishOrContinue(); return; }
            if (!profileDone) { clickProfileIcon(); return; }
            if (!loginPopupReady) { checkLoginPopup(); return; }
            if (!credentialsFilled) { fillLoginDetails(); return; }
            clickSignIn();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_webview);

        webView = findViewById(R.id.webView);
        if (webView == null) {
            showMessage("WebView layout mein nahi mila.");
            finish();
            return;
        }

        // WebView Settings
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setDatabaseEnabled(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setSupportZoom(true);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.getSettings().setDisplayZoomControls(false);
        webView.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(true);

        // WebViewClient: koi bhi URL block na ho, sab usi WebView mein khule
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return false;
            }
        });

        // WebChromeClient: popup / new window ko bhi usi WebView mein load karo
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                // Naya popup window khule to usko isi WebView mein kholo
                WebView tempWebView = new WebView(WebViewActivity.this);
                WebView.HitTestResult result = view.getHitTestResult();
                String data = result.getExtra();

                if (data != null && !data.isEmpty()) {
                    webView.loadUrl(data);
                    return true;
                }

                // Agar data direct nahi mila, to tempWebView ke transport se URL pakdo
                tempWebView.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, String url) {
                        webView.loadUrl(url);
                        return true;
                    }

                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                        webView.loadUrl(request.getUrl().toString());
                        return true;
                    }
                });

                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(tempWebView);
                resultMsg.sendToTarget();
                return true;
            }
        });

        loadFromIntentOrPrefs();

        if (!validateCredentials()) {
            return;
        }

        webView.loadUrl("https://www.irctc.co.in/nget/train-search");
        handler.post(loginWatcher);
    }

    private void loadFromIntentOrPrefs() {
        Intent intent = getIntent();

        if (intent != null) {
            String u = intent.getStringExtra("userId");
            String p = intent.getStringExtra("password");
            String j = intent.getStringExtra("journey");
            if (u != null && !u.trim().isEmpty()) userId = u.trim();
            if (p != null && !p.isEmpty()) password = p;
            if (j != null && !j.trim().isEmpty()) {
                try { savedJourney = new JSONObject(j); } catch (Exception ignored) {}
            }
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (userId.isEmpty()) userId = prefs.getString("irctc_id", "");
        if (password.isEmpty()) password = prefs.getString("irctc_password", "");
        if (savedJourney == null) {
            String j = prefs.getString("saved_journey", "");
            if (!j.isEmpty()) {
                try { savedJourney = new JSONObject(j); } catch (Exception ignored) {}
            }
        }
    }

    private boolean validateCredentials() {
        try {
            if (userId == null || userId.trim().isEmpty() ||
                    password == null || password.isEmpty()) {
                showMessage("IRCTC ID ya Password khali hai.");
                finish();
                return false;
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Secure account loading failed", e);
            showMessage("Secure IRCTC account load nahi hua.");
            finish();
            return false;
        }
    }

    private void scheduleNextAttempt() {
        actionRunning = false;
        if (!isFinishing() && webView != null && !signInClicked) {
            handler.removeCallbacks(loginWatcher);
            handler.postDelayed(loginWatcher, RETRY_DELAY);
        }
    }

    private void runJavaScript(String js, ValueCallback<String> callback) {
        if (webView == null || isFinishing()) {
            actionRunning = false;
            return;
        }
        webView.evaluateJavascript(js, callback);
    }

    private void clickEnglishOrContinue() {
        actionRunning = true;
        String js =
                "(function(){"
                + "function visible(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var items=[...document.querySelectorAll('button,a,[role=button],span')];"
                + "var english=items.find(e=>visible(e)&&(e.innerText||e.textContent||'').trim().toLowerCase()==='english');"
                + "if(english){english.click();return 'ENGLISH_CLICKED';}"
                + "var body=(document.body.innerText||'').toLowerCase();"
                + "if(body.includes('irctc')||document.getElementById('origin'))return 'ALREADY_ENGLISH';"
                + "return 'WAIT';"
                + "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "English: " + result);
            if (result != null && (result.contains("ENGLISH_CLICKED") || result.contains("ALREADY_ENGLISH"))) {
                englishDone = true;
            }
            scheduleNextAttempt();
        });
    }

    private void clickProfileIcon() {
        actionRunning = true;
        String js =
                "(function(){"
                + "function visible(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "if([...document.querySelectorAll('input[type=password]')].some(visible))return 'LOGIN_ALREADY_VISIBLE';"
                + "var all=[...document.querySelectorAll('button,a,[role=button]')].filter(visible);"
                + "var named=all.find(e=>{var t=((e.getAttribute('aria-label')||'')+' '+(e.getAttribute('title')||'')+' '+(e.className||'')+' '+(e.innerHTML||'')).toLowerCase();return /profile|account|user|person|pi-user|fa-user/.test(t);});"
                + "if(named){named.click();return 'PROFILE_CLICKED';}"
                + "var headers=[...document.querySelectorAll('header,nav,.header,.ui-header,.navbar')];"
                + "for(var h of headers){var buttons=[...h.querySelectorAll('button,a,[role=button]')].filter(visible);var icons=buttons.filter(e=>!(e.innerText||e.textContent||'').trim()&&e.querySelector('svg,i,img'));if(icons.length>=2){icons[icons.length-1].click();return 'PROFILE_CLICKED';}}"
                + "return 'PROFILE_NOT_FOUND';"
                + "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "Profile: " + result);
            if (result != null && (result.contains("PROFILE_CLICKED") || result.contains("LOGIN_ALREADY_VISIBLE"))) {
                profileDone = true;
            }
            scheduleNextAttempt();
        });
    }

    private void checkLoginPopup() {
        actionRunning = true;
        String js =
                "(function(){"
                + "function visible(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var pass=[...document.querySelectorAll('input[type=password]')].find(visible);"
                + "if(pass)return 'LOGIN_POPUP_OPEN';"
                + "var items=[...document.querySelectorAll('button,a,[role=button],li,span')].filter(visible);"
                + "var login=items.find(e=>{var t=(e.innerText||e.textContent||'').trim().toLowerCase();return t==='login'||t==='log in'||t==='login/register'||t==='login / register';});"
                + "if(login){login.click();return 'LOGIN_MENU_CLICKED';}"
                + "return 'LOGIN_POPUP_WAIT';"
                + "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "Login popup: " + result);
            if (result != null && (result.contains("LOGIN_POPUP_OPEN") || result.contains("LOGIN_MENU_CLICKED"))) {
                loginPopupReady = true;
            }
            scheduleNextAttempt();
        });
    }

    private void fillLoginDetails() {
        if (userId == null || userId.trim().isEmpty() || password == null || password.isEmpty()) {
            showMessage("IRCTC ID ya Password available nahi hai.");
            return;
        }

        actionRunning = true;
        final String safeUser = JSONObject.quote(userId.trim());
        final String safePassword = JSONObject.quote(password);

        String js =
                "(function(){"
                + "function visible(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var pass=[...document.querySelectorAll('input[type=password]')].find(visible);"
                + "if(!pass)return 'PASSWORD_FIELD_NOT_FOUND';"
                + "function getLoginScope(p){var node=p;for(var i=0;i<12&&node;i++,node=node.parentElement){var candidates=[...node.querySelectorAll('input:not([type=password]):not([type=hidden])')].filter(visible);if(candidates.length>0)return node;}return null;}"
                + "var scope=getLoginScope(pass);"
                + "if(!scope)return 'LOGIN_CONTAINER_NOT_FOUND';"
                + "var inputs=[...scope.querySelectorAll('input:not([type=password]):not([type=hidden])')].filter(visible);"
                + "var user=inputs.find(e=>{var info=((e.placeholder||'')+' '+(e.getAttribute('aria-label')||'')+' '+(e.name||'')+' '+(e.id||'')+' '+(e.getAttribute('autocomplete')||'')).toLowerCase();return /user.?name|username|irctc.?id|login.?id/.test(info);});"
                + "if(!user){user=inputs.find(e=>['text','email'].includes((e.type||'').toLowerCase()));}"
                + "if(!user)return 'USERNAME_FIELD_NOT_FOUND';"
                + "var descriptor=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');"
                + "if(!descriptor||!descriptor.set)return 'INPUT_SETTER_NOT_FOUND';"
                + "descriptor.set.call(user," + safeUser + ");"
                + "user.dispatchEvent(new Event('input',{bubbles:true}));user.dispatchEvent(new Event('change',{bubbles:true}));user.dispatchEvent(new Event('blur',{bubbles:true}));"
                + "descriptor.set.call(pass," + safePassword + ");"
                + "pass.dispatchEvent(new Event('input',{bubbles:true}));pass.dispatchEvent(new Event('change',{bubbles:true}));pass.dispatchEvent(new Event('blur',{bubbles:true}));"
                + "if(user.value===" + safeUser + "&&pass.value===" + safePassword + ")return 'BOTH_FIELDS_VERIFIED';"
                + "return 'FIELD_VALUE_MISMATCH';"
                + "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "Login autofill verification: " + result);
            if (result != null && result.contains("BOTH_FIELDS_VERIFIED")) {
                credentialsFilled = true;
                password = "";
                showMessage("IRCTC ID aur Password dono fill hue.");
            } else {
                credentialsFilled = false;
                showMessage("IRCTC ID/Password verify nahi hue. Sign In nahi dabaya gaya.");
            }
            scheduleNextAttempt();
        });
    }

    private void clickSignIn() {
        if (!credentialsFilled) {
            showMessage("ID aur Password verify nahi hue. Sign In roka gaya.");
            actionRunning = false;
            return;
        }

        actionRunning = true;
        String js =
                "(function(){"
                + "function visible(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var pass=[...document.querySelectorAll('input[type=password]')].find(visible);"
                + "if(!pass||!pass.value)return 'PASSWORD_NOT_VERIFIED';"
                + "function getLoginScope(p){var node=p;for(var i=0;i<12&&node;i++,node=node.parentElement){var candidates=[...node.querySelectorAll('input:not([type=password]):not([type=hidden])')].filter(visible);if(candidates.length>0)return node;}return null;}"
                + "var scope=getLoginScope(pass);"
                + "if(!scope)return 'LOGIN_CONTAINER_NOT_FOUND';"
                + "var inputs=[...scope.querySelectorAll('input:not([type=password]):not([type=hidden])')].filter(visible);"
                + "var user=inputs.find(e=>{var info=((e.placeholder||'')+' '+(e.getAttribute('aria-label')||'')+' '+(e.name||'')+' '+(e.id||'')).toLowerCase();return /user.?name|username|irctc.?id|login.?id/.test(info);});"
                + "if(!user){user=inputs.find(e=>['text','email'].includes((e.type||'').toLowerCase()));}"
                + "if(!user||!user.value)return 'USERNAME_NOT_VERIFIED';"
                + "var buttons=[...scope.querySelectorAll('button,input[type=submit],[role=button],a')].filter(visible);"
                + "var sign=buttons.find(e=>{var t=(e.innerText||e.textContent||e.value||'').replace(/\\s+/g,' ').trim().toLowerCase();return t==='sign in';});"
                + "if(!sign)return 'SIGN_IN_BUTTON_NOT_FOUND';"
                + "if(sign.disabled)return 'SIGN_IN_DISABLED';"
                + "sign.click();"
                + "return 'SIGN_IN_CLICKED';"
                + "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "Sign In result: " + result);
            if (result != null && result.contains("SIGN_IN_CLICKED")) {
                signInClicked = true;
                actionRunning = false;
                startLoginMonitor();
            } else {
                actionRunning = false;
                showMessage("Sign In click nahi hua: " + (result == null ? "No response" : result));
                scheduleNextAttempt();
            }
        });
    }

    private void startLoginMonitor() {
        if (webView == null || isFinishing()) return;
        if (loginMonitor != null) loginMonitor.stop();

        loginMonitor = new IrctcLoginMonitor(
                webView,
                new IrctcLoginMonitor.Listener() {
                    @Override
                    public void onLoginSuccess() {
                        Log.d(TAG, "IRCTC LOGIN SUCCESS");
                        showMessage("IRCTC Login successful.");
                        startJourneyAutomation();
                    }

                    @Override
                    public void onManualVerificationRequired() { }

                    @Override
                    public void onLoginFailed(String message) {
                        Log.e(TAG, message);
                        showMessage(message);
                    }

                    @Override
                    public void onTimeout() {
                        showMessage("Login confirm nahi hua. IRCTC screen manually check karein.");
                    }
                }
        );
        loginMonitor.start();
    }

    private void startJourneyAutomation() {
        Log.d(TAG, "Journey automation requested.");
        if (journeyStarted) return;
        if (webView == null) { showMessage("WebView nahi mila."); return; }
        if (savedJourney == null) { showMessage("Saved Journey details nahi mili."); return; }

        String from = savedJourney.optString("from", "").trim();
        String to = savedJourney.optString("to", "").trim();
        String trainNumber = savedJourney.optString("trainNumber", "").trim();

        if (from.isEmpty() || to.isEmpty()) { showMessage("From ya To station details khali hain."); return; }
        if (trainNumber.isEmpty()) { showMessage("Saved Train Number nahi mila."); return; }

        journeyStarted = true;

        journeyAutomation = new IrctcJourneyAutomation(
                webView,
                savedJourney,
                new IrctcJourneyAutomation.Listener() {
                    @Override
                    public void onJourneyCompleted() {
                        Log.d(TAG, "Journey automation completed.");
                        showMessage("Train list aa gayi. Ab train select ho rahi hai...");
                        startTrainSelectionAutomation();
                    }

                    @Override
                    public void onJourneyError(String message) {
                        Log.e(TAG, "Journey automation error: " + message);
                        showMessage("Journey error: " + message);
                    }
                }
        );
        journeyAutomation.start();
    }

    private void startTrainSelectionAutomation() {
        if (webView == null || savedJourney == null) return;
        if (trainSelectionAutomation != null) trainSelectionAutomation.stop();

        trainSelectionAutomation = new IrctcTrainSelectionAutomation(
                webView,
                savedJourney,
                new IrctcTrainSelectionAutomation.Listener() {
                    @Override
                    public void onTrainBooked() {
                        Log.d(TAG, "Book Now click ho gaya.");
                        showMessage("Book Now click ho gaya. Passenger details aur payment manually karein.");
                    }

                    @Override
                    public void onTrainNotFound(String tn) {
                        showMessage("Train " + tn + " list mein nahi mili.");
                    }

                    @Override
                    public void onTrainError(String message) {
                        Log.e(TAG, "Train selection error: " + message);
                        showMessage("Train error: " + message);
                    }
                }
        );
        trainSelectionAutomation.start();
    }

    private void showMessage(String message) {
        if (isFinishing()) return;
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
        if (loginMonitor != null) { loginMonitor.stop(); loginMonitor = null; }
        if (journeyAutomation != null) { journeyAutomation.stop(); journeyAutomation = null; }
        if (trainSelectionAutomation != null) { trainSelectionAutomation.stop(); trainSelectionAutomation = null; }
        userId = "";
        password = "";
        if (webView != null) {
            webView.stopLoading();
            webView.removeJavascriptInterface("AndroidBridge");
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
