
package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";

    private WebView webView;
    private Button signInButton;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private IrctcAccountStore accountStore;

    private String userId = "";
    private String password = "";

    private boolean englishClicked = false;
    private boolean loginClicked = false;
    private boolean loginFilled = false;
    private boolean loginFlowStarted = false;

    private int attempts = 0;

    private static final int MAX_ATTEMPTS = 30;

    private final Runnable loginWatcher = new Runnable() {

        @Override
        public void run() {

            if (webView == null || isFinishing()) {
                return;
            }

            if (attempts >= MAX_ATTEMPTS) {

                showMessage(
                        "IRCTC page ready nahi hua. " +
                        "Aap manually continue karein."
                );

                return;
            }

            attempts++;

            if (!englishClicked) {

                clickEnglish();

                handler.postDelayed(this, 1500);

                return;
            }

            if (!loginClicked) {

                clickProfileLogin();

                handler.postDelayed(this, 1800);

                return;
            }

            if (!loginFilled) {

                fillLoginDetails();

                handler.postDelayed(this, 1800);
            }
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Load selected saved IRCTC account
        try {

            accountStore = new IrctcAccountStore(this);

            int accountIndex =
                    getIntent().getIntExtra(
                            "selected_account_index",
                            -1
                    );

            List<JSONObject> accounts =
                    accountStore.getAccounts();

            if (accountIndex < 0 ||
                    accountIndex >= accounts.size()) {

                showMessage("Saved IRCTC account nahi mila.");

                finish();
                return;
            }

            JSONObject account =
                    accounts.get(accountIndex);

            userId = account.optString("userId", "");

            // Password Android Keystore encrypted storage se aayega.
            password =
                    accountStore.getPassword(accountIndex);

            if (userId.trim().isEmpty() ||
                    password.isEmpty()) {

                showMessage(
                        "IRCTC ID/Password available nahi hai."
                );

                finish();
                return;
            }

        } catch (Exception e) {

            Log.e(TAG, "Account loading failed", e);

            showMessage(
                    "Secure IRCTC account load nahi hua."
            );

            finish();
            return;
        }

        // Main layout
        FrameLayout root = new FrameLayout(this);

        webView = new WebView(this);

        FrameLayout.LayoutParams webParams =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                );

        root.addView(webView, webParams);

        // PK BOOKING SIGN IN button
        signInButton = new Button(this);

        signInButton.setText("SIGN IN");
        signInButton.setTextSize(16);
        signInButton.setTextColor(Color.WHITE);
        signInButton.setAllCaps(true);
        signInButton.setBackgroundColor(
                Color.rgb(255, 111, 0)
        );

        FrameLayout.LayoutParams buttonParams =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.BOTTOM
                );

        int margin =
                (int) (16 * getResources()
                        .getDisplayMetrics().density);

        buttonParams.setMargins(
                margin,
                0,
                margin,
                margin
        );

        root.addView(signInButton, buttonParams);

        signInButton.setOnClickListener(v ->
                clickIrctcSignIn()
        );

        setContentView(root);

        // WebView settings
        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);

        webView.setWebChromeClient(
                new WebChromeClient()
        );

        webView.setWebViewClient(
                new WebViewClient() {

                    @Override
                    public void onPageFinished(
                            WebView view,
                            String url
                    ) {

                        super.onPageFinished(view, url);

                        Log.d(
                                TAG,
                                "Page loaded: " + url
                        );

                        if (url != null &&
                                url.startsWith(
                                        "https://www.irctc.co.in/"
                                )) {

                            if (!loginFlowStarted) {

                                loginFlowStarted = true;

                                attempts = 0;

                                handler.postDelayed(
                                        loginWatcher,
                                        1800
                                );
                            }
                        }
                    }
                }
        );

        // Open IRCTC inside PK BOOKING
        webView.loadUrl(
                "https://www.irctc.co.in/nget/train-search"
        );
    }

    // --------------------------------
    // STEP 1: Select English
    // --------------------------------

    private void clickEnglish() {

        String js =
                "(function() {" +

                " var els=document.querySelectorAll('button,a');" +

                " for(var e of els) {" +

                "  var t=(e.innerText||'')" +
                "       .trim().toLowerCase();" +

                "  if(t==='english') {" +

                "   e.click();" +

                "   return 'CLICKED';" +
                "  }" +
                " }" +

                " return 'NOT_FOUND';" +

                "})();";

        webView.evaluateJavascript(
                js,
                value -> {

                    if (value != null &&
                            value.contains("CLICKED")) {

                        englishClicked = true;

                        Log.d(TAG, "English clicked");
                    }
                }
        );
    }

    // --------------------------------
    // STEP 2: Profile / Login
    // --------------------------------

    private void clickProfileLogin() {

        String js =
                "(function() {" +

                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span,i');" +

                " for(var e of els) {" +

                "  var t=(" +
                "   (e.innerText||'')+' '+" +
                "   (e.getAttribute('aria-label')||'')+' '+" +
                "   (e.getAttribute('title')||'')" +
                "  ).toLowerCase();" +

                "  if(t.includes('login') || " +
                "     t.includes('profile')) {" +

                "   e.click();" +

                "   return 'CLICKED';" +
                "  }" +
                " }" +

                " var x=Math.floor(window.innerWidth*0.94);" +
                " var y=45;" +

                " var target=document.elementFromPoint(x,y);" +

                " if(target) {" +

                "  target.click();" +

                "  return 'COORDINATE_CLICKED';" +
                " }" +

                " return 'NOT_FOUND';" +

                "})();";

        webView.evaluateJavascript(
                js,
                value -> {

                    Log.d(TAG, "Profile result: " + value);

                    if (value != null &&
                            (value.contains("CLICKED") ||
                             value.contains("COORDINATE_CLICKED"))) {

                        loginClicked = true;
                    }
                }
        );
    }

    // --------------------------------
    // STEP 3: Autofill ID / Password
    // --------------------------------

    private void fillLoginDetails() {

        if (userId.isEmpty() || password.isEmpty()) {

            showMessage(
                    "IRCTC ID/Password available nahi hai."
            );

            return;
        }

        String safeUser =
                JSONObject.quote(userId);

        String safePassword =
                JSONObject.quote(password);

        String js =
                "(function() {" +

                " var inputs=document.querySelectorAll('input');" +

                " var user=null;" +
                " var pass=null;" +

                " for(var e of inputs) {" +

                "  var type=(e.type||'').toLowerCase();" +

                "  var name=(" +
                "   (e.name||'')+' '+" +
                "   (e.placeholder||'')+' '+" +
                "   (e.getAttribute('aria-label')||'')" +
                "  ).toLowerCase();" +

                "  if(type==='password') {" +
                "   pass=e;" +
                "  }" +

                "  else if(type==='text' || type==='email') {" +

                "   if(name.includes('user') || " +
                "      name.includes('login') || " +
                "      name.includes('email')) {" +

                "    user=e;" +
                "   }" +
                "  }" +
                " }" +

                " if(!user || !pass) {" +
                "  return 'INPUT_NOT_FOUND';" +
                " }" +

                " function setValue(e,v) {" +

                "  var setter=Object.getOwnPropertyDescriptor(" +
                "   HTMLInputElement.prototype,'value').set;" +

                "  setter.call(e,v);" +

                "  e.dispatchEvent(" +
                "   new Event('input',{bubbles:true})" +
                "  );" +

                "  e.dispatchEvent(" +
                "   new Event('change',{bubbles:true})" +
                "  );" +
                " }" +

                " setValue(user," + safeUser + ");" +

                " setValue(pass," + safePassword + ");" +

                " return 'LOGIN_FILLED';" +

                "})();";

        webView.evaluateJavascript(
                js,
                value -> {

                    Log.d(
                            TAG,
                            "Autofill result: " + value
                    );

                    if (value != null &&
                            value.contains("LOGIN_FILLED")) {

                        loginFilled = true;

                        // Clear Java-side password after filling.
                        password = "";

                        showMessage(
                                "ID Password fill ho gaye. " +
                                "Ab CAPTCHA bharein aur PK BOOKING " +
                                "ka SIGN IN button dabayein."
                        );
                    }
                }
        );
    }

    // --------------------------------
    // STEP 4: User presses PK BOOKING
    // SIGN IN button
    // --------------------------------

    private void clickIrctcSignIn() {

        String js =
                "(function() {" +

                " var buttons=document.querySelectorAll('button');" +

                " for(var b of buttons) {" +

                "  var t=(b.innerText||'')" +
                "       .trim().toLowerCase();" +

                "  if(t==='sign in' || t==='login') {" +

                "   if(b.disabled) {" +
                "    return 'BUTTON_DISABLED';" +
                "   }" +

                "   b.click();" +

                "   return 'SIGN_IN_CLICKED';" +
                "  }" +
                " }" +

                " return 'SIGN_IN_NOT_FOUND';" +

                "})();";

        webView.evaluateJavascript(
                js,
                value -> {

                    Log.d(
                            TAG,
                            "IRCTC Sign In result: " + value
                    );

                    if (value != null &&
                            value.contains("SIGN_IN_CLICKED")) {

                        showMessage(
                                "IRCTC Sign In button click ho gaya."
                        );

                    } else if (value != null &&
                            value.contains("BUTTON_DISABLED")) {

                        showMessage(
                                "CAPTCHA ya required details " +
                                "complete karein."
                        );

                    } else {

                        showMessage(
                                "IRCTC Sign In button nahi mila. " +
                                "Aap IRCTC page par manually check karein."
                        );
                    }
                }
        );
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // --------------------------------
    // Back button
    // --------------------------------

    @Override
    public void onBackPressed() {

        if (webView != null &&
                webView.canGoBack()) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }

    // --------------------------------
    // Cleanup
    // --------------------------------

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        userId = "";
        password = "";

        if (webView != null) {

            webView.stopLoading();
            webView.destroy();

            webView = null;
        }

        super.onDestroy();
    }
}
