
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

    private final Handler handler =
            new Handler(Looper.getMainLooper());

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

            // Password is decrypted only for this WebView session.
            password = store.getPassword(accountIndex);

        } catch (Exception e) {
            userId = "";
            password = "";
            showMessage(
                    "Saved IRCTC account unlock nahi ho paya."
            );
        }
    }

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

                if (url == null ||
                        !url.startsWith("https://www.irctc.co.in/")) {
                    return;
                }

                scheduleAutofill();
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

    private void scheduleAutofill() {

        // IRCTC is a dynamic website. Retry after page rendering.
        handler.postDelayed(
                () -> runAutofill(),
                1200
        );

        handler.postDelayed(
                () -> runAutofill(),
                2800
        );

        handler.postDelayed(
                () -> runAutofill(),
                5000
        );
    }
    private void runAutofill() {

        if (webView == null || journey == null) {
            return;
        }

        try {
            JSONObject data = new JSONObject();

            data.put("userId", userId);
            data.put("password", password);

            data.put("from", journey.optString("from", ""));
            data.put("to", journey.optString("to", ""));
            data.put("date", journey.optString("date", ""));
            data.put("travelClass",
                    journey.optString("travelClass", ""));
            data.put("quota", journey.optString("quota", ""));

            data.put("passengers", passengers);

            String json = data.toString();

            String script =
                    "(function(){"
                    + "var d=" + json + ";"

                    + "function visible(e){"
                    + "return !!(e.offsetWidth || e.offsetHeight || "
                    + "e.getClientRects().length);"
                    + "}"

                    + "function textOf(e){"
                    + "var s=(e.placeholder||'')+' '+"
                    + "(e.getAttribute('aria-label')||'')+' '+"
                    + "(e.name||'')+' '+(e.id||'')+' ';"
                    + "if(e.labels){"
                    + "for(var i=0;i<e.labels.length;i++){"
                    + "s+=' '+e.labels[i].innerText;"
                    + "}}"
                    + "return s.toLowerCase();"
                    + "}"

                    + "function fill(keys,value,type){"
                    + "if(!value)return false;"
                    + "var list=document.querySelectorAll("
                    + "'input,textarea,select');"
                    + "for(var i=0;i<list.length;i++){"
                    + "var e=list[i];"
                    + "if(!visible(e)||e.disabled||e.readOnly)continue;"
                    + "var t=textOf(e);"
                    + "var match=false;"
                    + "for(var k=0;k<keys.length;k++){"
                    + "if(t.indexOf(keys[k])>=0){match=true;break;}"
                    + "}"
                    + "if(!match)continue;"
                    + "if(type==='password'&&e.type!=='password')continue;"
                    + "if(type==='text'&&e.tagName==='SELECT')continue;"
                    + "if(e.tagName==='SELECT'){"
                    + "var opts=e.options;"
                    + "for(var j=0;j<opts.length;j++){"
                    + "if(opts[j].text.toLowerCase().indexOf("
                    + "String(value).toLowerCase())>=0){"
                    + "e.selectedIndex=j;"
                    + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                    + "return true;"
                    + "}}"
                    + "continue;"
                    + "}"
                    + "var setter=Object.getOwnPropertyDescriptor("
                    + "window.HTMLInputElement.prototype,'value');"
                    + "if(e.tagName==='TEXTAREA'){"
                    + "setter=Object.getOwnPropertyDescriptor("
                    + "window.HTMLTextAreaElement.prototype,'value');"
                    + "}"
                    + "if(setter&&setter.set){setter.set.call(e,value);}"
                    + "else{e.value=value;}"
                    + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                    + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                    + "return true;"
                    + "}"
                    + "return false;"
                    + "}"

                    // Login fields: fill only, never press Login.
                    + "if(d.userId){"
                    + "fill(['userid','user id','username','login id'],"
                    + "d.userId,'text');"
                    + "}"
                    + "if(d.password){"
                    + "fill(['password','login password'],"
                    + "d.password,'password');"
                    + "}"

                    // Journey fields: fill matching visible controls.
                    + "fill(['from station','fromstation','journey from'],"
                    + "d.from,'text');"

                    + "fill(['to station','tostation','journey to'],"
                    + "d.to,'text');"

                    + "fill(['journey date','date of journey'],"
                    + "d.date,'text');"

                    + "fill(['travel class','class'],"
                    + "d.travelClass,'select');"

                    + "fill(['quota'],d.quota,'select');"

                    + "return 'PK autofill checked';"
                    + "})();";

            webView.evaluateJavascript(script, null);

            // Clear the in-memory password after the login form
            // has had an opportunity to receive it.
            handler.postDelayed(() -> {
                password = "";
            }, 7000);

        } catch (Exception e) {
            showMessage("Autofill script error.");
        }
    }
    // ==========================================
    // PASSENGER DETAILS AUTOFILL
    // ==========================================

    private void fillPassengerDetails() {

        if (webView == null ||
                passengers == null ||
                passengers.length() == 0) {
            return;
        }

        try {
            JSONObject passenger =
                    passengers.optJSONObject(0);

            if (passenger == null) {
                return;
            }

            String passengerJson =
                    passenger.toString();

            String script =
                    "(function(){"

                    + "var p=" + passengerJson + ";"

                    + "function visible(e){"
                    + "return !!(e.offsetWidth || e.offsetHeight || "
                    + "e.getClientRects().length);"
                    + "}"

                    + "function fill(keys,value){"

                    + "if(!value)return false;"

                    + "var list=document.querySelectorAll("
                    + "'input,textarea,select');"

                    + "for(var i=0;i<list.length;i++){"

                    + "var e=list[i];"

                    + "if(!visible(e)||e.disabled||e.readOnly)"
                    + "continue;"

                    + "var t=(e.placeholder||'')+' '+"
                    + "(e.getAttribute('aria-label')||'')+' '+"
                    + "(e.name||'')+' '+(e.id||'');"

                    + "if(e.labels){"
                    + "for(var j=0;j<e.labels.length;j++){"
                    + "t+=' '+e.labels[j].innerText;"
                    + "}}"

                    + "t=t.toLowerCase();"

                    + "var matched=false;"

                    + "for(var k=0;k<keys.length;k++){"
                    + "if(t.indexOf(keys[k])>=0){"
                    + "matched=true;"
                    + "break;"
                    + "}}"

                    + "if(!matched)continue;"

                    + "if(e.tagName==='SELECT'){"

                    + "for(var x=0;x<e.options.length;x++){"

                    + "if(e.options[x].text.toLowerCase().indexOf("
                    + "String(value).toLowerCase())>=0){"

                    + "e.selectedIndex=x;"

                    + "e.dispatchEvent(new Event("
                    + "'change',{bubbles:true}));"

                    + "return true;"
                    + "}}"

                    + "continue;"
                    + "}"

                    + "var setter=Object.getOwnPropertyDescriptor("
                    + "window.HTMLInputElement.prototype,'value');"

                    + "if(setter&&setter.set){"
                    + "setter.set.call(e,value);"
                    + "}else{"
                    + "e.value=value;"
                    + "}"

                    + "e.dispatchEvent(new Event("
                    + "'input',{bubbles:true}));"

                    + "e.dispatchEvent(new Event("
                    + "'change',{bubbles:true}));"

                    + "return true;"
                    + "}"

                    + "return false;"
                    + "}"

                    // Passenger name
                    + "fill(['passenger name',"
                    + "'name of passenger'],p.name);"

                    // Passenger age
                    + "fill(['passenger age','age'],p.age);"

                    // Gender
                    + "fill(['gender'],p.gender);"

                    // Berth preference
                    + "fill(['berth preference','berth'],p.berth);"

                    // Meal preference
                    + "fill(['meal preference','food preference'],p.meal);"

                    + "return 'Passenger autofill checked';"

                    + "})();";

            webView.evaluateJavascript(script, null);

        } catch (Exception e) {

            showMessage(
                    "Passenger autofill error."
            );
        }
    }


    // ==========================================
    // BACK BUTTON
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
    // ACTIVITY CLOSE / CLEANUP
    // ==========================================

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (webView != null) {

            webView.stopLoading();
            webView.destroy();
            webView = null;
        }

        // Clear decrypted credentials from memory.
        password = "";
        userId = "";

        super.onDestroy();
    }
}
