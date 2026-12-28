package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class IrctcJourneyAutomation {

    private static final String TAG = "PK_JOURNEY";

    private static final long LOGIN_WAIT = 3000L;
    private static final long RETRY_DELAY = 700L;
    private static final long TYPE_DELAY = 80L;

    private static final int MAX_RETRIES = 12;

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
    private String quota = "";
    private String travelClass = "";
    private String trainNumber = "";
    private String trainName = "";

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
            quota = journey.optString("quota", "").trim();
            travelClass = journey.optString("travelClass", "").trim();
            trainNumber = journey.optString("trainNumber", "").trim();
            trainName = journey.optString("trainName", "").trim();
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

        if (trainNumber.isEmpty()) {
            fail("Saved Train Number nahi mila.");
            return;
        }

        running = true;
        retryCount = 0;

        Log.d(TAG, "Journey automation starting.");

        handler.postDelayed(
                this::waitForStationFields,
                LOGIN_WAIT
        );
    }

    // --- Missing helpers added ---
    private void evaluate(String js, ValueCallback<String> callback) {
        if (webView == null) {
            if (callback != null) callback.onReceiveValue("");
            return;
        }
        webView.evaluateJavascript(js, callback);
    }

    private boolean has(String value, String token) {
        return value != null && value.contains(token);
    }

    private void retry(Runnable task) {
        handler.postDelayed(task, RETRY_DELAY);
    }

    private void fail(String message) {
        if (!running) return;
        running = false;
        Log.e(TAG, message);
        if (listener != null) listener.onJourneyError(message);
    }

    private void completeJourney() {
        if (!running) return;
        running = false;
        completed = true;
        Log.d(TAG, "Journey completed.");
        if (listener != null) listener.onJourneyCompleted();
    }

    private void waitForStationFields() {

        if (!running) return;

        String js =
                "(function(){"
                + "function v(e){"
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
                + ".find(e=>v(e)&&/from|origin|boarding/i.test("
                + "(e.placeholder||'')+' '+e.id+' '+e.name));}"
                + "if(!t){t=[...document.querySelectorAll('input')]"
                + ".find(e=>v(e)&&/to|destination|arrival/i.test("
                + "(e.placeholder||'')+' '+e.id+' '+e.name));}"
                + "return f&&t&&v(f)&&v(t)"
                + "?'FIELDS_READY':'WAIT';"
                + "})();";

        evaluate(js, result -> {

            if (has(result, "FIELDS_READY")) {
                retryCount = 0;
                fillStation(true);
            } else {
                retryCount++;
                if (retryCount >= MAX_RETRIES) {
                    fail("IRCTC From/To fields nahi mile.");
                } else {
                    retry(this::waitForStationFields);
                }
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

        String js =
                "(function(){"
                + getInputScript(isFrom)
                + "var e=findStationInput();"
                + "if(!e)return 'INPUT_NOT_FOUND';"
                + "e.scrollIntoView({block:'center'});"
                + "e.click();"
                + "e.focus();"
                + "return document.activeElement===e"
                + "?'FOCUSED':'FOCUS_FAILED';"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Station focus: " + result);

            if (has(result, "FOCUSED")) {
                handler.postDelayed(
                        () -> typeStation(isFrom, station, 0),
                        300L
                );
            } else {
                fail(
                        (isFrom ? "From" : "To")
                        + " field focus nahi hua: " + result
                );
            }
        });
    }

    private void typeStation(
            boolean isFrom,
            String station,
            int position
    ) {

        if (!running) return;

        if (position >= station.length()) {
            handler.postDelayed(
                    () -> clickMatchingSuggestion(isFrom, station),
                    500L
            );
            return;
        }

        String partial =
                station.substring(0, position + 1);

        String js =
                "(function(){"
                + getInputScript(isFrom)
                + "var e=findStationInput();"
                + "if(!e)return 'INPUT_NOT_FOUND';"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d||!d.set)return 'SETTER_NOT_FOUND';"
                + "e.focus();"
                + "d.set.call(e,"
                + JSONObject.quote(partial)
                + ");"
                + "e.dispatchEvent(new InputEvent('input',{"
                + "bubbles:true,inputType:'insertText',data:"
                + JSONObject.quote(
                        station.substring(position, position + 1)
                )
                + "}));"
                + "return 'TYPED:'+e.value;"
                + "})();";

        evaluate(js, result -> {

            if (!has(result, "TYPED:")) {
                fail(
                        (isFrom ? "From" : "To")
                        + " typing failed: " + result
                );
                return;
            }

            handler.postDelayed(
                    () -> typeStation(
                            isFrom,
                            station,
                            position + 1
                    ),
                    TYPE_DELAY
            );
        });
    }

    private void clickMatchingSuggestion(
            boolean isFrom,
            String station
    ) {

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
                + "var code="
                + JSONObject.quote(station)
                + ".trim().toUpperCase();"
                + "var selectors="
                + "'ul li,.dropdown-item,[role=option],"
                + ".p-autocomplete-item';"
                + "var items=[...document.querySelectorAll(selectors)]"
                + ".filter(visible);"
                + "var found=items.find(e=>{"
                + "var t=(e.innerText||e.textContent||'')"
                + ".trim().toUpperCase();"
                + "return t===code||t.startsWith(code+' ')"
                + "||t.includes('('+code+')');"
                + "});"
                + "if(!found)return 'SUGGESTION_WAIT';"
                + "found.scrollIntoView({block:'nearest'});"
                + "found.click();"
                + "return 'SELECTED:'+"
                + "(found.innerText||found.textContent||'').trim();"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Suggestion: " + result);

            if (has(result, "SELECTED:")) {

                retryCount = 0;

                if (isFrom) {
                    handler.postDelayed(
                            () -> fillStation(false),
                            1000L
                    );
                } else {
                    handler.postDelayed(
                            this::verifyStations,
                            800L
                    );
                }
            } else {
                retryCount++;
                if (retryCount >= MAX_RETRIES) {
                    fail(
                            (isFrom ? "From" : "To")
                            + " station dropdown mein matching option nahi mila."
                    );
                } else {
                    retry(
                            () -> clickMatchingSuggestion(
                                    isFrom,
                                    station
                            )
                    );
                }
            }
        });
    }

    private void verifyStations() {

        if (!running) return;

        String js =
                "(function(){"
                + getInputScript(true)
                + "var f=findStationInput();"
                + "var fv=f?(f.value||'').trim():'';"
                + getInputScript(false)
                + "var t=findStationInput();"
                + "var tv=t?(t.value||'').trim():'';"
                + "return 'FROM='+fv+';TO='+tv;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Station verification: " + result);

            if (result != null &&
                    result.contains("FROM=") &&
                    result.contains("TO=") &&
                    !result.contains("FROM=;") &&
                    !result.contains("TO=;")) {

                fillJourneyDate();

            } else {
                fail("From/To station verify nahi hue.");
            }
        });
    }

    private String getDateForIrctc() {

        try {
            SimpleDateFormat input =
                    new SimpleDateFormat("dd-MM-yyyy", Locale.US);
            input.setLenient(false);
            Date parsed = input.parse(date);
            if (parsed == null) return date;
            SimpleDateFormat output =
                    new SimpleDateFormat("dd/MM/yyyy", Locale.US);
            return output.format(parsed);
        } catch (ParseException e) {
            Log.e(TAG, "Date parse failed: " + date, e);
            return date;
        }
    }

    private void fillJourneyDate() {

        if (!running) return;

        final String irctcDate = getDateForIrctc();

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
                + "/date|journey|dd.mm.yyyy/i.test("
                + "(x.placeholder||'')+' '+x.id+' '+x.name));"
                + "}"
                + "if(!e)return 'DATE_FIELD_NOT_FOUND';"
                + "e.scrollIntoView({block:'center'});"
                + "e.focus();"
                + "var d=Object.getOwnPropertyDescriptor("
                + "HTMLInputElement.prototype,'value');"
                + "if(!d||!d.set)return 'DATE_SETTER_NOT_FOUND';"
                + "d.set.call(e,"
                + JSONObject.quote(irctcDate)
                + ");"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'DATE_FILLED:'+e.value;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Date fill result: " + result);

            if (has(result, "DATE_FILLED:")) {
                fillQuota();
            } else {
                fail("Journey date fill nahi hui: " + result);
            }
        });
    }

    private void fillQuota() {

        if (!running) return;

        if (quota.isEmpty()) {
            fillTravelClass();
            return;
        }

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
                + "var e=document.querySelector("
                + " 'select[id*=quota],select[formcontrolname*=quota]'"
                + ");"
                + "if(!e){"
                + "e=[...document.querySelectorAll('select')]"
                + ".find(x=>visible(x)&&"
                + "/quota/i.test(x.id+' '+x.name+' '+"
                + "(x.getAttribute('formcontrolname')||'')));"
                + "}"
                + "if(!e)return 'QUOTA_SELECT_NOT_FOUND';"
                + "var wanted="
                + JSONObject.quote(quota.toLowerCase())
                + ";"
                + "var options=[...e.options];"
                + "var o=options.find(x=>"
                + "(x.text||'').trim().toLowerCase()===wanted"
                + "||(x.value||'').trim().toLowerCase()===wanted);"
                + "if(!o){"
                + "o=options.find(x=>"
                + "(x.text||'').trim().toLowerCase().includes(wanted));"
                + "}"
                + "if(!o)return 'QUOTA_OPTION_NOT_FOUND';"
                + "e.value=o.value;"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'QUOTA_SELECTED:'+o.text;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Quota: " + result);

            if (has(result, "QUOTA_SELECTED:")) {
                fillTravelClass();
            } else {
                fail("Quota select nahi hua: " + result);
            }
        });
    }

    private void fillTravelClass() {

        if (!running) return;

        if (travelClass.isEmpty()) {
            clickSearchTrains();
            return;
        }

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
                + "var e=document.querySelector("
                + " 'select[id*=class],select[formcontrolname*=class]'"
                + ");"
                + "if(!e){"
                + "e=[...document.querySelectorAll('select')]"
                + ".find(x=>visible(x)&&"
                + "/class/i.test(x.id+' '+x.name+' '+"
                + "(x.getAttribute('formcontrolname')||'')));"
                + "}"
                + "if(!e)return 'CLASS_SELECT_NOT_FOUND';"
                + "var wanted="
                + JSONObject.quote(travelClass.toLowerCase())
                + ";"
                + "var shortCode=wanted.match(/\\(([a-z0-9]+)\\)/i);"
                + "var code=shortCode?shortCode[1]:wanted;"
                + "var options=[...e.options];"
                + "var o=options.find(x=>{"
                + "var t=(x.text||'').trim().toLowerCase();"
                + "var v=(x.value||'').trim().toLowerCase();"
                + "return t===wanted||v===wanted"
                + "||t.includes('('+code+')')"
                + "||v===code;"
                + "});"
                + "if(!o)return 'CLASS_OPTION_NOT_FOUND';"
                + "e.value=o.value;"
                + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                + "return 'CLASS_SELECTED:'+o.text;"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Class: " + result);

            if (has(result, "CLASS_SELECTED:")) {
                clickSearchTrains();
            } else {
                fail("Travel class select nahi hua: " + result);
            }
        });
    }

    // --- Fixed & completed clickSearchTrains ---
    private void clickSearchTrains() {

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
                + "var buttons=[...document.querySelectorAll("
                + "'button,[role=button],input[type=submit]')]"
                + ".filter(visible);"
                + "var b=buttons.find(e=>{"
                + "var t=(e.innerText||e.textContent||e.value||'')"
                + ".replace(/\\s+/g,' ').trim().toUpperCase();"
                + "return /SEARCH|FIND TRAINS/.test(t);"
                + "});"
                + "if(!b)return 'SEARCH_BUTTON_NOT_FOUND';"
                + "b.click();"
                + "return 'SEARCH_CLICKED';"
                + "})();";

        evaluate(js, result -> {

            Log.d(TAG, "Search: " + result);

            if (has(result, "SEARCH_CLICKED")) {
                handler.postDelayed(this::completeJourney, 1000L);
            } else {
                fail("Search button nahi mila: " + result);
            }
        });
    }
}  
