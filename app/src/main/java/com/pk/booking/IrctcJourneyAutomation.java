package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import org.json.JSONObject;

public class IrctcJourneyAutomation {

    private static final String TAG = "PK_JOURNEY";

    private static final long LOGIN_WAIT = 3000L;
    private static final long BETWEEN_STATIONS_WAIT = 2000L;
    private static final long RETRY_DELAY = 700L;

    private static final int MAX_RETRIES = 30;

    public interface Listener {
        void onJourneyCompleted();
        void onJourneyError(String message);
    }

    private final WebView webView;
    private final JSONObject journey;
    private final Listener listener;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String from = "";
    private String to = "";
    private String date = "";

    private boolean running;
    private boolean completed;

    private int retryCount;

    public IrctcJourneyAutomation(
            WebView webView,
            JSONObject journey,
            Listener listener
    ) {
        this.webView = webView;
        this.journey = journey;
        this.listener = listener;

        if (journey != null) {
            from = journey.optString("from", "").trim();
            to = journey.optString("to", "").trim();
            date = journey.optString("date", "").trim();
        }
    }

    public void start() {

        if (running || completed) return;

        if (webView == null) {
            fail("WebView nahi mila.");
            return;
        }

        if (from.isEmpty() || to.isEmpty()) {
            fail("From ya To station khali hai.");
            return;
        }

        running = true;
        retryCount = 0;

        Log.d(TAG, "Login ke baad 3 second wait.");

        handler.postDelayed(
                this::waitForStationFields,
                LOGIN_WAIT
        );
    }

