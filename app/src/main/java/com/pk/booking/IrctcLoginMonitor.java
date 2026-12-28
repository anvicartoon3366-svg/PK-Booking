package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.WebView;

public class IrctcLoginMonitor {

    private static final String TAG = "PK_LOGIN_MONITOR";
    private static final long CHECK_INTERVAL = 2000L;
    private static final int MAX_CHECKS = 120;

    public interface Listener {
        void onLoginSuccess();
        void onManualVerificationRequired();
        void onLoginFailed(String message);
        void onTimeout();
    }

    private final WebView webView;
    private final Listener listener;
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private int checks;
    private boolean running;
    private boolean completed;
    private boolean verificationReported;

    public IrctcLoginMonitor(
            WebView webView,
            Listener listener
    ) {
        this.webView = webView;
        this.listener = listener;
    }

    public void start() {
        if (webView == null || running || completed) {
            return;
        }

        running = true;
        checks = 0;
        verificationReported = false;

        handler.post(checkTask);
    }

    private final Runnable checkTask = new Runnable() {
        @Override
        public void run() {

            if (!running || completed || webView == null) {
                return;
            }

            if (checks >= MAX_CHECKS) {
                running = false;
                completed = true;

                if (listener != null) {
                    listener.onTimeout();
                }
                return;
            }

            checks++;

            String js =
                    "(function(){"
                    + "var body=(document.body && "
                    + "document.body.innerText || '').toLowerCase();"

                    + "var visible=function(e){"
                    + "if(!e)return false;"
                    + "var r=e.getBoundingClientRect();"
                    + "var s=getComputedStyle(e);"
                    + "return r.width>0&&r.height>0&&"
                    + "s.display!=='none'&&s.visibility!=='hidden';"
                    + "};"

                    + "var inputs=[...document.querySelectorAll('input')];"

                    + "var pass=inputs.some(e=>visible(e)&&"
                    + "e.type==='password');"

                    + "var captcha=inputs.some(e=>visible(e)&&"
                    + "/captcha/.test(((e.placeholder||'')+' '+"
                    + "(e.name||'')+' '+(e.id||'')).toLowerCase()));"

                    + "var otp=inputs.some(e=>visible(e)&&"
                    + "/otp/.test(((e.placeholder||'')+' '+"
                    + "(e.name||'')+' '+(e.id||'')).toLowerCase()));"

                    + "if(body.includes('invalid password') || "
                    + "body.includes('invalid username') || "
                    + "body.includes('incorrect password'))"
                    + "return 'LOGIN_FAILED';"

                    + "if(captcha || otp) return 'VERIFY';"

                    + "if(pass) return 'LOGIN_PENDING';"

                    + "if(body.includes('logout') || "
                    + "body.includes('log out') || "
                    + "body.includes('sign out') || "
                    + "body.includes('book ticket') || "
                    + "body.includes('upcoming journey'))"
                    + "return 'LOGIN_SUCCESS';"

                    + "return 'WAIT';"
                    + "})();";

            webView.evaluateJavascript(js, result -> {

                if (!running || completed) {
                    return;
                }

                Log.d(TAG, "Login status: " + result);

                if (result != null &&
                        result.contains("LOGIN_SUCCESS")) {

                    running = false;
                    completed = true;
                    handler.removeCallbacks(checkTask);

                    if (listener != null) {
                        listener.onLoginSuccess();
                    }
                    return;
                }

                if (result != null &&
                        result.contains("LOGIN_FAILED")) {

                    running = false;
                    completed = true;
                    handler.removeCallbacks(checkTask);

                    if (listener != null) {
                        listener.onLoginFailed(
                                "IRCTC ne Login error dikhaya."
                        );
                    }
                    return;
                }

                if (result != null &&
                        result.contains("VERIFY") &&
                        !verificationReported) {

                    verificationReported = true;

                    if (listener != null) {
                        listener.onManualVerificationRequired();
                    }
                }

                if (result == null ||
                        !result.contains("VERIFY")) {
                    verificationReported = false;
                }

                if (running && !completed) {
                    handler.postDelayed(
                            checkTask,
                            CHECK_INTERVAL
                    );
                }
            });
        }
    };

    public void stop() {
        running = false;
        handler.removeCallbacks(checkTask);
    }

    public void reset() {
        stop();
        completed = false;
        checks = 0;
        verificationReported = false;
    }
}
