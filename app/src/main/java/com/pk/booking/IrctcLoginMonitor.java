
package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.WebView;

import java.util.Locale;

/**
 * SIGN IN ke baad IRCTC login status monitor.
 *
 * CAPTCHA aur OTP user khud complete karega.
 */
public class IrctcLoginMonitor {

    private static final String TAG = "PK_LOGIN_MONITOR";

    private static final long CHECK_INTERVAL = 2000L;
    private static final int MAX_CHECKS = 90;

    public interface Listener {
        void onLoginSuccess();

        void onManualVerificationRequired();

        void onLoginFailed(String reason);

        void onTimeout();
    }

    private final WebView webView;
    private final Handler handler;
    private final Listener listener;

    private int checkCount = 0;
    private boolean running = false;
    private boolean completed = false;

    private final Runnable monitorTask = new Runnable() {
        @Override
        public void run() {

            if (!running || completed || webView == null) {
                return;
            }

            if (checkCount >= MAX_CHECKS) {
                running = false;
                completed = true;

                if (listener != null) {
                    listener.onTimeout();
                }
                return;
            }

            checkCount++;

            checkLoginStatus();
        }
    };

    public IrctcLoginMonitor(
            WebView webView,
            Listener listener
    ) {
        this.webView = webView;
        this.listener = listener;
        this.handler = new Handler(Looper.getMainLooper());
    }

    public void start() {

        if (webView == null || running || completed) {
            return;
        }

        running = true;
        checkCount = 0;

        Log.d(TAG, "Login monitoring started");

        handler.removeCallbacks(monitorTask);
        handler.post(monitorTask);
    }

    private void checkLoginStatus() {

        if (webView == null) {
            stop();
            return;
        }

        String javascript =
                "(function(){"

                + "var text=(document.body && "
                + "document.body.innerText || '').toLowerCase();"

                + "var url=(location.href || '').toLowerCase();"

                + "var passwordField="
                + "document.querySelector('input[type=password]');"

                + "var captcha=document.querySelector("
                + " 'input[placeholder*=captcha i],"
                + " input[id*=captcha i],"
                + " input[name*=captcha i]'"
                + ");"

                + "var otp=document.querySelector("
                + " 'input[placeholder*=otp i],"
                + " input[id*=otp i],"
                + " input[name*=otp i]'"
                + ");"

                + "var loginWords="
                + "text.includes('login/register') || "
                + "text.includes('forgot account details');"

                + "var searchPage="
                + "url.includes('/train-search');"

                + "var journeyField="
                + "document.querySelector('#origin') || "
                + "document.querySelector('input[placeholder*=from i]');"

                + "if(captcha || otp){"
                + "return 'MANUAL_VERIFICATION';"
                + "}"

                + "if(passwordField || loginWords){"
                + "return 'LOGIN_PENDING';"
                + "}"

                + "if(searchPage && journeyField){"
                + "return 'LOGIN_SUCCESS';"
                + "}"

                + "if(text.includes('invalid user') || "
                + "text.includes('invalid password') || "
                + "text.includes('incorrect password')){"
                + "return 'LOGIN_FAILED';"
                + "}"

                + "return 'WAIT';"

                + "})();";

        webView.evaluateJavascript(
                javascript,
                result -> handleResult(result)
        );
    }

    private void handleResult(String result) {

        if (!running || completed) {
            return;
        }

        Log.d(TAG, "Login status: " + result);

        if (result == null) {
            scheduleNextCheck();
            return;
        }

        String status = result.toLowerCase(Locale.ROOT);

        if (status.contains("login_success")) {

            running = false;
            completed = true;

            handler.removeCallbacks(monitorTask);

            if (listener != null) {
                listener.onLoginSuccess();
            }

            return;
        }

        if (status.contains("manual_verification")) {

            running = false;
            completed = true;

            handler.removeCallbacks(monitorTask);

            if (listener != null) {
                listener.onManualVerificationRequired();
            }

            return;
        }

        if (status.contains("login_failed")) {

            running = false;
            completed = true;

            handler.removeCallbacks(monitorTask);

            if (listener != null) {
                listener.onLoginFailed(
                        "IRCTC ne login error dikhaya."
                );
            }

            return;
        }

        scheduleNextCheck();
    }

    private void scheduleNextCheck() {

        if (running && !completed) {
            handler.postDelayed(
                    monitorTask,
                    CHECK_INTERVAL
            );
        }
    }

    public void stop() {

        running = false;
        handler.removeCallbacks(monitorTask);

        Log.d(TAG, "Login monitoring stopped");
    }

    public void reset() {

        stop();

        completed = false;
        checkCount = 0;
    }
}
