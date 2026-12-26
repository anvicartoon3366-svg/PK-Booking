
package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONObject;

public class IrctcJourneyAutomation {

    private static final String TAG = "PK_JOURNEY";

    private static final long STEP_DELAY = 1500L;
    private static final int MAX_ATTEMPTS = 20;

    public interface Listener {
        void onJourneyCompleted();

        void onJourneyError(String message);
    }

    private final WebView webView;
    private final JSONObject journey;
    private final Listener listener;
    private final Handler handler;

    private int attempts = 0;
    private boolean running = false;
    private boolean completed = false;

    private String from = "";
    private String to = "";
    private String date = "";
    private String travelClass = "";
    private String quota = "";

    public IrctcJourneyAutomation(
            WebView webView,
            JSONObject journey,
            Listener listener
    ) {
        this.webView = webView;
        this.journey = journey;
        this.listener = listener;

        this.handler = new Handler(
                Looper.getMainLooper()
        );

        readJourneyDetails();
    }

    private void readJourneyDetails() {

        if (journey == null) {
            return;
        }

        from = journey.optString("from", "").trim();
        to = journey.optString("to", "").trim();
        date = journey.optString("date", "").trim();

        travelClass = journey.optString(
                "travelClass",
                journey.optString("class", "")
        ).trim();

        quota = journey.optString("quota", "").trim();
    }

    public void start() {

        if (running || completed) {
            return;
        }

        if (webView == null) {
            fail("WebView available nahi hai.");
            return;
        }

        if (from.isEmpty() || to.isEmpty() || date.isEmpty()) {
            fail("From, To ya Date khali hai.");
            return;
        }

        running = true;
        attempts = 0;

        Log.d(TAG, "Journey automation started");

        waitForJourneyPage();
    }

    private void waitForJourneyPage() {

        if (!running) {
            return;
        }

        if (attempts >= MAX_ATTEMPTS) {
            fail("IRCTC Journey Search page nahi mili.");
            return;
        }

        attempts++;

        String js =
                "(function(){"
                + "var origin=document.querySelector('#origin');"
                + "var dest=document.querySelector('#destination');"
                + "if(origin && dest) return 'JOURNEY_PAGE_READY';"
                + "return 'WAIT';"
                + "})();";

        evaluate(js, result -> {

            if (result != null &&
                    result.contains("JOURNEY_PAGE_READY")) {

                attempts = 0;
                fillFromStation();

            } else {

                handler.postDelayed(
                        this::waitForJourneyPage,
                        STEP_DELAY
                );
            }
        });
    }

    private void fillFromStation() {

        String value = JSONObject.quote(from);

        String js =
                "(function(){"
                + "var e=document.querySelector('#origin');"
                + "if(!e) return 'FROM_NOT_FOUND';"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d || !d.set) return 'SETTER_NOT_FOUND';"
                + "e.focus();"
                + "d.set.call(e," + value + ");"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'FROM_FILLED';"
                + "})();";

