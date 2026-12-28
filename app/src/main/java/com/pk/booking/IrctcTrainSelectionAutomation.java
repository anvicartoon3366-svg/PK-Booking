package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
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
        }
    }

    public void start() {
        if (running || completed) return;
        if (webView == null) {
            fail("WebView nahi mila.");
            return;
        }
        if (trainNumber.isEmpty()) {
            fail("Train Number nahi mila.");
            return;
        }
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

    public boolean isRunning() {
        return running;
    }

    public boolean isCompleted() {
        return completed;
    }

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
                + "var cards=[...document.querySelectorAll('div,section,article,li')].filter(x=>{"
                + "if(!vis(x))return false;"
                + "var t=(x.innerText||'');"
                + "return t.includes(" + JSONObject.quote(trainNumber) + ")&&/book now/i.test(t);"
                + "});"
                + "if(!cards.length)return 'TRAIN_LIST_WAIT';"
                + "cards.sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length);"
                + "var card=cards[0];"
                + "var text=(card.innerText||'');"
                + "if(/regret|not available|waiting list|wl\\d+/i.test(text))return 'NOT_AVAILABLE';"
                + "var btns=[...card.querySelectorAll('button,[role=button],a,input[type=button]')].filter(vis);"
                + "var book=btns.find(e=>/book now/i.test((e.innerText||e.textContent||e.value||'').trim()));"
                + "if(!book)return 'BOOK_BUTTON_NOT_FOUND';"
                + "var disabled=book.disabled||"
                + "(book.getAttribute('aria-disabled')==='true')||"
                + "/(disabled|inactive)/i.test((book.className||'').toString());"
                + "if(disabled){"
                + "var refresh=btns.find(e=>/refresh/i.test((e.innerText||e.textContent||e.value||'').trim()));"
                + "if(refresh){refresh.scrollIntoView({block:'center'});refresh.click();return 'REFRESH_CLICKED';}"
                + "return 'BOOK_BUTTON_DISABLED';"
                + "}"
                + "book.scrollIntoView({block:'center'});"
                + "var rect=book.getBoundingClientRect();"
                + "var cx=rect.left+rect.width/2;"
                + "var cy=rect.top+rect.height/2;"
                + "var opts={bubbles:true,cancelable:true,view:window,clientX:cx,clientY:cy};"
                + "book.dispatchEvent(new PointerEvent('pointerdown',opts));"
                + "book.dispatchEvent(new MouseEvent('mousedown',opts));"
                + "book.dispatchEvent(new PointerEvent('pointerup',opts));"
                + "book.dispatchEvent(new MouseEvent('mouseup',opts));"
                + "book.dispatchEvent(new MouseEvent('click',opts));"
                + "if(book.click)book.click();"
                + "return 'BOOK_CLICKED';"
                + "})();";

        eval(js, res -> {
            Log.d(TAG, "Train check: " + res);

            if (has(res, "BOOK_CLICKED")) {
                handler.postDelayed(this::complete, 2000L);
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
}
