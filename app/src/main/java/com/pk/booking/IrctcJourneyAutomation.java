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
    private static final long TYPE_WAIT = 2000L;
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
            fail("From ya To station khali hai.");
            return;
        }

        running = true;
        retryCount = 0;

        Log.d(TAG, "Login successful. Waiting 3 seconds.");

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
                + "var f=document.querySelector('#origin input')"
                + "||document.querySelector('input#origin');"
                + "var t=document.querySelector('#destination input')"
                + "||document.querySelector('input#destination');"
                + "if(!f){f=[...document.querySelectorAll('input')]"
                + ".find(e=>visible(e)&&/from|origin|boarding/i.test("
                + "(e.placeholder||'')+' '+e.id+' '+e.name));}"
                + "if(!t){t=[...document.querySelectorAll('input')]"
                + ".find(e=>visible(e)&&/to|destination|arrival/i.test("
                + "(e.placeholder||'')+' '+e.id+' '+e.name));}"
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

        String id = isFrom ? "origin" : "destination";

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
                + "var e=document.querySelector('#" + id + " input');"
                + "if(e&&visible(e))return e;"
                + "e=document.querySelector('input#" + id + "');"
                + "if(e&&visible(e))return e;"
                + "var inputs=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "return inputs.find(x=>new RegExp('"
                + pattern + "','i').test("
                + "(x.placeholder||'')+' '+"
                + "(x.getAttribute('aria-label')||'')+' '+"
                + "(x.name||'')+' '+x.id));"
                + "}";
    }

    private void fillStation(boolean isFrom) {

        if (!running) return;

        String station = isFrom ? from : to;

        Log.d(TAG,
                (isFrom ? "FROM" : "TO")
                + " station process started.");

        String clickJs =
                "(function(){"
                + getInputScript(isFrom)
                + "var e=findStationInput();"
                + "if(!e)return 'INPUT_NOT_FOUND';"
                + "e.scrollIntoView({block:'center'});"
                + "e.click();"
                + "e.focus();"
                + "return document.activeElement===e"
                + "?'CLICK_OK':'CLICK_FAILED';"
                + "})();";

        evaluate(clickJs, result -> {

            Log.d(TAG, "Station click: " + result);

            if (has(result, "CLICK_OK")) {

                handler.postDelayed(
                        () -> typeStation(isFrom, station),
                        300L
                );

            } else {

                fail(
                        (isFrom ? "From" : "To")
                        + " box par click nahi hua: " + result
                );
            }
        });
    }
    private void typeStation(
            boolean isFrom,
            String station
    ) {

        if (!running) return;

        String typeJs =
                "(function(){"
                + getInputScript(isFrom)
                + "var e=findStationInput();"
                + "if(!e)return 'INPUT_NOT_FOUND';"
                + "var code=" + JSONObject.quote(station) + ";"
                + "var descriptor=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!descriptor||!descriptor.set)"
                + "return 'SETTER_NOT_FOUND';"
                + "var setter=descriptor.set;"
                + "e.focus();"
                + "setter.call(e,'');"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "for(var i=0;i<code.length;i++){"
                + "var ch=code.charAt(i);"
                + "e.dispatchEvent(new KeyboardEvent('keydown',{"
                + "key:ch,bubbles:true,cancelable:true}));"
                + "setter.call(e,e.value+ch);"
                + "e.setSelectionRange(e.value.length,e.value.length);"
                + "e.dispatchEvent(new InputEvent('input',{"
                + "bubbles:true,inputType:'insertText',data:ch}));"
                + "e.dispatchEvent(new KeyboardEvent('keyup',{"
                + "key:ch,bubbles:true}));"
                + "}"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'TYPED:'+e.value;"
                + "})();";

        evaluate(typeJs, result -> {

            Log.d(TAG,
                    (isFrom ? "FROM" : "TO")
                    + " typing result: " + result);

            if (has(result, "TYPED:")) {

                retryCount = 0;

                Log.d(TAG, "Typing complete. Waiting 2 seconds.");

                handler.postDelayed(
                        () -> clickFirstSuggestion(isFrom),
                        TYPE_WAIT
                );

            } else {

                fail(
                        (isFrom ? "From" : "To")
                        + " typing failed: " + result
                );
            }
        });
    }

    private void clickFirstSuggestion(boolean isFrom) {

        if (!running) return;

        if (retryCount >= MAX_RETRIES) {
            fail(
                    (isFrom ? "From" : "To")
                    + " dropdown ka pehla option nahi mila."
            );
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

                + "var selectors=["
                + "'.p-autocomplete-panel .p-autocomplete-item',"
                + "'.p-autocomplete-items .p-autocomplete-item',"
                + "'.p-autocomplete-item',"
                + "'[role=listbox] [role=option]'"
                + "].join(',');"

                + "var options=[...document.querySelectorAll(selectors)]"
                + ".filter(visible);"

                + "if(options.length===0)return 'WAIT';"

                + "var first=options[0];"
                + "var label=(first.innerText||first.textContent||'').trim();"

                + "if(!label)return 'WAIT';"

                + "first.scrollIntoView({block:'nearest'});"

                + "first.dispatchEvent(new MouseEvent('mousedown',{"
                + "bubbles:true,cancelable:true,view:window}));"

                + "first.dispatchEvent(new MouseEvent('mouseup',{"
                + "bubbles:true,cancelable:true,view:window}));"

                + "first.click();"

                + "return 'FIRST_OPTION_CLICKED:'+label;"

                + "})();";

        evaluate(js, result -> {

            Log.d(TAG,
                    (isFrom ? "FROM" : "TO")
                    + " first option result: " + result);

            if (has(result, "FIRST_OPTION_CLICKED:")) {

                retryCount = 0;

                if (isFrom) {

                    Log.d(TAG,
                            "From selected. Waiting 2 seconds for To.");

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

                retry(() -> clickFirstSuggestion(isFrom));
            }
        });
    }

    private void verifyStations() {

        if (!running) return;

        String js =
                "(function(){"
                + getInputScript(true)
                + "var f=findStationInput();"
                + "var fromValue=f?(f.value||'').trim():'';"
                + getInputScript(false)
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

                + "var descriptor=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"

                + "if(!descriptor||!descriptor.set)"
                + "return 'DATE_SETTER_NOT_FOUND';"

                + "e.focus();"

                + "descriptor.set.call(e,"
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

        Log.d(TAG, "Journey automation completed.");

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

        Log.d(TAG, "Journey automation stopped.");
    }
}
