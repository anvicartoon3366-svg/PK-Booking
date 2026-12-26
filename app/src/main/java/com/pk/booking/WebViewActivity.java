
package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.CookieManager;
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

    private static final int RETRY_DELAY = 1500;
    private static final int MAX_ATTEMPTS = 120;

    private WebView webView;
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private boolean englishClicked = false;
    private boolean profileClicked = false;
    private boolean loginMenuClicked = false;
    private boolean loginFilled = false;
    private boolean signInClicked = false;
    private boolean watcherStarted = false;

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
                        "Login process poora nahi hua. IRCTC page manually check karein."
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
                clickSignInAfterCaptcha();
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

        webView = new WebView(this);
        setContentView(webView);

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
                    "Secure IRCTC account load nahi hua."
            );

            finish();
            return false;
        }
    }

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

    // STEP 1: English select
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

    // STEP 2: Header profile icon click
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

                // Screenshot header fallback:
                // rightmost top header button is profile icon.
                " var top=[];" +

                " for(var e of els) {" +
                "  if(!visible(e)) continue;" +
                "  var r=e.getBoundingClientRect();" +
                "  var t=(" +
                "   (e.innerText||e.textContent||'')+' '+ " +
                "   (e.getAttribute('aria-label')||'')+' '+ " +
                "   (e.getAttribute('title')||'')" +
                "  ).toLowerCase();" +

                "  if(r.top<250 && r.right>innerWidth*0.65 &&" +
                "     !t.includes('notification') &&" +
                "     !t.includes('bell') &&" +
                "     !t.includes('language')) {" +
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

            Log.d(TAG, "Profile result: " + value);

            if (value != null &&
                    (value.contains("PROFILE_CLICKED") ||
                     value.contains("PROFILE_FALLBACK_CLICKED"))) {

                profileClicked = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 3: Login/Register menu click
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

                "  if(t==='login' || t==='log in' ||" +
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

    // STEP 4: Fill IRCTC ID and Password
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

            Log.d(TAG, "Autofill result: " + value);

            if (value != null &&
                    value.contains("LOGIN_FILLED")) {

                loginFilled = true;

                // Password is cleared from Java memory.
                password = "";

                showMessage(
                        "IRCTC ID aur Password fill ho gaye. " +
                        "Ab CAPTCHA khud bharein. " +
                        "CAPTCHA bharne ke baad SIGN IN click hoga."
                );

            }

            scheduleNextAttempt();
        });
    }

    // STEP 5: Click main IRCTC SIGN IN only after CAPTCHA
    // has been entered and the button is enabled.
    private void clickSignInAfterCaptcha() {

        String js =
                "(function() {" +

                " function visible(e) {" +
                "  var r=e.getBoundingClientRect();" +
                "  var s=getComputedStyle(e);" +
                "  return r.width>0 && r.height>0 &&" +
                "   s.display!=='none' &&" +
                "   s.visibility!=='hidden';" +
                " }" +

                " var pass=document.querySelector(" +
                "  'input[type=password]');" +

                " if(!pass || !visible(pass))" +
                "  return 'LOGIN_FORM_MISSING';" +

                " var form=pass.closest('form');" +

                " if(!form) return 'FORM_NOT_FOUND';" +

                " var inputs=Array.from(" +
                "  form.querySelectorAll('input')" +
                " ).filter(visible);" +

                " var captcha=null;" +

                " for(var e of inputs) {" +
                "  var info=(" +
                "   (e.name||'')+' '+(e.id||'')+' '+ " +
                "   (e.placeholder||'')+' '+ " +
                "   (e.getAttribute('aria-label')||'')" +
                "  ).toLowerCase();" +

                "  if(info.includes('captcha')) {" +
                "   captcha=e;" +
                "   break;" +
                "  }" +
                " }" +

                " if(!captcha) return 'CAPTCHA_FIELD_NOT_FOUND';" +

                " if(!captcha.value || !captcha.value.trim())" +
                "  return 'CAPTCHA_EMPTY';" +

                " var buttons=Array.from(" +
                "  form.querySelectorAll(" +
                "   'button,input[type=submit],[role=button]'" +
                "  )" +
                " ).filter(visible);" +

                " var signIn=null;" +

                " for(var b of buttons) {" +
                "  var t=(" +
                "   (b.innerText||b.textContent||b.value||'')" +
                "  ).trim().toLowerCase();" +

                "  if(t==='sign in' || t==='signin') {" +
                "   signIn=b;" +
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

            Log.d(TAG, "Sign In result: " + value);

            if (value != null &&
                    value.contains("SIGN_IN_CLICKED")) {

                signInClicked = true;

                showMessage(
                        "IRCTC SIGN IN button click ho gaya. " +
                        "Agar OTP aaye to OTP khud bharein."
                );

                password = "";

            } else {

                // Keep checking until CAPTCHA is entered
                // and IRCTC enables its own Sign In button.
                scheduleNextAttempt();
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

        userId = "";
        password = "";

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
