package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_WEBVIEW";
    private static final long RETRY_DELAY = 1500L;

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
    private boolean langResetDone = false;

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

        try {
            setContentView(R.layout.activity_webview);

            webView = findViewById(R.id.webView);
            if (webView == null) {
                showMessage("WebView layout mein nahi mila");
                finish();
                return;
            }

            webView.getSettings().setJavaScriptEnabled(true);
            webView.getSettings().setDomStorageEnabled(true);
            webView.getSettings().setDatabaseEnabled(true);
            webView.getSettings().setLoadWithOverviewMode(true);
            webView.getSettings().setUseWideViewPort(true);
            webView.getSettings().setSupportZoom(true);
            webView.getSettings().setBuiltInZoomControls(true);
            webView.getSettings().setDisplayZoomControls(false);
            webView.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);

            webView.setWebViewClient(new android.webkit.WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView view, android.webkit.WebResourceRequest request) {
                    return false;
                }
                @Override
                public boolean shouldOverrideUrlLoading(WebView view, String url) {
                    return false;
                }
            });

            loadSecureAccount();

            if (!validateCredentials()) return;

            webView.loadUrl("https://www.irctc.co.in/nget/train-search");
            handler.post(loginWatcher);

        } catch (Exception e) {
            Log.e(TAG, "onCreate crash", e);
            showMessage("Error: " + e.getMessage());
            finish();
        }
    }

    private void loadSecureAccount() {
        Intent intent = getIntent();
        if (intent == null) return;

        String journeyJson = intent.getStringExtra("journey");
        if (journeyJson != null && !journeyJson.trim().isEmpty()) {
            try {
                savedJourney = new JSONObject(journeyJson);
            } catch (Exception e) {
                savedJourney = null;
            }
        }

        int index = intent.getIntExtra("selected_account_index", -1);
        if (index < 0) {
            showMessage("Account index nahi mila: " + index);
            return;
        }

        try {
            IrctcAccountStore store = new IrctcAccountStore(this);
            List<JSONObject> accounts = store.getAccounts();

            if (index >= accounts.size()) {
                showMessage("Account index out of range: " + index + " / " + accounts.size());
                return;
            }

            JSONObject account = accounts.get(index);

            userId = account.optString("userId", "").trim();
            if (userId.isEmpty()) {
                userId = account.optString("accountName", "").trim();
            }

            password = store.getPassword(index);

        } catch (Exception e) {
            Log.e(TAG, "Account load failed", e);
            showMessage("Account decrypt fail: " + e.getMessage());
            userId = "";
            password = "";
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
        if (webView == null || isFinishing()) { actionRunning = false; return; }
        webView.evaluateJavascript(js, callback);
    }

    private void clickEnglishOrContinue() {
        actionRunning = true;

        String js =
                "(function(){"
                + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"

                // Sabse chhota exact 'English' element dhoondho (modal button)
                + "var els=[...document.querySelectorAll('button,a,[role=button],span,div,label,li,p,input[type=button],input[type=submit]')].filter(vis);"
                + "var engs=els.filter(e=>{"
                + "var t=(e.innerText||e.textContent||e.value||'').trim().toLowerCase();"
                + "return t==='english';"
                + "});"

                + "if(engs.length>0){"
                + "engs.sort((a,b)=>{"
                + "var ra=a.getBoundingClientRect(), rb=b.getBoundingClientRect();"
                + "return (ra.width*ra.height)-(rb.width*rb.height);"
                + "});"
                + "var eng=engs[0];"
                + "var r=eng.getBoundingClientRect();"
                + "return 'ENG_COORDS:'+Math.round(r.left+r.width/2)+','+Math.round(r.top+r.height/2);"
                + "}"

                // Modal abhi khula hai to wait
                + "var body=document.body.innerText||'';"
                + "if(/preferred language|पसंदीदा भाषा/i.test(body))return 'LANG_MODAL_WAIT';"

                // Hindi page detect
                + "if(body.includes('ट्रेन खोजें')||body.includes('श्रेणी')||body.includes('सामान्य'))return 'HINDI_PAGE';"

                // Confirm English page
                + "var lower=body.toLowerCase();"
                + "if((lower.includes('search trains')||lower.includes('book ticket')||lower.includes('pnr status'))&&!body.includes('ट्रेन')){"
                + "return 'ALREADY_ENGLISH';"
                + "}"

                + "return 'WAIT';"
                + "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "English: " + result);

            if (result != null && result.contains("ENG_COORDS:")) {
                try {
                    String raw = result.replace("\"", "").trim();
                    int idx = raw.indexOf("ENG_COORDS:");
                    String coords = raw.substring(idx + 11).trim();
                    String[] parts = coords.split(",");
                    float cx = Float.parseFloat(parts[0].trim());
                    float cy = Float.parseFloat(parts[1].trim());

                    // Native touch se English button dabao (trusted event)
                    nativeTap(cx, cy);

                    // Backup ke liye JS click bhi bhejo
                    String backupJs = "(function(){"
                            + "var els=[...document.querySelectorAll('button,a,[role=button],span,div,label,li,p')].filter(e=>{var r=e.getBoundingClientRect();return r.width>0&&r.height>0;});"
                            + "var eng=els.find(e=>(e.innerText||e.textContent||'').trim().toLowerCase()==='english');"
                            + "if(eng){var opts={bubbles:true,cancelable:true,view:window};"
                            + "eng.dispatchEvent(new PointerEvent('pointerdown',opts));"
                            + "eng.dispatchEvent(new MouseEvent('mousedown',opts));"
                            + "eng.dispatchEvent(new PointerEvent('pointerup',opts));"
                            + "eng.dispatchEvent(new MouseEvent('mouseup',opts));"
                            + "eng.click();"
                            + "}"
                            + "})();";
                    runJavaScript(backupJs, null);

                    // 1.5s baad check karenge ki modal band hua ya nahi
                    handler.postDelayed(() -> scheduleNextAttempt(), 1500L);
                    return;

                } catch (Exception e) {
                    Log.e(TAG, "ENG_COORDS parse failed", e);
                }
            }

            if (result != null && result.contains("ALREADY_ENGLISH")) {
                englishDone = true;
            } else if (result != null && result.contains("HINDI_PAGE")) {
                if (!langResetDone) {
                    langResetDone = true;
                    try {
                        CookieManager.getInstance().removeAllCookies(null);
                        CookieManager.getInstance().flush();
                        WebStorage.getInstance().deleteAllData();
                        webView.clearCache(true);
                    } catch (Exception ignored) {}
                    webView.loadUrl("https://www.irctc.co.in/nget/train-search");
                }
            }

            scheduleNextAttempt();
        });
    }

    private void nativeTap(float cssX, float cssY) {
        if (webView == null || isFinishing()) return;

        float density = webView.getResources().getDisplayMetrics().density;
        float scale = webView.getScale();
        if (scale <= 0) scale = 1f;

        float x = cssX * density * scale;
        float y = cssY * density * scale;

        long downTime = android.os.SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0);
        webView.dispatchTouchEvent(down);
        down.recycle();

        handler.postDelayed(() -> {
            if (webView == null || isFinishing()) return;
            long upTime = android.os.SystemClock.uptimeMillis();
            MotionEvent up = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, x, y, 0);
            webView.dispatchTouchEvent(up);
            up.recycle();
        }, 80L);
    }

    private void clickProfileIcon() {
        actionRunning = true;
        String js = "(function(){"
                + "function visible(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "if([...document.querySelectorAll('input[type=password]')].some(visible))return 'LOGIN_ALREADY_VISIBLE';"
                + "var all=[...document.querySelectorAll('button,a,[role=button]')].filter(visible);"
                + "var named=all.find(e=>{var t=((e.getAttribute('aria-label')||'')+' '+(e.getAttribute('title')||'')+' '+(e.className||'')+' '+(e.innerHTML||'')).toLowerCase();return /profile|account|user|person|pi-user|fa-user/.test(t);});"
                + "if(named){named.click();return 'PROFILE_CLICKED';}"
                + "var headers=[...document.querySelectorAll('header,nav,.header,.ui-header,.navbar')];"
                + "for(var h of headers){var buttons=[...h.querySelectorAll('button,a,[role=button]')].filter(visible);var icons=buttons.filter(e=>!(e.innerText||e.textContent||'').trim()&&e.querySelector('svg,i,img'));if(icons.length>=2){icons[icons.length-1].click();return 'PROFILE_CLICKED';}}"
                // Fallback: top-rightmost clickable icon (person icon)
                + "var top=[...document.querySelectorAll('button,a,[role=button],span,div,svg,img,i')].filter(visible).filter(e=>{var r=e.getBoundingClientRect();return r.top>=0&&r.top<260&&r.left>window.innerWidth*0.70&&r.width>10&&r.width<120&&r.height>10&&r.height<120;});"
                + "var clickable=top.filter(e=>e.tagName==='BUTTON'||e.tagName==='A'||e.getAttribute('role')==='button'||e.querySelector('svg,i,img')||['SVG','IMG','I'].includes(e.tagName));"
                + "clickable.sort((a,b)=>b.getBoundingClientRect().right-a.getBoundingClientRect().right);"
                + "if(clickable.length>0){var tgt=clickable[0];var btn=tgt.closest('button,a,[role=button]')||tgt;btn.click();return 'PROFILE_CLICKED_POS';}"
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
        String js = "(function(){"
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
        String js = "(function(){"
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
        if (!credentialsFilled) { showMessage("ID aur Password verify nahi hue. Sign In roka gaya."); actionRunning = false; return; }
        actionRunning = true;
        String js = "(function(){"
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
        loginMonitor = new IrctcLoginMonitor(webView, new IrctcLoginMonitor.Listener() {
            @Override public void onLoginSuccess() { Log.d(TAG, "IRCTC LOGIN SUCCESS"); showMessage("IRCTC Login successful."); startJourneyAutomation(); }
            @Override public void onManualVerificationRequired() { }
            @Override public void onLoginFailed(String message) { Log.e(TAG, message); showMessage(message); }
            @Override public void onTimeout() { showMessage("Login confirm nahi hua. IRCTC screen manually check karein."); }
        });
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
        journeyAutomation = new IrctcJourneyAutomation(webView, savedJourney, new IrctcJourneyAutomation.Listener() {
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
        });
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
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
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