        evaluate(js, result -> {

            if (contains(result, "FROM_FILLED")) {

                handler.postDelayed(
                        this::selectFromSuggestion,
                        STEP_DELAY
                );

            } else {
                fail("From station fill nahi hua: " + result);
            }
        });
    }

    private void selectFromSuggestion() {

        String value = JSONObject.quote(from);

        String js =
                "(function(){"
                + "var wanted=" + value + ".toLowerCase();"
                + "var items=[...document.querySelectorAll("
                + "'li,button,[role=option],span')];"
                + "var found=items.find(e=>{"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "var t=(e.innerText||e.textContent||'')"
                + ".trim().toLowerCase();"
                + "return r.width>0 && r.height>0 &&"
                + "s.display!=='none' &&"
                + "s.visibility!=='hidden' && t===wanted;"
                + "});"
                + "if(!found) return 'FROM_SUGGESTION_NOT_FOUND';"
                + "found.click();"
                + "return 'FROM_SELECTED';"
                + "})();";

        evaluate(js, result -> {

            if (contains(result, "FROM_SELECTED")) {

                handler.postDelayed(
                        this::fillToStation,
                        STEP_DELAY
                );

            } else {
                fail("From station suggestion nahi mili. " + result);
            }
        });
    }

    private void fillToStation() {

        String value = JSONObject.quote(to);

        String js =
                "(function(){"
                + "var e=document.querySelector('#destination');"
                + "if(!e) return 'TO_NOT_FOUND';"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d || !d.set) return 'SETTER_NOT_FOUND';"
                + "e.focus();"
                + "d.set.call(e," + value + ");"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'TO_FILLED';"
                + "})();";

        evaluate(js, result -> {

            if (contains(result, "TO_FILLED")) {

                handler.postDelayed(
                        this::selectToSuggestion,
                        STEP_DELAY
                );

            } else {
                fail("To station fill nahi hua: " + result);
            }
        });
    }

    private void selectToSuggestion() {

        String value = JSONObject.quote(to);

        String js =
                "(function(){"
                + "var wanted=" + value + ".toLowerCase();"
                + "var items=[...document.querySelectorAll("
                + "'li,button,[role=option],span')];"
                + "var found=items.find(e=>{"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "var t=(e.innerText||e.textContent||'')"
                + ".trim().toLowerCase();"
                + "return r.width>0 && r.height>0 &&"
                + "s.display!=='none' &&"
                + "s.visibility!=='hidden' && t===wanted;"
                + "});"
                + "if(!found) return 'TO_SUGGESTION_NOT_FOUND';"
                + "found.click();"
                + "return 'TO_SELECTED';"
                + "})();";

        evaluate(js, result -> {

            if (contains(result, "TO_SELECTED")) {

                handler.postDelayed(
                        this::fillJourneyDate,
                        STEP_DELAY
                );

            } else {
                fail("To station suggestion nahi mili. " + result);
            }
        });
    }

    private void fillJourneyDate() {

        String value = JSONObject.quote(date);

        String js =
                "(function(){"
                + "var e=document.querySelector('#jDate');"
                + "if(!e) return 'DATE_FIELD_NOT_FOUND';"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d || !d.set) return 'SETTER_NOT_FOUND';"
                + "e.focus();"
                + "d.set.call(e," + value + ");"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'DATE_FILLED';"
                + "})();";

        evaluate(js, result -> {

            if (contains(result, "DATE_FILLED")) {

                handler.postDelayed(
                        this::verifyJourneyFields,
                        STEP_DELAY
                );

            } else {
                fail("Journey Date fill nahi hui: " + result);
            }
        });
    }

    private void verifyJourneyFields() {

        String js =
                "(function(){"
                + "var a=document.querySelector('#origin');"
                + "var b=document.querySelector('#destination');"
                + "var c=document.querySelector('#jDate');"
                + "if(!a || !b || !c) return 'FIELD_MISSING';"
                + "if(!a.value || !b.value || !c.value)"
                + "return 'FIELD_EMPTY';"
                + "return 'FIELDS_FILLED';"
                + "})();";

        evaluate(js, result -> {

            if (contains(result, "FIELDS_FILLED")) {

                showMessage(
                        "From, To aur Date fill ho gaye. " +
                        "Class aur Quota manually check karein."
                );

                // Class aur Quota ko abhi automatically
                // select nahi kiya ja raha hai.
                // Search button bhi user manually click karega.

                stop();

                if (listener != null) {
                    listener.onJourneyCompleted();
                }

            } else {
                fail("Journey details verify nahi hui: " + result);
            }
        });
    }

    private void evaluate(
            String javascript,
            android.webkit.ValueCallback<String> callback
    ) {

        if (!running || webView == null) {
            return;
        }

        webView.evaluateJavascript(
                javascript,
                callback
        );
    }

    private boolean contains(
            String result,
            String expected
    ) {
        return result != null &&
                result.contains(expected);
    }

    private void showMessage(String message) {

        if (webView == null) {
            return;
        }

        Toast.makeText(
                webView.getContext(),
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void fail(String message) {

        running = false;
        completed = true;

        handler.removeCallbacksAndMessages(null);

        Log.e(TAG, message);

        if (listener != null) {
            listener.onJourneyError(message);
        }
    }

    public void stop() {

        running = false;

        handler.removeCallbacksAndMessages(null);

        Log.d(TAG, "Journey automation stopped");
    }
}
