package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class WebViewActivity extends Activity {

    private static final String PREF_NAME = "PK_BOOKING";
    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private WebView webView;
    private ProgressBar progressBar;

    private JSONObject journey;
    private JSONArray passengers;

    private String userId = "";
    private String password = "";

    private int accountIndex = -1;

    private boolean loginStarted = false;
    private boolean loginFinished = false;
    private boolean journeyFilled = false;

    private int loginAttempts = 0;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private Runnable loginRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_webview);

        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);

        loadSavedData();
        setupWebView();

        webView.loadUrl(IRCTC_URL);
    }

    // ==========================================
    // LOAD SAVED JOURNEY AND ACCOUNT
    // ==========================================

    private void loadSavedData() {

        SharedPreferences prefs =
                getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        try {
            String journeyJson =
                    getIntent().getStringExtra("journey");

            if (journeyJson == null ||
                    journeyJson.trim().isEmpty()) {

                journeyJson =
                        prefs.getString("last_journey", "{}");
            }

            journey = new JSONObject(journeyJson);

            passengers = new JSONArray(
                    prefs.getString("passengers", "[]")
            );

        } catch (Exception e) {
            journey = new JSONObject();
            passengers = new JSONArray();
        }

        accountIndex = getIntent().getIntExtra(
                "selected_account_index",
                getIntent().getIntExtra("account_index", -1)
        );

        loadSelectedAccount();
    }

    private void loadSelectedAccount() {

        if (accountIndex < 0) {
            showMessage("Pehle IRCTC ID select karein.");
            return;
        }

        try {
            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            List<JSONObject> accounts =
                    store.getAccounts();

            if (accountIndex >= accounts.size()) {
                showMessage("IRCTC account nahi mila.");
                return;
            }

            JSONObject account =
                    accounts.get(accountIndex);

            userId = account.optString("userId", "");

            // Decrypt password only for this session.
            password = store.getPassword(accountIndex);

            if (userId.isEmpty() || password == null
                    || password.isEmpty()) {
                showMessage("IRCTC ID ya Password nahi mila.");
                password = "";
            }

        } catch (Exception e) {
            userId = "";
            password = "";
            showMessage("Saved IRCTC account unlock nahi hua.");
        }
    }

    // ==========================================
    // WEBVIEW SETUP
    // ==========================================

    private void setupWebView() {

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onProgressChanged(
                    WebView view, int progress) {

                if (progressBar != null) {
                    progressBar.setProgress(progress);

                    progressBar.setVisibility(
                            progress >= 100
                                    ? ProgressBar.GONE
                                    : ProgressBar.VISIBLE
                    );
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(
                    WebView view, String url) {

                super.onPageFinished(view, url);

                if (!isIrctcUrl(url)) {
                    return;
                }

                scheduleLoginAutomation();
                scheduleJourneyAutofill();
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view, String url) {

                // Keep IRCTC navigation inside this WebView.
                if (isIrctcUrl(url)) {
                    return false;
                }

                // Do not allow credential automation on other domains.
                return true;
            }
        });
    }

    private boolean isIrctcUrl(String url) {
        return url != null &&
                (url.startsWith("https://www.irctc.co.in/")
                || url.startsWith("https://irctc.co.in/"));
    }

    // ==========================================
    // LOGIN AUTOMATION
    // ==========================================

    private void scheduleLoginAutomation() {

        if (loginFinished || loginStarted) {
            return;
        }

        loginStarted = true;
        loginAttempts = 0;

        loginRunnable = new Runnable() {

            @Override
            public void run() {

                if (webView == null || isFinishing()
                        || loginFinished) {
                    return;
                }

                loginAttempts++;

                String safeUser =
                        JSONObject.quote(userId);

                String safePassword =
                        JSONObject.quote(password);

                String script =
                    "(function(){"

                    + "function visible(e){"
                    + "return !!(e.offsetWidth||e.offsetHeight||"
                    + "e.getClientRects().length);"
                    + "}"

                    + "function clickElement(e){"
                    + "if(!e)return false;"
                    + "var target=e.closest('button,a,[role=button]')||e;"
                    + "target.click();return true;"
                    + "}"

                    + "function findText(words){"
                    + "var els=document.querySelectorAll("
                    + "'button,a,[role=button],span,div');"
                    + "for(var i=0;i<els.length;i++){"
                    + "var e=els[i];"
                    + "if(!visible(e))continue;"
                    + "var t=(e.innerText||e.textContent||'')"
                    + ".trim().toLowerCase();"
                    + "if(t.length>35)continue;"
                    + "for(var j=0;j<words.length;j++){"
                    + "if(t===words[j])return e;"
                    + "}"
                    + "}"
                    + "return null;"
                    + "}"

                    + "var state=window.__pkLoginState||"
                    + "(window.__pkLoginState={"
                    + "english:false,login:false,submitted:false});"

                    // STEP 1: English language.
                    + "if(!state.english){"
                    + "var en=findText(['english']);"
                    + "if(en){clickElement(en);state.english=true;"
                    + "return 'ENGLISH_SELECTED';}"
                    + "return 'WAITING_LANGUAGE';"
                    + "}"

                    // STEP 2: Login popup.
                    + "var passwords=document.querySelectorAll("
                    + "'input[type=password]');"

                    + "var passwordField=null;"
                    + "for(var i=0;i<passwords.length;i++){"
                    + "if(visible(passwords[i])){"
                    + "passwordField=passwords[i];break;}"
                    + "}"

                    // If login form is already open, do not click again.
                    + "if(!passwordField&&!state.login){"

                    // Try Login text first.
                    + "var login=findText(['login','sign in']);"

                    // Try accessible profile/login controls.
                    + "if(!login){"
                    + "var controls=document.querySelectorAll("
                    + "[aria-label],[title],[class*='user'],"
                    + "[class*='profile'],button,a');"
                    + "for(var i=0;i<controls.length;i++){"
                    + "var e=controls[i];"
                    + "if(!visible(e))continue;"
                    + "var t=((e.getAttribute('aria-label')||'')+' '+"
                    + "(e.getAttribute('title')||'')+' '+"
                    + "(e.className||'')).toLowerCase();"
                    + "if(t.indexOf('login')>=0||"
                    + "t.indexOf('profile')>=0||"
                    + "t.indexOf('user')>=0){login=e;break;}"
                    + "}"
                    + "}"

                    + "if(login){clickElement(login);"
                    + "state.login=true;return 'LOGIN_OPENED';}"
                    + "return 'WAITING_LOGIN';"
                    + "}"

                    + "state.login=true;"

                    // STEP 3: Find username and password.
                    + "passwordField=null;"
                    + "for(var i=0;i<passwords.length;i++){"
                    + "if(visible(passwords[i])){"
                    + "passwordField=passwords[i];break;}"
                    + "}"
                    + "if(!passwordField)return 'WAITING_PASSWORD';"

                    + "var inputs=document.querySelectorAll('input');"
                    + "var userField=null;"

                    + "for(var i=0;i<inputs.length;i++){"
                    + "var e=inputs[i];"
                    + "if(!visible(e)||e.disabled||e.readOnly"
                    + "||e===passwordField)continue;"
                    + "var t=((e.placeholder||'')+' '+"
                    + "(e.getAttribute('aria-label')||'')+' '+"
                    + "(e.name||'')+' '+(e.id||'')).toLowerCase();"
                    + "if(e.type==='text'||e.type==='email'){"
                    + "if(t.indexOf('user')>=0||"
                    + "t.indexOf('login')>=0||"
                    + "t.indexOf('email')>=0){"
                    + "userField=e;break;}"
                    + "}"
                    + "}"

                    + "if(!userField)return 'WAITING_USERNAME';"

                    + "var u=" + safeUser + ";"
                    + "var p=" + safePassword + ";"

                    + "function setValue(e,v){"
                    + "var proto=e.tagName==='TEXTAREA'?"
                    + "HTMLTextAreaElement.prototype:"
                    + "HTMLInputElement.prototype;"
                    + "var desc=Object.getOwnPropertyDescriptor("
                    + "proto,'value');"
                    + "if(desc&&desc.set)desc.set.call(e,v);"
                    + "else e.value=v;"
                    + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                    + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                    + "}"

                    + "setValue(userField,u);"
                    + "setValue(passwordField,p);"

                    + "if(userField.value!==u||"
                    + "passwordField.value!==p){"
                    + "return 'FILL_FAILED';}"

                    // STEP 4: Stop if a visible CAPTCHA is present.
                    + "var captcha=document.querySelectorAll("
                    + "input[id*='captcha' i],"
                    + "input[name*='captcha' i],"
                    + "img[alt*='captcha' i]);"

                    + "for(var i=0;i<captcha.length;i++){"
                    + "if(visible(captcha[i]))return 'CAPTCHA_REQUIRED';"
                    + "}"

                    // STEP 5: Click Sign In after both fields are filled.
                    + "var buttons=document.querySelectorAll("
                    + "'button,[role=button],input[type=submit]');"

                    + "for(var i=0;i<buttons.length;i++){"
                    + "var b=buttons[i];"
                    + "if(!visible(b)||b.disabled)continue;"
                    + "var bt=(b.innerText||b.value||'')"
                    + ".trim().toLowerCase();"
                    + "if(bt==='sign in'||bt==='sign-in'){"
                    + "state.submitted=true;b.click();"
                    + "return 'SIGN_IN_CLICKED';"
                    + "}"
                    + "}"

                    + "return 'WAITING_SIGN_IN';"
                    + "})();";

                webView.evaluateJavascript(script, result -> {

                    if (result == null) return;

                    if (result.contains("SIGN_IN_CLICKED")) {
                        loginFinished = true;
                        password = "";
                        showMessage("SIGN IN click ho gaya.");
                        return;
                    }

                    if (result.contains("CAPTCHA_REQUIRED")) {
                        loginFinished = true;
                        password = "";
                        showMessage(
                                "CAPTCHA khud bharein aur aage badhein."
                        );
                    }
                });

                if (loginAttempts < 30 && !loginFinished) {
                    handler.postDelayed(this, 1000);
                } else if (loginAttempts >= 30
                        && !loginFinished) {
                    password = "";
                    loginFinished = true;
                    showMessage(
                            "Login form nahi mila. Screenshot bhejein."
                    );
                }
            }
        };

        handler.post(loginRunnable);
    }

    // ==========================================
    // JOURNEY AUTOFILL
    // ==========================================

    private void scheduleJourneyAutofill() {

        handler.postDelayed(
                this::runJourneyAutofill, 2500
        );

        handler.postDelayed(
                this::runJourneyAutofill, 5000
        );
    }

    private void runJourneyAutofill() {

        if (webView == null || journey == null
                || journeyFilled) {
            return;
        }

        try {
            JSONObject data = new JSONObject();

            data.put("from", journey.optString("from", ""));
            data.put("to", journey.optString("to", ""));
            data.put("date", journey.optString("date", ""));
            data.put("travelClass",
                    journey.optString("travelClass", ""));
            data.put("quota", journey.optString("quota", ""));

            String json = data.toString();

            String script =
                "(function(){"
                + "var d=" + json + ";"

                + "function visible(e){"
                + "return !!(e.offsetWidth||e.offsetHeight||"
                + "e.getClientRects().length);}"

                + "function fill(keys,value){"
                + "if(!value)return false;"
                + "var list=document.querySelectorAll("
                + "'input,textarea,select');"
                + "for(var i=0;i<list.length;i++){"
                + "var e=list[i];"
                + "if(!visible(e)||e.disabled||e.readOnly)continue;"
                + "var t=((e.placeholder||'')+' '+"
                + "(e.getAttribute('aria-label')||'')+' '+"
                + "(e.name||'')+' '+(e.id||'')).toLowerCase();"
                + "if(e.labels){"
                + "for(var j=0;j<e.labels.length;j++){"
                + "t+=' '+e.labels[j].innerText.toLowerCase();}}"
                + "var match=false;"
                + "for(var k=0;k<keys.length;k++){"
                + "if(t.indexOf(keys[k])>=0){match=true;break;}}"
                + "if(!match)continue;"
                + "if(e.tagName==='SELECT'){"
                + "for(var j=0;j<e.options.length;j++){"
                + "if(e.options[j].text.toLowerCase().indexOf("
                + "String(value).toLowerCase())>=0){"
                + "e.selectedIndex=j;"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return true;}}"
                + "}else{"
                + "var desc=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(desc&&desc.set)desc.set.call(e,value);"
                + "else e.value=value;"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return true;"
                + "}}return false;}"

                + "var a=fill(['from station','fromstation'],d.from);"
                + "var b=fill(['to station','tostation'],d.to);"
                + "var c=fill(['journey date','date of journey'],d.date);"
                + "var x=fill(['travel class'],d.travelClass);"
                + "var q=fill(['quota'],d.quota);"

                + "return (a||b||c||x||q)?'JOURNEY_CHECKED':'NO_FIELDS';"
                + "})();";

            webView.evaluateJavascript(script, result -> {
                if (result != null &&
                        result.contains("JOURNEY_CHECKED")) {
                    journeyFilled = true;
                }
            });

        } catch (Exception e) {
            showMessage("Journey autofill error.");
        }
    }

    // ==========================================
    // MESSAGE
    // ==========================================

    private void showMessage(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // ==========================================
    // BACK BUTTON
    // ==========================================

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }

        password = "";
        userId = "";

        super.onDestroy();
    }
}

