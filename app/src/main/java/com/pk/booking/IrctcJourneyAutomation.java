package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import org.json.JSONObject;

public class IrctcJourneyAutomation {

    private static final String TAG = "PK_JOURNEY";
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

    private boolean running = false;
    private boolean completed = false;

    private int retryCount = 0;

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
            fail("From ya To station code khali hai.");
            return;
        }

        running = true;
        retryCount = 0;

        Log.d(TAG, "Starting station selection");
        waitForStationFields();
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
                + "function find(pattern,id){"
                + "var e=document.querySelector(id);"
                + "if(e&&visible(e))return e;"
                + "var a=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "return a.find(x=>new RegExp(pattern,'i').test("
                + "(x.placeholder||'')+' '+"
                + "(x.getAttribute('aria-label')||'')+' '+"
                + "(x.name||'')+' '+x.id));"
                + "}"
                + "var f=find('from|origin|boarding','#origin');"
                + "var t=find('to|destination|arrival','#destination');"
                + "return f&&t?'FIELDS_READY':'WAIT';"
                + "})();";

        evaluate(js, result -> {
            if (has(result, "FIELDS_READY")) {
                retryCount = 0;
                fillStation(true);
            } else {
                retry(this::waitForStationFields);
            }
        });
    }

    private String stationFieldScript(boolean isFrom) {

        String id = isFrom ? "#origin" : "#destination";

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
                + "var e=document.querySelector('" + id + "');"
                + "if(e&&visible(e))return e;"
                + "var a=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "return a.find(x=>new RegExp('" + pattern + "','i')"
                + ".test((x.placeholder||'')+' '+"
                + "(x.getAttribute('aria-label')||'')+' '+"
                + "(x.name||'')+' '+x.id));"
                + "}";
}
    private void fillStation(boolean isFrom) {

        if (!running) return;

        String code = isFrom ? from : to;

        String js =
                "(function(){"
                + stationFieldScript(isFrom)
                + "var e=findStationInput();"
                + "if(!e)return 'INPUT_NOT_FOUND';"
                + "var value=" + JSONObject.quote(code) + ";"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d||!d.set)return 'SETTER_NOT_FOUND';"
                + "e.scrollIntoView({block:'center'});"
                + "e.click();"
                + "e.focus();"
                + "d.set.call(e,value);"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "e.dispatchEvent(new KeyboardEvent('keydown',"
                + "{key:'u',bubbles:true}));"
                + "e.dispatchEvent(new KeyboardEvent('keyup',"
                + "{key:'u',bubbles:true}));"
                + "return 'CODE_ENTERED:'+e.value;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Station code entered: " + result);

            if (has(result, "CODE_ENTERED:")) {
                retryCount = 0;
                waitForFirstSuggestion(isFrom);
            } else {
                fail(
                        (isFrom ? "From" : "To")
                        + " field mein code nahi dala: " + result
                );
            }
        });
    }

    private void waitForFirstSuggestion(boolean isFrom) {

        if (!running) return;

        if (retryCount >= MAX_RETRIES) {
            fail(
                    (isFrom ? "From" : "To")
                    + " station dropdown nahi aayi."
            );
            return;
        }

        retryCount++;

        String js =
                "(function(){"
                + stationFieldScript(isFrom)

                + "var input=findStationInput();"
                + "if(!input)return 'INPUT_NOT_FOUND';"

                + "var rect=input.getBoundingClientRect();"

                + "var selectors=["
                + "'ul.ui-autocomplete-items li',"
                + "'.ui-autocomplete li',"
                + "[role='listbox'] [role='option'],"
                + "[role='option'],"
                + ".ng-dropdown-panel .ng-option,"
                + "mat-option"
                + "].join(',');"

                + "var options=[...document.querySelectorAll(selectors)];"

                + "function visible(e){"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0"
                + "&&s.display!=='none'"
                + "&&s.visibility!=='hidden';"
                + "}"

                + "options=options.filter(e=>{"
                + "if(!visible(e))return false;"
                + "var r=e.getBoundingClientRect();"
                + "var text=(e.innerText||e.textContent||'').trim();"
                + "return text.length>1"
                + "&&r.top>=rect.bottom-8;"
                + "});"

                + "if(options.length===0)return 'WAIT';"

                + "var first=options[0];"
                + "var text=(first.innerText||first.textContent||'')"
                + ".trim();"

                + "first.scrollIntoView({block:'nearest'});"

                + "first.dispatchEvent(new MouseEvent('mousedown',"
                + "{bubbles:true,cancelable:true,view:window}));"

                + "first.dispatchEvent(new MouseEvent('mouseup',"
                + "{bubbles:true,cancelable:true,view:window}));"

                + "first.click();"

                + "return 'OPTION_CLICKED:'+text;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Dropdown result: " + result);

            if (has(result, "OPTION_CLICKED:")) {

                retryCount = 0;

                if (isFrom) {
                    handler.postDelayed(
                            () -> fillStation(false),
                            1200L
                    );
                } else {
                    handler.postDelayed(
                            this::verifyStations,
                            1200L
                    );
                }

            } else {
                // FIX: boolean parameter is passed correctly.
                retry(() -> waitForFirstSuggestion(isFrom));
            }
        });
    }

    private void verifyStations() {

        if (!running) return;

        String js =
                "(function(){"
                + stationFieldScript(true)
                + "var f=findStationInput();"
                + "var fromValue=f?(f.value||'').trim():'';"

                + stationFieldScript(false)
                + "var t=findStationInput();"
                + "var toValue=t?(t.value||'').trim():'';"

                + "return 'FROM='+fromValue+';TO='+toValue;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Station verification: " + result);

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
                fail(
                        "Station selection verify nahi hua. "
                        + "IRCTC screen manually check karein."
                );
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
                + "var a=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "e=a.find(x=>/date|journey/i.test("
                + "(x.placeholder||'')+' '+x.id));"
                + "}"
                + "if(!e)return 'DATE_FIELD_NOT_FOUND';"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d||!d.set)return 'DATE_SETTER_NOT_FOUND';"
                + "e.focus();"
                + "d.set.call(e," + JSONObject.quote(date) + ");"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'DATE_FILLED:'+e.value;"
                + "})();";

        evaluate(js, result -> {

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

    private boolean has(String result, String expected) {
        return result != null && result.contains(expected);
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