    private void waitForStationFields() {

        if (!running) return;

        if (retryCount >= MAX_RETRIES) {
            fail("IRCTC ke From aur To fields nahi mile.");
            return;
        }

        retryCount++;

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0"
                + "&&s.display!=='none'"
                + "&&s.visibility!=='hidden';"
                + "}"
                + "var f=document.querySelector('#origin input');"
                + "var t=document.querySelector('#destination input');"
                + "if(!f){"
                + "f=[...document.querySelectorAll('input')]"
                + ".find(e=>visible(e)&&"
                + "/from|origin/i.test("
                + "(e.placeholder||'')+' '+e.id+' '+"
                + "(e.getAttribute('aria-label')||'')));"
                + "}"
                + "if(!t){"
                + "t=[...document.querySelectorAll('input')]"
                + ".find(e=>visible(e)&&"
                + "/to|destination/i.test("
                + "(e.placeholder||'')+' '+e.id+' '+"
                + "(e.getAttribute('aria-label')||'')));"
                + "}"
                + "return f&&t&&visible(f)&&visible(t)"
                + "?'FIELDS_READY':'WAIT';"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Station fields: " + result);

            if (has(result, "FIELDS_READY")) {
                retryCount = 0;
                fillStation(true);
            } else {
                retry(this::waitForStationFields);
            }
        });
    }

    private String getInputScript(boolean isFrom) {

        String selector = isFrom
                ? "#origin input"
                : "#destination input";

        String pattern = isFrom
                ? "from|origin|boarding"
                : "to|destination|arrival";

        return
                "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0"
                + "&&s.display!=='none'"
                + "&&s.visibility!=='hidden';"
                + "}"
                + "function findStationInput(){"
                + "var e=document.querySelector('"
                + selector + "');"
                + "if(e&&visible(e))return e;"
                + "var a=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "return a.find(x=>new RegExp('"
                + pattern + "','i').test("
                + "(x.placeholder||'')+' '+x.id+' '+"
                + "(x.getAttribute('aria-label')||'')+' '+"
                + "(x.name||'')));"
                + "}";
}
    private void fillStation(boolean isFrom) {

        if (!running) return;

        String station = isFrom ? from : to;

        String js =
                "(function(){"
                + getInputScript(isFrom)
                + "var e=findStationInput();"
                + "if(!e)return 'INPUT_NOT_FOUND';"

                + "e.scrollIntoView({block:'center'});"
                + "e.click();"
                + "e.focus();"

                + "var setter=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value').set;"

                + "setter.call(e," + JSONObject.quote(station) + ");"

                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"

                + "return 'CODE_ENTERED:'+e.value;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Station entered: " + result);

            if (has(result, "CODE_ENTERED:")) {
                retryCount = 0;
                waitForStationSuggestion(isFrom);
            } else {
                fail(
                        (isFrom ? "From" : "To")
                        + " field fill nahi hua: " + result
                );
            }
        });
    }

    private void waitForStationSuggestion(boolean isFrom) {

        if (!running) return;

        if (retryCount >= MAX_RETRIES) {
            fail(
                    (isFrom ? "From" : "To")
                    + " station dropdown nahi aayi."
            );
            return;
        }

        retryCount++;

        String expected = isFrom ? from : to;

        String js =
                "(function(){"

                + getInputScript(isFrom)

                + "var input=findStationInput();"
                + "if(!input)return 'INPUT_NOT_FOUND';"

                + "var wanted="
                + JSONObject.quote(expected.toLowerCase())
                + ";"

                + "var selectors=["
                + "'[role=listbox] [role=option]',"
                + "'[role=option]',"
                + "'.ui-autocomplete-items li',"
                + "'.ng-dropdown-panel .ng-option',"
                + "'.ui-dropdown-item',"
                + "'mat-option'"
                + "].join(',');"

                + "var options=[...document.querySelectorAll(selectors)];"

                + "function visible(e){"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0"
                + "&&s.display!=='none'"
                + "&&s.visibility!=='hidden';"
                + "}"

                + "options=options.filter(e=>visible(e));"

                + "var exact=options.find(e=>{"
                + "var text=(e.innerText||e.textContent||'')"
                + ".toLowerCase().replace(/\\s+/g,' ').trim();"
                + "return text===wanted || "
                + "text.startsWith(wanted+' ') || "
                + "text.includes('('+wanted+')');"
                + "});"

                + "if(!exact)return 'WAIT';"

                + "exact.scrollIntoView({block:'nearest'});"
                + "exact.click();"

                + "return 'STATION_SELECTED:'"
                + "+(exact.innerText||exact.textContent||'');"

                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Dropdown selection: " + result);

            if (has(result, "STATION_SELECTED:")) {

                retryCount = 0;

                if (isFrom) {

                    Log.d(TAG,
                            "From selected. Waiting 2 seconds.");

                    handler.postDelayed(
                            () -> fillStation(false),
                            BETWEEN_STATIONS_WAIT
                    );

                } else {

                    handler.postDelayed(
                            this::verifyStations,
                            1000L
                    );
                }

            } else {
                retry(() ->
                        waitForStationSuggestion(isFrom));
            }
        });
    }

    private void verifyStations() {

        if (!running) return;

        String js =
                "(function(){"
                + getInputScript(true)
                + "var f=findStationInput();"
                + getInputScript(false)
                + "var t=findStationInput();"

                + "return 'FROM='+(f?f.value:'')"
                + "+';TO='+(t?t.value:'');"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Final station verification: " + result);

            if (result != null
                    && result.contains("FROM=")
                    && result.contains("TO=")
                    && !result.contains("FROM=;")
                    && !result.contains("TO=;")) {

                if (date.isEmpty()) {
                    complete();
                } else {
                    fillJourneyDate();
                }

            } else {
                fail("From/To station verify nahi hue.");
            }
        });
    }
    private void fillJourneyDate() {

        if (!running) return;

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0"
                + "&&s.display!=='none'"
                + "&&s.visibility!=='hidden';"
                + "}"

                + "var e=document.querySelector('#jDate');"

                + "if(!e){"
                + "e=[...document.querySelectorAll('input')]"
                + ".find(x=>visible(x)&&"
                + "/date|journey/i.test("
                + "(x.placeholder||'')+' '+x.id));"
                + "}"

                + "if(!e)return 'DATE_FIELD_NOT_FOUND';"

                + "var setter=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value').set;"

                + "setter.call(e,"
                + JSONObject.quote(date)
                + ");"

                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"

                + "return 'DATE_FILLED:'+e.value;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Date result: " + result);

            if (has(result, "DATE_FILLED:")) {
                complete();
            } else {
                fail("Date fill nahi hui: " + result);
            }
        });
    }

    private void retry(Runnable task) {

        if (!running) return;

        handler.postDelayed(task, RETRY_DELAY);
    }

    private void evaluate(
            String javascript,
            ValueCallback<String> callback
    ) {

        if (!running || webView == null) return;

        webView.evaluateJavascript(javascript, callback);
    }

    private boolean has(
            String result,
            String expected
    ) {

        return result != null
                && result.contains(expected);
    }

    private void complete() {

        if (!running) return;

        running = false;
        completed = true;

        handler.removeCallbacksAndMessages(null);

        Log.d(TAG, "Journey automation completed");

        if (listener != null) {
            listener.onJourneyCompleted();
        }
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
