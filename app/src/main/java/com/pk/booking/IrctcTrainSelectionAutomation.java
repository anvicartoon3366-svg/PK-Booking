package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import org.json.JSONObject;

public class IrctcTrainSelectionAutomation {

    private static final String TAG = "PK_TRAIN_SELECT";
    private static final long CHECK_INTERVAL = 1500L;
    private static final int MAX_CHECKS = 20;

    public interface Listener {
        void onTrainBooked();
        void onTrainNotFound(String trainNumber);
        void onTrainError(String message);
    }

    private final WebView webView;
    private final JSONObject journey;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String trainNumber = "";
    private String travelClass = "";
    private boolean running = false;
    private boolean completed = false;
    private int checks = 0;

    public IrctcTrainSelectionAutomation(
            WebView webView,
            JSONObject journey,
            Listener listener
    ) {
        this.webView = webView;
        this.journey = journey;
        this.listener = listener;
        if (journey != null) {
            trainNumber = journey.optString("trainNumber", "").trim();
            travelClass = journey.optString("travelClass", "").trim();
        }
    }

    public void start() {
        if (running || completed) return;
        if (webView == null) { fail("WebView nahi mila."); return; }
        if (trainNumber.isEmpty()) { fail("Train Number nahi mila."); return; }
        running = true;
        checks = 0;
        Log.d(TAG, "Train selection starting for: " + trainNumber);
        handler.postDelayed(this::checkTrainList, 2000L);
    }

    public void stop() {
        running = false;
        handler.removeCallbacksAndMessages(null);
    }

    public void reset() {
        stop();
        completed = false;
        checks = 0;
    }

    public boolean isRunning() { return running; }
    public boolean isCompleted() { return completed; }

    private void eval(String js, ValueCallback<String> cb) {
        if (webView == null) {
            if (cb != null) cb.onReceiveValue("");
            return;
        }
        webView.evaluateJavascript(js, cb);
    }

    private boolean has(String res, String token) {
        return res != null && res.contains(token);
    }

    private void fail(String message) {
        running = false;
        Log.e(TAG, message);
        if (listener != null) listener.onTrainError(message);
    }

    private void complete() {
        if (!running) return;
        running = false;
        completed = true;
        Log.d(TAG, "Book Now clicked successfully.");
        if (listener != null) listener.onTrainBooked();
    }

    private void checkTrainList() {
        if (!running) return;
        if (checks >= MAX_CHECKS) {
            running = false;
            if (listener != null) listener.onTrainNotFound(trainNumber);
            return;
        }
        checks++;

        String js =
                "(function(){"
                + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                // 1. Saved trainNumber wala card dhoondho
                + "var cards=[...document.querySelectorAll('div,section,article,li')].filter(x=>{"
                + "if(!vis(x))return false;"
                + "var t=(x.innerText||'');"
                + "return t.includes(" + JSONObject.quote(trainNumber) + ")&&/book now/i.test(t);"
                + "});"
                + "if(!cards.length)return 'TRAIN_LIST_WAIT';"
                + "cards.sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length);"
                + "var card=cards[0];"
                + "var text=(card.innerText||'');"
                // 2. Availability check (agar regret/WL/not available likha ho)
                + "if(/regret|not available|waiting list|wl\\d+/i.test(text))return 'NOT_AVAILABLE';"
                // 3. Buttons dhoondho
                + "var btns=[...card.querySelectorAll('button,[role=button],a,input[type=button]')].filter(vis);"
                + "var book=btns.find(e=>/book now/i.test((e.innerText||e.textContent||e.value||'').trim()));"
                + "if(!book)return 'BOOK_BUTTON_NOT_FOUND';"
                // 4. Agar Book Now disabled hai to Refresh dabao
                + "var disabled=book.disabled||"
                + "(book.getAttribute('aria-disabled')==='true')||"
                + "/(disabled|inactive)/i.test((book.className||'').toString());"
                + "if(disabled){"
                + "var refresh=btns.find(e=>/refresh/i.test((e.innerText||e.textContent||e.value||'').trim()));"
                + "if(refresh){refresh.scrollIntoView({block:'center'});refresh.click();return 'REFRESH_CLICKED';}"
                + "return 'BOOK_BUTTON_DISABLED';"
                + "}"
                // 5. Book Now enabled hai — coordinates nikaalo native tap ke liye
                + "book.scrollIntoView({block:'center'});"
                + "var r=book.getBoundingClientRect();"
                + "return 'COORDS:'+Math.round(r.left+r.width/2)+','+Math.round(r.top+r.height/2);"
                + "})();";

        eval(js, res -> {
            Log.d(TAG, "Train check: " + res);

            if (has(res, "COORDS:")) {
                try {
                    String raw = res.replace("\"", "").trim();
                    int idx = raw.indexOf("COORDS:");
                    String coords = raw.substring(idx + 7).trim();
                    String[] parts = coords.split(",");
                    float cx = Float.parseFloat(parts[0].trim());
                    float cy = Float.parseFloat(parts[1].trim());
                    handler.postDelayed(() -> nativeTap(cx, cy), 500L);
                } catch (Exception e) {
                    fail("Coordinates parse nahi hue: " + res);
                }
            } else if (has(res, "REFRESH_CLICKED")) {
                handler.postDelayed(this::checkTrainList, 2000L);
            } else if (has(res, "BOOK_BUTTON_DISABLED")) {
                fail("Book Now button disabled hai (availability nahi).");
            } else if (has(res, "NOT_AVAILABLE")) {
                fail("Train " + trainNumber + " ki availability nahi hai.");
            } else if (has(res, "TRAIN_LIST_WAIT")) {
                handler.postDelayed(this::checkTrainList, CHECK_INTERVAL);
            } else if (has(res, "BOOK_BUTTON_NOT_FOUND")) {
                fail("Book Now button nahi mila.");
            } else {
                handler.postDelayed(this::checkTrainList, CHECK_INTERVAL);
            }
        });
    }

    private void nativeTap(float viewX, float viewY) {
        if (!running || webView == null) return;

        float density = webView.getResources().getDisplayMetrics().density;
        float x = viewX * density;
        float y = viewY * density;

        long downTime = android.os.SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0);
        webView.dispatchTouchEvent(down);
        down.recycle();

        handler.postDelayed(() -> {
            if (!running || webView == null) return;
            long upTime = android.os.SystemClock.uptimeMillis();
            MotionEvent up = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, x, y, 0);
            webView.dispatchTouchEvent(up);
            up.recycle();

            handler.postDelayed(this::verifyPageChanged, 2500L);
        }, 80L);
    }

    private void verifyPageChanged() {
        if (!running) return;

        String js =
                "(function(){"
                + "var url=location.href||'';"
                + "var body=(document.body.innerText||'').toLowerCase();"
                + "if(/psgn|passenger|review|payment|booking/i.test(url))return 'URL_OK';"
                + "if(body.includes('passenger details') || body.includes('add passenger') || body.includes('contact details'))return 'PAGE_OK';"
                + "return 'STILL_ON_LIST';"
                + "})();";

        eval(js, res -> {
            Log.d(TAG, "Verify after Book Now: " + res);
            if (has(res, "URL_OK") || has(res, "PAGE_OK")) {
                complete();
            } else {
                fail("Book Now ke baad page nahi badla (wapas train list aa gaya).");
            }
        });
    }
}
