
package com.pk.booking;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class WebViewActivity extends AppCompatActivity {

    private static final String TAG = "PK_BOOKING";
    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private WebView webView;
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private boolean loginStarted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_webview);

        webView = findViewById(R.id.webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                Log.d(TAG, message.message());
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                if (url != null &&
                        url.startsWith("https://www.irctc.co.in/") &&
                        !loginStarted) {

                    loginStarted = true;

                    handler.postDelayed(
                            WebViewActivity.this::startLoginProcess,
                            5000
                    );
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view, String url) {

                // IRCTC navigation stays inside WebView.
                // Other destinations are not automatically blocked here.
                return false;
            }
        });

        webView.loadUrl(IRCTC_URL);
    }

    // Step 1: Select English only if the option is visible.
    private void clickEnglish() {

        String js =
                "(function() {" +
                " var els=document.querySelectorAll(" +
                " 'button,a,[role=button],span,div');" +
                " for(var i=0;i<els.length;i++) {" +
                "   var e=els[i];" +
                "   var t=(e.innerText||e.textContent||'')" +
                "       .trim().toLowerCase();" +
                "   if(t==='english' && e.getClientRects().length) {" +
                "     e.click();" +
                "     return 'ENGLISH_CLICKED';" +
                "   }" +
                " }" +
                " return 'ENGLISH_NOT_SHOWN';" +
                "})()";

        webView.evaluateJavascript(js, result -> {
            Log.d(TAG, "English: " + result);

            handler.postDelayed(
                    this::clickProfileIcon, 1200
            );
        });
    }

    // Step 2: Try to find a visible account/profile control.
    private void clickProfileIcon() {

        String js =
                "(function() {" +
                " var selectors=[" +
                " 'button[aria-label*=profile i]'," +
                " 'button[aria-label*=account i]'," +
                " 'a[aria-label*=profile i]'," +
                " 'button[title*=profile i]'," +
                " 'button[title*=account i]'," +
                " '.user-profile'," +
                " '.profile-icon'" +
                " ];" +
                " for(var s=0;s<selectors.length;s++) {" +
                "   var e=document.querySelector(selectors[s]);" +
                "   if(e && e.getClientRects().length) {" +
                "     e.click();" +
                "     return 'PROFILE_CLICKED';" +
                "   }" +
                " }" +
                " return 'PROFILE_SELECTOR_NOT_FOUND';" +
                "})()";

        webView.evaluateJavascript(js, result -> {
            Log.d(TAG, "Profile: " + result);

            if (result != null &&
                    result.contains("PROFILE_CLICKED")) {
                Toast.makeText(
                        this,
                        "Login panel opening",
                        Toast.LENGTH_SHORT
                ).show();
            } else {
                Toast.makeText(
                        this,
                        "Profile button not identified. Please open Login manually.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void startLoginProcess() {
        clickEnglish();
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
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
