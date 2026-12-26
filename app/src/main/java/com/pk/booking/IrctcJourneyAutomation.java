package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONObject;

public class IrctcJourneyAutomation {

    private static final String TAG = "PK_JOURNEY";
    private static final long RETRY_DELAY = 700L;
    private static final int MAX_RETRIES = 20;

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

        if (from.isEmpty() || to.isEmpty() || date.isEmpty()) {
            fail("From, To ya Date khali hai.");
            return;
        }

        running = true;
        retryCount = 0;

        Log.d(TAG, "Journey automation started");

        waitForJourneyFields();
    }

    private void waitForJourneyFields() {

        if (!running) return;

        if (retryCount >= MAX_RETRIES) {
            fail("IRCTC station fields nahi mile.");
            return;
        }

        retryCount++;

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "var a=document.querySelector('#origin');"
                + "var b=document.querySelector('#destination');"
                + "if(a&&b&&visible(a)&&visible(b))return 'READY';"
                + "var inputs=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "var f=inputs.find(e=>"
                + "/from|origin|boarding/i.test("
                + "(e.placeholder||'')+' '+"
                + "(e.getAttribute('aria-label')||'')+' '+e.id));"
                + "var t=inputs.find(e=>"
                + "/to|destination|arrival/i.test("
                + "(e.placeholder||'')+' '+"
                + "(e.getAttribute('aria-label')||'')+' '+e.id));"
                + "return f&&t?'READY':'WAIT';"
                + "})();";

        evaluate(js, result -> {

            if (has(result, "READY")) {
                retryCount = 0;
                fillStation(true);
            } else {
                handler.postDelayed(
                        this::waitForJourneyFields,
                        RETRY_DELAY
                );
            }
        });
    }

    private String getStationFieldSelector(boolean isFrom) {
        return isFrom ? "#origin" : "#destination";
    }

    private String getStationFallbackPattern(boolean isFrom) {
        return isFrom
                ? "from|origin|boarding"
                : "to|destination|arrival";
    }
    private void fillStation(boolean isFrom) {

        if (!running) return;

        String stationCode = isFrom ? from : to;

        String safeValue = JSONObject.quote(stationCode);

        String selector = JSONObject.quote(
                getStationFieldSelector(isFrom)
        );

        String pattern = getStationFallbackPattern(isFrom);

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "var e=document.querySelector(" + selector + ");"
                + "if(!e||!visible(e)){"
                + "var inputs=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "e=inputs.find(x=>/"
                + pattern
                + "/i.test((x.placeholder||'')+' '+"
                + "(x.getAttribute('aria-label')||'')+' '+x.id));"
                + "}"
                + "if(!e)return 'FIELD_NOT_FOUND';"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d||!d.set)return 'SETTER_MISSING';"
                + "e.focus();"
                + "d.set.call(e," + safeValue + ");"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "e.dispatchEvent(new KeyboardEvent('keyup',"
                + "{bubbles:true,key:'b'}));"
                + "return 'FILLED';"
                + "})();";

        evaluate(js, result -> {

            if (has(result, "FILLED")) {
                retryCount = 0;

                waitForSuggestion(isFrom);

            } else {
                fail(
                        (isFrom ? "From" : "To")
                        + " field nahi mila: " + result
                );
            }
        });
    }

    private void waitForSuggestion(boolean isFrom) {

        if (!running) return;

        if (retryCount >= MAX_RETRIES) {
            fail(
                    (isFrom ? "From" : "To")
                    + " station ki dropdown suggestion nahi mili."
            );
            return;
        }

        retryCount++;

        String fieldSelector = JSONObject.quote(
                getStationFieldSelector(isFrom)
        );

        String js =
                "(function(){"

                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"

                + "var input=document.querySelector("
                + fieldSelector + ");"

                + "if(!input){"
                + "var inputs=[...document.querySelectorAll('input')];"
                + "input=inputs.find(e=>e===document.activeElement);"
                + "}"

                + "if(!input)return 'INPUT_NOT_FOUND';"

                + "var ir=input.getBoundingClientRect();"

                + "var selectors="
                + "'[role=option],mat-option,li,"
                + ".ui-autocomplete li,.ng-option,"
                + "[id*=option],[class*=suggestion]';"

                + "var items=[...document.querySelectorAll(selectors)];"

                + "items=items.filter(e=>{"
                + "if(!visible(e))return false;"
                + "var r=e.getBoundingClientRect();"
                + "var t=(e.innerText||e.textContent||'').trim();"
                + "return t.length>1&&t.length<120"
                + "&&r.top>=ir.bottom-5;"
                + "});"

                + "if(items.length===0)return 'WAIT';"

                + "var first=items[0];"
                + "first.scrollIntoView({block:'nearest'});"
                + "first.click();"

                + "return 'SELECTED:'+"
                + "(first.innerText||first.textContent||'').trim();"

                + "})();";

        evaluate(js, result -> {

            if (has(result, "SELECTED:")) {

                Log.d(TAG, "Station selected: " + result);

                retryCount = 0;

                if (isFrom) {

                    handler.postDelayed(
                            () -> fillStation(false),
                            1200L
                    );

                } else {

                    handler.postDelayed(
                            this::fillJourneyDate,
                            1200L
                    );
                }

            } else {

                handler.postDelayed(
                        () -> waitForSuggestion(isFrom),
                        RETRY_DELAY
                );
            }
        });
    }

    private void fillJourneyDate() {

        if (!running) return;

        String safeDate = JSONObject.quote(date);

        String js =
                "(function(){"
                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"
                + "var e=document.querySelector('#jDate');"
                + "if(!e){"
                + "var inputs=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "e=inputs.find(x=>"
                + "/date|journey/i.test("
                + "(x.placeholder||'')+' '+x.id));"
                + "}"
                + "if(!e)return 'DATE_NOT_FOUND';"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d||!d.set)return 'SETTER_MISSING';"
                + "e.focus();"
                + "d.set.call(e," + safeDate + ");"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'DATE_FILLED';"
                + "})();";

        evaluate(js, result -> {

            if (has(result, "DATE_FILLED")) {

                handler.postDelayed(
                        this::verifyFields,
                        1000L
                );

            } else {
                fail("Date field nahi mila: " + result);
            }
        });
    }
    private void verifyFields() {

        if (!running) return;

        String js =
                "(function(){"

                + "function visible(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0&&"
                + "s.display!=='none'&&s.visibility!=='hidden';"
                + "}"

                + "function findField(selector,pattern){"
                + "var e=document.querySelector(selector);"
                + "if(e&&visible(e))return e;"
                + "var inputs=[...document.querySelectorAll('input')]"
                + ".filter(visible);"
                + "return inputs.find(x=>/"
                + "' + pattern + '"
                + "/i.test((x.placeholder||'')+' '+"
                + "(x.getAttribute('aria-label')||'')+' '+x.id));"
                + "}"

                + "var a=findField('#origin','from|origin|boarding');"
                + "var b=findField('#destination','to|destination|arrival');"
                + "var c=document.querySelector('#jDate');"

                + "function val(e){return e?(e.value||'').trim():'';}"

                + "return 'FROM='+val(a)"
                + "+';TO='+val(b)"
                + "+';DATE='+val(c);"

                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Journey verification: " + result);

            if (result != null
                    && result.contains("FROM=")
                    && result.contains("TO=")
                    && result.contains("DATE=")
                    && !result.contains("FROM=;")
                    && !result.contains("TO=;")
                    && !result.contains("DATE=;")) {

                complete();

            } else {

                fail(
                        "From, To ya Date verify nahi hua. "
                        + "IRCTC screen manually check karein."
                );
            }
        });
    }

    private void evaluate(
            String javascript,
            ValueCallback<String> callback
    ) {

        if (!running || webView == null) return;

        webView.evaluateJavascript(
                javascript,
                callback
        );
    }

    private boolean has(String result, String expected) {
        return result != null && result.contains(expected);
    }

    private void complete() {

        if (!running) return;

        running = false;
        completed = true;

        handler.removeCallbacksAndMessages(null);

        Toast.makeText(
                webView.getContext(),
                "Journey details verify ho gayi. "
                + "Class aur Quota check karke Search manually karein.",
                Toast.LENGTH_LONG
        ).show();

        if (listener != null) {
            listener.onJourneyCompleted();
        }

        Log.d(TAG, "Journey completed");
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
