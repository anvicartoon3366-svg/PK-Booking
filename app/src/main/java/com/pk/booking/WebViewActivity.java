package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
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

    private static final long RETRY_DELAY = 1500L;
    private static final int MAX_ATTEMPTS = 80;

    private WebView webView;

    private IrctcLoginMonitor loginMonitor;
    private IrctcJourneyAutomation journeyAutomation;

    private JSONObject savedJourney;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private boolean pageLoaded = false;
    private boolean englishDone = false;
    private boolean profileDone = false;
    private boolean loginPopupReady = false;
    private boolean credentialsFilled = false;
    private boolean signInClicked = false;
    private boolean actionRunning = false;
    private boolean journeyStarted = false;

    private int attempts = 0;

    /*
     * AndroidBridge:
     * JavaScript se native WebView tap aur keyboard events.
     *
     * Is bridge ko sirf trusted IRCTC WebView ke liye use karein.
     */

    private final class AndroidBridge {

        @JavascriptInterface
        public void nativeTap(
                final float cssX,
                final float cssY
        ) {
            runOnUiThread(() -> {

                if (webView == null || isFinishing()) {
                    return;
                }

                float scale = webView.getScale();

                final float x = cssX * scale;
                final float y = cssY * scale;

                long downTime = SystemClock.uptimeMillis();

                MotionEvent down = MotionEvent.obtain(
                        downTime,
                        downTime,
                        MotionEvent.ACTION_DOWN,
                        x,
                        y,
                        0
                );

                MotionEvent up = MotionEvent.obtain(
                        downTime,
                        downTime + 70,
                        MotionEvent.ACTION_UP,
                        x,
                        y,
                        0
                );

                webView.dispatchTouchEvent(down);
                webView.dispatchTouchEvent(up);

                down.recycle();
                up.recycle();

                Log.d(
                        TAG,
                        "Native tap dispatched: " + x + "," + y
                );
            });
        }

        @JavascriptInterface
        public void typeText(final String value) {

            runOnUiThread(() -> {

                if (webView == null ||
                        isFinishing() ||
                        value == null) {
                    return;
                }

                webView.requestFocus();

                KeyEvent[] events =
                        KeyCharacterMap
                                .load(KeyCharacterMap.VIRTUAL_KEYBOARD)
                                .getEvents(value.toCharArray());

                if (events == null) {
                    Log.e(TAG, "Keyboard events unavailable.");
                    return;
                }

                for (KeyEvent event : events) {
                    webView.dispatchKeyEvent(event);
                }

                Log.d(TAG, "Native typing events dispatched.");
            });
        }
    }

    private final Runnable loginWatcher = new Runnable() {

        @Override
        public void run() {

            if (isFinishing() ||
                    webView == null ||
                    signInClicked ||
                    actionRunning) {
                return;
            }

            if (attempts >= MAX_ATTEMPTS) {

                showMessage(
                        "Login process ruk gaya. " +
                        "IRCTC screen manually check karein."
                );

                return;
            }

            attempts++;

            if (!englishDone) {

                clickEnglishOrContinue();

            } else if (!profileDone) {

                clickProfileIcon();

            } else if (!loginPopupReady) {

                checkLoginPopup();

            } else if (!credentialsFilled) {

                fillLoginDetails();

            } else {

                clickSignIn();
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

        try {

            String journeyJson =
                    getIntent().getStringExtra("journey");

            if (journeyJson != null &&
                    !journeyJson.trim().isEmpty()) {

                savedJourney =
                        new JSONObject(journeyJson);
            }

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Journey data read failed",
                    e
            );

            showMessage(
                    "Saved Journey data read nahi hua."
            );
        }

        webView = new WebView(this);

        setContentView(webView);

        WebSettings settings =
                webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);

        CookieManager cookies =
                CookieManager.getInstance();

        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebChromeClient(
                new WebChromeClient()
        );

        webView.addJavascriptInterface(
                new AndroidBridge(),
                "AndroidBridge"
        );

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

                    pageLoaded = true;

                    if (!signInClicked) {

                        handler.removeCallbacks(loginWatcher);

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

            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            int index = getIntent().getIntExtra(
                    "selected_account_index",
                    -1
            );

            List<JSONObject> accounts =
                    store.getAccounts();

            if (index < 0 ||
                    index >= accounts.size()) {

                showMessage(
                        "Saved IRCTC account nahi mila."
                );

                finish();

                return false;
            }

            JSONObject account =
                    accounts.get(index);

            userId = account.optString(
                    "userId",
                    ""
            ).trim();

            password = store.getPassword(index);

            if (userId.isEmpty() ||
                    password == null ||
                    password.isEmpty()) {

                showMessage(
                        "IRCTC ID ya Password khali hai."
                );

                finish();

                return false;
            }

            return true;

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Secure account loading failed",
                    e
            );

            showMessage(
                    "Secure IRCTC account load nahi hua."
            );

            finish();

            return false;
        }
    }

    private void scheduleNextAttempt() {

        actionRunning = false;

        if (!isFinishing() &&
                webView != null &&
                !signInClicked) {

            handler.removeCallbacks(loginWatcher);

            handler.postDelayed(
                    loginWatcher,
                    RETRY_DELAY
            );
        }
    }

    private void runJavaScript(
            String js,
            android.webkit.ValueCallback<String> callback
    ) {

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
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "var items=[...document.querySelectorAll("
                + "'button,a,[role=button],span')];"
                + "var english=items.find(e=>visible(e)&&"
                + "(e.innerText||e.textContent||'')"
                + ".trim().toLowerCase()==='english');"
                + "if(english){"
                + "english.click();"
                + "return 'ENGLISH_CLICKED';"
                + "}"
                + "var body=(document.body.innerText||'').toLowerCase();"
                + "if(body.includes('irctc')||"
                + "document.getElementById('origin'))"
                + "return 'ALREADY_ENGLISH';"
                + "return 'WAIT';"
                + "})();";

        runJavaScript(js, result -> {

            Log.d(TAG, "English: " + result);

            if (result != null &&
                    (result.contains("ENGLISH_CLICKED") ||
                     result.contains("ALREADY_ENGLISH"))) {

                englishDone = true;
            }

            scheduleNextAttempt();
        });
    }

    private void clickProfileIcon() {

        actionRunning = true;

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "if([...document.querySelectorAll("
                + "'input[type=password]')].some(visible))"
                + "return 'LOGIN_ALREADY_VISIBLE';"
                + "var all=[...document.querySelectorAll("
                + "'button,a,[role=button]')].filter(visible);"
                + "var named=all.find(e=>{"
                + "var t=((e.getAttribute('aria-label')||'')+' '+"
                + "(e.getAttribute('title')||'')+' '+"
                + "(e.className||'')+' '+(e.innerHTML||''))"
                + ".toLowerCase();"
                + "return /profile|account|user|person|pi-user|fa-user/.test(t);"
                + "});"
                + "if(named){"
                + "named.click();"
                + "return 'PROFILE_CLICKED';"
                + "}"
                + "var headers=[...document.querySelectorAll("
                + "'header,nav,.header,.ui-header,.navbar')];"
                + "for(var h of headers){"
                + "var buttons=[...h.querySelectorAll("
                + "'button,a,[role=button]')].filter(visible);"
                + "var icons=buttons.filter(e=>"
                + "!(e.innerText||e.textContent||'').trim()&&"
                + "e.querySelector('svg,i,img'));"
                + "if(icons.length>=2){"
                + "icons[icons.length-1].click();"
                + "return 'PROFILE_CLICKED';"
                + "}"
                + "}"
                + "return 'PROFILE_NOT_FOUND';"
                + "})();";

        runJavaScript(js, result -> {

            Log.d(TAG, "Profile: " + result);

            if (result != null &&
                    (result.contains("PROFILE_CLICKED") ||
                     result.contains("LOGIN_ALREADY_VISIBLE"))) {

                profileDone = true;
            }

            scheduleNextAttempt();
        });
    }

    private void checkLoginPopup() {

        actionRunning = true;

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "var pass=[...document.querySelectorAll("
                + "'input[type=password]')].find(visible);"
                + "if(pass)return 'LOGIN_POPUP_OPEN';"
                + "var items=[...document.querySelectorAll("
                + "'button,a,[role=button],li,span')]"
                + ".filter(visible);"
                + "var login=items.find(e=>{"
                + "var t=(e.innerText||e.textContent||'')"
                + ".trim().toLowerCase();"
                + "return t==='login'||t==='log in'||"
                + "t==='login/register'||t==='login / register';"
                + "});"
                + "if(login){"
                + "login.click();"
                + "return 'LOGIN_MENU_CLICKED';"
                + "}"
                + "return 'LOGIN_POPUP_WAIT';"
                + "})();";

        runJavaScript(js, result -> {

            Log.d(TAG, "Login popup: " + result);

            if (result != null &&
                    (result.contains("LOGIN_POPUP_OPEN") ||
                     result.contains("LOGIN_MENU_CLICKED"))) {

                loginPopupReady = true;
            }

            scheduleNextAttempt();
        });
    }

    private void fillLoginDetails() {

        if (userId == null ||
                userId.trim().isEmpty() ||
                password == null ||
                password.isEmpty()) {

            showMessage(
                    "IRCTC ID ya Password available nahi hai."
            );

            return;
        }

        actionRunning = true;

        final String safeUser =
                JSONObject.quote(userId.trim());

        final String safePassword =
                JSONObject.quote(password);

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "var pass=[...document.querySelectorAll("
                + "'input[type=password]')].find(visible);"
                + "if(!pass)return 'PASSWORD_FIELD_NOT_FOUND';"
                + "function getLoginScope(p){"
                + "var node=p;"
                + "for(var i=0;i<12&&node;i++,node=node.parentElement){"
                + "var candidates=[...node.querySelectorAll("
                + "'input:not([type=password]):not([type=hidden])')]"
                + ".filter(visible);"
                + "if(candidates.length>0)return node;"
                + "}"
                + "return null;"
                + "}"
                + "var scope=getLoginScope(pass);"
                + "if(!scope)return 'LOGIN_CONTAINER_NOT_FOUND';"
                + "var inputs=[...scope.querySelectorAll("
                + "'input:not([type=password]):not([type=hidden])')]"
                + ".filter(visible);"
                + "var user=inputs.find(e=>{"
                + "var info=((e.placeholder||'')+' '+"
                + "(e.getAttribute('aria-label')||'')+' '+"
                + "(e.name||'')+' '+(e.id||'')+' '+"
                + "(e.getAttribute('autocomplete')||''))"
                + ".toLowerCase();"
                + "return /user.?name|username|irctc.?id|login.?id/.test(info);"
                + "});"
                + "if(!user){"
                + "user=inputs.find(e=>"
                + "['text','email'].includes((e.type||'').toLowerCase()));"
                + "}"
                + "if(!user)return 'USERNAME_FIELD_NOT_FOUND';"
                + "var descriptor=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!descriptor||!descriptor.set)"
                + "return 'INPUT_SETTER_NOT_FOUND';"
                + "descriptor.set.call(user," + safeUser + ");"
                + "user.dispatchEvent(new Event('input',{bubbles:true}));"
                + "user.dispatchEvent(new Event('change',{bubbles:true}));"
                + "user.dispatchEvent(new Event('blur',{bubbles:true}));"
                + "descriptor.set.call(pass," + safePassword + ");"
                + "pass.dispatchEvent(new Event('input',{bubbles:true}));"
                + "pass.dispatchEvent(new Event('change',{bubbles:true}));"
                + "pass.dispatchEvent(new Event('blur',{bubbles:true}));"
                + "if(user.value===" + safeUser +
                "&&pass.value===" + safePassword + ")"
                + "return 'BOTH_FIELDS_VERIFIED';"
                + "return 'FIELD_VALUE_MISMATCH';"
                + "})();";

        runJavaScript(js, result -> {

            Log.d(
                    TAG,
                    "Login autofill verification: " + result
            );

            if (result != null &&
                    result.contains("BOTH_FIELDS_VERIFIED")) {

                credentialsFilled = true;

                password = "";

                showMessage(
                        "IRCTC ID aur Password dono fill hue."
                );

            } else {

                credentialsFilled = false;

                showMessage(
                        "IRCTC ID/Password verify nahi hue. " +
                        "Sign In nahi dabaya gaya."
                );
            }

            scheduleNextAttempt();
        });
    }

    private void clickSignIn() {

        if (!credentialsFilled) {

            showMessage(
                    "ID aur Password verify nahi hue. Sign In roka gaya."
            );

            actionRunning = false;

            return;
        }

        actionRunning = true;

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "var pass=[...document.querySelectorAll("
                + "'input[type=password]')].find(visible);"
                + "if(!pass||!pass.value)"
                + "return 'PASSWORD_NOT_VERIFIED';"
                + "function getLoginScope(p){"
                + "var node=p;"
                + "for(var i=0;i<12&&node;i++,node=node.parentElement){"
                + "var candidates=[...node.querySelectorAll("
                + "'input:not([type=password]):not([type=hidden])')]"
                + ".filter(visible);"
                + "if(candidates.length>0)return node;"
                + "}"
                + "return null;"
                + "}"
                + "var scope=getLoginScope(pass);"
                + "if(!scope)return 'LOGIN_CONTAINER_NOT_FOUND';"
                + "var inputs=[...scope.querySelectorAll("
                + "'input:not([type=password]):not([type=hidden])')]"
                + ".filter(visible);"
                + "var user=inputs.find(e=>{"
                + "var info=((e.placeholder||'')+' '+"
                + "(e.getAttribute('aria-label')||'')+' '+"
                + "(e.name||'')+' '+(e.id||''))"
                + ".toLowerCase();"
                + "return /user.?name|username|irctc.?id|login.?id/.test(info);"
                + "});"
                + "if(!user){"
                + "user=inputs.find(e=>"
                + "['text','email'].includes((e.type||'').toLowerCase()));"
                + "}"
                + "if(!user||!user.value)"
                + "return 'USERNAME_NOT_VERIFIED';"
                + "var buttons=[...scope.querySelectorAll("
                + "'button,input[type=submit],[role=button],a')]"
                + ".filter(visible);"
                + "var sign=buttons.find(e=>{"
                + "var t=(e.innerText||e.textContent||e.value||'')"
                + ".replace(/\\s+/g,' ').trim().toLowerCase();"
                + "return t==='sign in';"
                + "});"
                + "if(!sign)return 'SIGN_IN_BUTTON_NOT_FOUND';"
                + "if(sign.disabled)return 'SIGN_IN_DISABLED';"
                + "sign.click();"
                + "return 'SIGN_IN_CLICKED';"
                + "})();";

        runJavaScript(js, result -> {

            Log.d(TAG, "Sign In result: " + result);

            if (result != null &&
                    result.contains("SIGN_IN_CLICKED")) {

                signInClicked = true;

                actionRunning = false;

                startLoginMonitor();

            } else {

                actionRunning = false;

                showMessage(
                        "Sign In click nahi hua: " +
                        (result == null
                                ? "No response"
                                : result)
                );

                scheduleNextAttempt();
            }
        });
    }
        private void startLoginMonitor() {

        if (webView == null || isFinishing()) {
            return;
        }

        if (loginMonitor != null) {
            loginMonitor.stop();
        }

        loginMonitor = new IrctcLoginMonitor(
                webView,
                new IrctcLoginMonitor.Listener() {

                    @Override
                    public void onLoginSuccess() {

                        Log.d(
                                TAG,
                                "IRCTC LOGIN SUCCESS"
                        );

                        showMessage(
                                "IRCTC Login successful."
                        );

                        startJourneyAutomation();
                    }

                    @Override
                    public void onManualVerificationRequired() {

                        // CAPTCHA aur OTP user manually complete karega.
                    }

                    @Override
                    public void onLoginFailed(String message) {

                        Log.e(TAG, message);

                        showMessage(message);
                    }

                    @Override
                    public void onTimeout() {

                        showMessage(
                                "Login confirm nahi hua. " +
                                "IRCTC screen manually check karein."
                        );
                    }
                }
        );

        loginMonitor.start();
    }

    private void startJourneyAutomation() {

        Log.d(
                TAG,
                "Journey automation requested."
        );

        if (journeyStarted) {

            Log.d(
                    TAG,
                    "Journey already started. Ignoring duplicate call."
            );

            return;
        }

        if (webView == null) {

            showMessage("WebView nahi mila.");

            Log.e(TAG, "WebView is null.");

            return;
        }

        if (savedJourney == null) {

            showMessage(
                    "Saved Journey details nahi mili."
            );

            Log.e(TAG, "Saved journey JSON is null.");

            return;
        }

        String from = savedJourney.optString(
                "from",
                ""
        ).trim();

        String to = savedJourney.optString(
                "to",
                ""
        ).trim();

        String trainNumber = savedJourney.optString(
                "trainNumber",
                ""
        ).trim();

        Log.d(TAG, "Saved From: " + from);
        Log.d(TAG, "Saved To: " + to);
        Log.d(TAG, "Saved Train Number: " + trainNumber);

        if (from.isEmpty() || to.isEmpty()) {

            showMessage(
                    "From ya To station details khali hain."
            );

            return;
        }

        if (trainNumber.isEmpty()) {

            showMessage(
                    "Saved Train Number nahi mila."
            );

            return;
        }

        journeyStarted = true;

        Log.d(
                TAG,
                "Starting IrctcJourneyAutomation."
        );

        journeyAutomation =
                new IrctcJourneyAutomation(
                        webView,
                        savedJourney,
                        new IrctcJourneyAutomation.Listener() {

                            @Override
                            public void onJourneyCompleted() {

                                Log.d(
                                        TAG,
                                        "Journey automation completed."
                                );

                                showMessage(
                                        "Book Now tak process complete. " +
                                        "Passenger aur payment manually karein."
                                );
                            }

                            @Override
                            public void onJourneyError(
                                    String message
                            ) {

                                Log.e(
                                        TAG,
                                        "Journey automation error: "
                                                + message
                                );

                                showMessage(
                                        "Journey error: " + message
                                );
                            }
                        }
                );

        journeyAutomation.start();
    }

    private void showMessage(String message) {

        if (isFinishing()) {
            return;
        }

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

        if (loginMonitor != null) {

            loginMonitor.stop();

            loginMonitor = null;
        }

        if (journeyAutomation != null) {

            journeyAutomation.stop();

            journeyAutomation = null;
        }

        userId = "";
        password = "";

        if (webView != null) {

            webView.stopLoading();

            webView.removeJavascriptInterface(
                    "AndroidBridge"
            );

            webView.removeAllViews();

            webView.destroy();

            webView = null;
        }

        super.onDestroy();
    }
}
