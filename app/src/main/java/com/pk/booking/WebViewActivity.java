package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.List;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";

    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private static final int RETRY_DELAY = 1500;
    private static final int MAX_ATTEMPTS = 120;

    private WebView webView;
    private Button copyDiagnosticButton;
    private String diagnosticOutput = "";

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private String fromStation = "";
    private String toStation = "";
    private String journeyDate = "";

    private boolean englishClicked = false;
    private boolean profileClicked = false;
    private boolean loginMenuClicked = false;
    private boolean loginFilled = false;
    private boolean signInClicked = false;
    private boolean watcherStarted = false;

    private boolean inspectionStarted = false;

    private int attempts = 0;

    private final Runnable loginWatcher = new Runnable() {

        @Override
        public void run() {

            if (webView == null || isFinishing()) {
                return;
            }

            if (signInClicked) {
                return;
            }

            if (attempts >= MAX_ATTEMPTS) {

                showMessage(
                        "Login process poora nahi hua. IRCTC page check karein."
                );

                return;
            }

            attempts++;

            if (!englishClicked) {
                clickEnglish();
                return;
            }

            if (!profileClicked) {
                clickProfileIcon();
                return;
            }

            if (!loginMenuClicked) {
                clickLoginMenu();
                return;
            }

            if (!loginFilled) {
                fillLoginDetails();
                return;
            }

            if (!signInClicked) {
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

        fromStation =
                getIntent().getStringExtra("from_station");

        toStation =
                getIntent().getStringExtra("to_station");

        journeyDate =
                getIntent().getStringExtra("journey_date");

        if (fromStation == null) fromStation = "";
        if (toStation == null) toStation = "";
        if (journeyDate == null) journeyDate = "";

        Log.d(TAG, "FROM STATION: " + fromStation);
        Log.d(TAG, "TO STATION: " + toStation);
        Log.d(TAG, "JOURNEY DATE: " + journeyDate);

        webView = new WebView(this);

        // WebView poori screen par rahega.
        // Diagnostic button sirf overlay hoga.
        FrameLayout root = new FrameLayout(this);

        root.addView(
                webView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        copyDiagnosticButton = new Button(this);
        copyDiagnosticButton.setText("COPY DIAGNOSTIC");
        copyDiagnosticButton.setTextSize(11);
        copyDiagnosticButton.setAllCaps(false);
        copyDiagnosticButton.setEnabled(false);

        FrameLayout.LayoutParams buttonParams =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.TOP | Gravity.END
                );

        buttonParams.setMargins(0, 12, 12, 0);

        root.addView(copyDiagnosticButton, buttonParams);

        setContentView(root);

        copyDiagnosticButton.setOnClickListener(v -> {

            if (diagnosticOutput == null ||
                    diagnosticOutput.trim().isEmpty()) {

                showMessage("Diagnostic data abhi available nahi hai.");
                return;
            }

            ClipboardManager clipboard =
                    (ClipboardManager) getSystemService(
                            Context.CLIPBOARD_SERVICE
                    );

            if (clipboard != null) {

                ClipData clip = ClipData.newPlainText(
                        "PK Booking Diagnostic",
                        diagnosticOutput
                );

                clipboard.setPrimaryClip(clip);

                showMessage(
                        "Diagnostic copy ho gaya. Chat mein paste karein."
                );
            }
        });

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);

        CookieManager cookieManager =
                CookieManager.getInstance();

        cookieManager.setAcceptCookie(true);

        if (android.os.Build.VERSION.SDK_INT >=
                android.os.Build.VERSION_CODES.LOLLIPOP) {

            cookieManager.setAcceptThirdPartyCookies(
                    webView, true
            );
        }

        webView.setWebChromeClient(new WebChromeClient());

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

                    if (!watcherStarted) {

                        watcherStarted = true;

                        handler.postDelayed(
                                loginWatcher,
                                2500
                        );
                    }
                }
            }
        });

        webView.loadUrl(IRCTC_URL);
    }

    // LOAD SAVED SECURE ACCOUNT
    private boolean loadSelectedAccount() {

        try {

            IrctcAccountStore accountStore =
                    new IrctcAccountStore(this);

            int accountIndex =
                    getIntent().getIntExtra(
                            "selected_account_index",
                            -1
                    );

            List<JSONObject> accounts =
                    accountStore.getAccounts();

            if (accountIndex < 0 ||
                    accountIndex >= accounts.size()) {

                showMessage(
                        "Saved IRCTC account nahi mila."
                );

                finish();
                return false;
            }

            JSONObject account =
                    accounts.get(accountIndex);

            userId = account.optString("userId", "");

            password =
                    accountStore.getPassword(accountIndex);

            if (userId.trim().isEmpty() ||
                    password.isEmpty()) {

                showMessage(
                        "IRCTC ID ya Password khali hai."
                );

                finish();
                return false;
            }

            return true;

        } catch (Exception e) {

            Log.e(TAG, "Account loading failed", e);

            showMessage(
                    "Secure account load nahi hua."
            );

            finish();
            return false;
        }
    }

    // NEXT LOGIN ATTEMPT
    private void scheduleNextAttempt() {

        if (webView != null &&
                !isFinishing() &&
                !signInClicked) {

            handler.postDelayed(
                    loginWatcher,
                    RETRY_DELAY
            );
        }
    }

    // STEP 1: ENGLISH
    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span');" +
                " for(var e of els) {" +
                "  var t=(e.innerText||e.textContent||'')" +
                "   .trim().toLowerCase();" +
                "  if(t==='english') {" +
                "   e.click();" +
                "   return 'CLICKED';" +
                "  }" +
                " }" +
                " return 'NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "English: " + value);

            if (value != null &&
                    value.contains("CLICKED")) {

                englishClicked = true;
            }

            scheduleNextAttempt();
        });
    }
        // STEP 2: PROFILE ICON
    private void clickProfileIcon() {

        String js =
                "(function() {" +
                " function visible(e) {" +
                "  var r=e.getBoundingClientRect();" +
                "  var s=getComputedStyle(e);" +
                "  return r.width>0 && r.height>0 &&" +
                "   s.display!=='none' &&" +
                "   s.visibility!=='hidden';" +
                " }" +
                " var els=Array.from(document.querySelectorAll(" +
                " 'button,a,[role=button]'));" +
                " var named=[];" +
                " for(var e of els) {" +
                "  if(!visible(e)) continue;" +
                "  var t=(" +
                "   (e.innerText||e.textContent||'')+' '+ " +
                "   (e.getAttribute('aria-label')||'')+' '+ " +
                "   (e.getAttribute('title')||'')+' '+ " +
                "   (e.className||'')" +
                "  ).toString().toLowerCase();" +
                "  if(t.includes('profile') ||" +
                "     t.includes('account') ||" +
                "     t.includes('user')) {" +
                "   named.push(e);" +
                "  }" +
                " }" +
                " if(named.length>0) {" +
                "  named[0].click();" +
                "  return 'PROFILE_CLICKED';" +
                " }" +
                " var top=[];" +
                " for(var e of els) {" +
                "  if(!visible(e)) continue;" +
                "  var r=e.getBoundingClientRect();" +
                "  var t=(" +
                "   (e.innerText||e.textContent||'')+' '+ " +
                "   (e.getAttribute('aria-label')||'')+' '+ " +
                "   (e.getAttribute('title')||'')" +
                "  ).toLowerCase();" +
                "  if(r.top<250 &&" +
                "     r.right>innerWidth*0.65 &&" +
                "     !t.includes('notification') &&" +
                "     !t.includes('bell')) {" +
                "   top.push(e);" +
                "  }" +
                " }" +
                " if(top.length>0) {" +
                "  top.sort(function(a,b) {" +
                "   return b.getBoundingClientRect().right -" +
                "          a.getBoundingClientRect().right;" +
                "  });" +
                "  top[0].click();" +
                "  return 'PROFILE_FALLBACK_CLICKED';" +
                " }" +
                " return 'PROFILE_NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Profile: " + value);

            if (value != null &&
                    (value.contains("PROFILE_CLICKED") ||
                     value.contains("PROFILE_FALLBACK_CLICKED"))) {

                profileClicked = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 3: LOGIN MENU
    private void clickLoginMenu() {

        String js =
                "(function() {" +
                " function visible(e) {" +
                "  var r=e.getBoundingClientRect();" +
                "  var s=getComputedStyle(e);" +
                "  return r.width>0 && r.height>0 &&" +
                "   s.display!=='none' &&" +
                "   s.visibility!=='hidden';" +
                " }" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],li,span');" +
                " for(var e of els) {" +
                "  if(!visible(e)) continue;" +
                "  var t=(e.innerText||e.textContent||'')" +
                "   .trim().toLowerCase();" +
                "  if(t==='login' ||" +
                "     t==='log in' ||" +
                "     t==='login/register' ||" +
                "     t==='login / register') {" +
                "   e.click();" +
                "   return 'LOGIN_MENU_CLICKED';" +
                "  }" +
                " }" +
                " return 'LOGIN_MENU_NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Login menu: " + value);

            if (value != null &&
                    value.contains("LOGIN_MENU_CLICKED")) {

                loginMenuClicked = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 4: FILL ID AND PASSWORD
    private void fillLoginDetails() {

        if (userId.isEmpty() || password.isEmpty()) {
            return;
        }

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function() {" +
                " function visible(e) {" +
                "  var r=e.getBoundingClientRect();" +
                "  var s=getComputedStyle(e);" +
                "  return r.width>0 && r.height>0 &&" +
                "   s.display!=='none' &&" +
                "   s.visibility!=='hidden';" +
                " }" +
                " var inputs=Array.from(" +
                "  document.querySelectorAll('input')" +
                " ).filter(visible);" +
                " var pass=null;" +
                " for(var e of inputs) {" +
                "  if((e.type||'').toLowerCase()==='password') {" +
                "   pass=e;" +
                "   break;" +
                "  }" +
                " }" +
                " if(!pass) return 'PASSWORD_NOT_FOUND';" +
                " var container=pass.closest('form');" +
                " if(!container) {" +
                "  container=pass.parentElement;" +
                "  for(var i=0;i<6 && container;i++) {" +
                "   if(container.querySelector(" +
                "       'input[type=password]')) break;" +
                "   container=container.parentElement;" +
                "  }" +
                " }" +
                " if(!container) return 'FORM_NOT_FOUND';" +
                " var candidates=Array.from(" +
                "  container.querySelectorAll('input')" +
                " ).filter(visible);" +
                " var user=null;" +
                " for(var e of candidates) {" +
                "  if(e===pass) continue;" +
                "  var type=(e.type||'').toLowerCase();" +
                "  var info=(" +
                "   (e.name||'')+' '+(e.id||'')+' '+ " +
                "   (e.placeholder||'')+' '+ " +
                "   (e.getAttribute('aria-label')||'')" +
                "  ).toLowerCase();" +
                "  if((type==='text' || type==='email') &&" +
                "     (info.includes('user') ||" +
                "      info.includes('login') ||" +
                "      info.includes('email'))) {" +
                "   user=e;" +
                "   break;" +
                "  }" +
                " }" +
                " if(!user) {" +
                "  for(var e of candidates) {" +
                "   var type=(e.type||'').toLowerCase();" +
                "   if(e!==pass &&" +
                "      (type==='text' || type==='email')) {" +
                "    user=e;" +
                "    break;" +
                "   }" +
                "  }" +
                " }" +
                " if(!user) return 'USER_NOT_FOUND';" +
                " function setValue(e,v) {" +
                "  var setter=Object.getOwnPropertyDescriptor(" +
                "   HTMLInputElement.prototype,'value').set;" +
                "  setter.call(e,v);" +
                "  e.dispatchEvent(new Event(" +
                "   'input',{bubbles:true}));" +
                "  e.dispatchEvent(new Event(" +
                "   'change',{bubbles:true}));" +
                "  e.dispatchEvent(new Event(" +
                "   'blur',{bubbles:true}));" +
                " }" +
                " setValue(user," + safeUser + ");" +
                " setValue(pass," + safePassword + ");" +
                " return 'LOGIN_FILLED';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Autofill: " + value);

            if (value != null &&
                    value.contains("LOGIN_FILLED")) {

                loginFilled = true;
                password = "";

                showMessage(
                        "IRCTC ID aur Password fill ho gaye."
                );
            }

            scheduleNextAttempt();
        });
    }

    // STEP 5: CLICK MAIN SIGN IN
    private void clickSignIn() {

        String js =
                "(function() {" +
                " function visible(e) {" +
                "  var r=e.getBoundingClientRect();" +
                "  var s=getComputedStyle(e);" +
                "  return r.width>0 && r.height>0 &&" +
                "   s.display!=='none' &&" +
                "   s.visibility!=='hidden';" +
                " }" +
                " var pass=Array.from(" +
                "  document.querySelectorAll(" +
                "   'input[type=password]'" +
                "  )" +
                " ).find(visible);" +
                " if(!pass) return 'LOGIN_POPUP_NOT_FOUND';" +
                " if(!pass.value) return 'PASSWORD_EMPTY';" +
                " var els=Array.from(" +
                "  document.querySelectorAll(" +
                "   'button,input[type=submit],[role=button],a'" +
                "  )" +
                " ).filter(visible);" +
                " var signIn=null;" +
                " for(var e of els) {" +
                "  var t=(" +
                "   (e.innerText||e.textContent||e.value||'')" +
                "  ).trim().replace(/\\s+/g,' ').toLowerCase();" +
                "  if(t==='sign in' || t==='signin') {" +
                "   signIn=e;" +
                "   break;" +
                "  }" +
                " }" +
                " if(!signIn) return 'SIGN_IN_NOT_FOUND';" +
                " if(signIn.disabled ||" +
                "    signIn.getAttribute('aria-disabled')==='true')" +
                "  return 'SIGN_IN_DISABLED';" +
                " signIn.click();" +
                " return 'SIGN_IN_CLICKED';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "SIGN IN result: " + value);

            if (value != null &&
                    value.contains("SIGN_IN_CLICKED")) {

                signInClicked = true;
                password = "";

                showMessage(
                        "IRCTC SIGN IN button click ho gaya."
                );

                handler.postDelayed(
                        this::waitForTrainSearchPage,
                        4000
                );

            } else {

                scheduleNextAttempt();
            }
        });
    }
        // WAIT FOR LOGIN PAGE TO FINISH
    private void waitForTrainSearchPage() {

        if (webView == null || isFinishing() ||
                inspectionStarted) {
            return;
        }

        String js =
                "(function(){" +
                "var pass=document.querySelector(" +
                "'input[type=password]');" +
                "var text=(document.body.innerText||'').toLowerCase();" +
                "var hasFrom=text.includes('from');" +
                "var hasTo=text.includes('to');" +
                "return (!pass && hasFrom && hasTo)" +
                "?'SEARCH_PAGE_READY':'WAIT';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Post login check: " + value);

            if (value != null &&
                    value.contains("SEARCH_PAGE_READY")) {

                inspectionStarted = true;

                inspectTrainSearchPage();

            } else {

                handler.postDelayed(
                        this::waitForTrainSearchPage,
                        2500
                );
            }
        });
    }

    // INSPECT IRCTC TRAIN SEARCH PAGE
    private void inspectTrainSearchPage() {

        if (webView == null || isFinishing()) {
            return;
        }

        String js =
                "(function(){" +
                "var result={" +
                "url:location.href," +
                "title:document.title," +
                "inputs:[]," +
                "buttons:[]," +
                "options:[]" +
                "};" +

                "function visible(e){" +
                "var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);" +
                "return r.width>0&&r.height>0" +
                "&&s.display!=='none'" +
                "&&s.visibility!=='hidden';" +
                "}" +

                "document.querySelectorAll('input').forEach(function(e){" +
                "if(visible(e)){" +
                "result.inputs.push({" +
                "type:e.type," +
                "value:e.value," +
                "placeholder:e.placeholder," +
                "name:e.name," +
                "id:e.id," +
                "aria:e.getAttribute('aria-label')," +
                "className:String(e.className)" +
                "});" +
                "}" +
                "});" +

                "document.querySelectorAll('button,[role=button],a').forEach(function(e){" +
                "if(visible(e)){" +
                "result.buttons.push({" +
                "text:(e.innerText||e.textContent||'').trim()," +
                "aria:e.getAttribute('aria-label')," +
                "title:e.title," +
                "className:String(e.className)" +
                "});" +
                "}" +
                "});" +

                "document.querySelectorAll('li,[role=option],.ui-autocomplete li').forEach(function(e){" +
                "if(visible(e)){" +
                "result.options.push({" +
                "text:(e.innerText||e.textContent||'').trim()," +
                "className:String(e.className)" +
                "});" +
                "}" +
                "});" +

                "return JSON.stringify(result);" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            try {

                if (value == null ||
                        value.equals("null")) {

                    showMessage(
                            "Diagnostic data nahi mila."
                    );

                    return;
                }

                Object parsed =
                        new JSONTokener(value).nextValue();

                if (parsed instanceof String) {
                    diagnosticOutput = (String) parsed;
                } else {
                    diagnosticOutput = parsed.toString();
                }

                Log.d(
                        TAG,
                        "IRCTC TRAIN PAGE DOM: " + diagnosticOutput
                );

                if (copyDiagnosticButton != null) {
                    copyDiagnosticButton.setEnabled(true);
                }

                showMessage(
                        "Diagnostic ready. COPY DIAGNOSTIC dabayein."
                );

            } catch (Exception e) {

                Log.e(TAG, "Diagnostic parsing failed", e);

                showMessage(
                        "Diagnostic read nahi ho paya."
                );
            }
        });
    }

    // SHOW MESSAGE
    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // BACK BUTTON
    @Override
    public void onBackPressed() {

        if (webView != null &&
                webView.canGoBack()) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }

    // CLEANUP
    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        userId = "";
        password = "";
        diagnosticOutput = "";

        if (webView != null) {

            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();

            webView = null;
        }

        super.onDestroy();
    }
}
