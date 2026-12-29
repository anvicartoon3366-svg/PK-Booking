package com.pk.booking;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import org.json.JSONObject;

import java.util.Locale;

public class IrctcJourneyAutomation {

    private static final String TAG = "PK_JOURNEY";
    private static final long LOGIN_WAIT = 5000L;
    private static final long RETRY_DELAY = 800L;
    private static final long TYPE_DELAY = 100L;
    private static final long MONTH_WAIT = 2000L;
    private static final int MAX_RETRIES = 15;

    public interface Listener {
        void onJourneyCompleted();
        void onJourneyError(String message);
    }

    private WebView webView;
    private JSONObject journey;
    private Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String from = "";
    private String to = "";
    private String date = "";
    private String quota = "";
    private String travelClass = "";
    private String trainNumber = "";

    private boolean running = false;
    private boolean completed = false;
    private int retryCount = 0;

    public IrctcJourneyAutomation(WebView webView, JSONObject journey, Listener listener) {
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
        }
    }

    public void start() {
        if (running || completed) return;
        if (webView == null) { fail("WebView nahi mila."); return; }
        if (from.isEmpty() || to.isEmpty()) { fail("From/To khali hai."); return; }
        if (trainNumber.isEmpty()) { fail("Train Number nahi mila."); return; }

        running = true;
        retryCount = 0;
        Log.d(TAG, "Journey automation starting...");
        handler.postDelayed(this::waitForFields, LOGIN_WAIT);
    }

    public void stop() {
        running = false;
        handler.removeCallbacksAndMessages(null);
    }

    public void reset() {
        stop();
        completed = false;
        retryCount = 0;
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
        if (listener != null) listener.onJourneyError(message);
    }

    private void complete() {
        if (!running) return;
        running = false;
        completed = true;
        Log.d(TAG, "Journey completed.");
        if (listener != null) listener.onJourneyCompleted();
    }

    private String inputFinder(boolean isFrom) {
        String id = isFrom ? "origin" : "destination";
        String pat = isFrom ? "from|origin|boarding" : "to|destination|arrival";
        return "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "function findInput(){"
                + "var e=document.querySelector('#" + id + " input')||document.querySelector('input#" + id + "');"
                + "if(e&&vis(e))return e;"
                + "var all=[...document.querySelectorAll('input')].filter(vis);"
                + "return all.find(x=>new RegExp('" + pat + "','i').test((x.placeholder||'')+' '+(x.getAttribute('aria-label')||'')+' '+(x.name||'')+' '+x.id));"
                + "}";
    }

    private void waitForFields() {
        if (!running) return;
        String js = "(function(){"
                + inputFinder(true)
                + "var f=findInput();"
                + inputFinder(false)
                + "var t=findInput();"
                + "return (f&&t)?'READY':'WAIT';"
                + "})();";

        eval(js, res -> {
            if (has(res, "READY")) {
                retryCount = 0;
                fillFrom();
            } else {
                retryCount++;
                if (retryCount >= MAX_RETRIES) fail("From/To fields nahi mile.");
                else handler.postDelayed(this::waitForFields, RETRY_DELAY);
            }
        });
    }

    private void fillFrom() {
        if (!running) return;
        String js = "(function(){"
                + inputFinder(true)
                + "var e=findInput();"
                + "if(!e)return 'NO_INPUT';"
                + "e.scrollIntoView({block:'center'});e.click();e.focus();"
                + "return document.activeElement===e?'FOCUSED':'FAILED';"
                + "})();";

        eval(js, res -> {
            if (has(res, "FOCUSED")) handler.postDelayed(() -> typeStation(true, from, 0), 300L);
            else fail("From focus failed: " + res);
        });
    }

    private void fillTo() {
        if (!running) return;
        String js = "(function(){"
                + inputFinder(false)
                + "var e=findInput();"
                + "if(!e)return 'NO_INPUT';"
                + "e.scrollIntoView({block:'center'});e.click();e.focus();"
                + "return document.activeElement===e?'FOCUSED':'FAILED';"
                + "})();";

        eval(js, res -> {
            if (has(res, "FOCUSED")) handler.postDelayed(() -> typeStation(false, to, 0), 300L);
            else fail("To focus failed: " + res);
        });
    }

    private void typeStation(boolean isFrom, String station, int pos) {
        if (!running) return;
        if (pos >= station.length()) {
            handler.postDelayed(() -> selectSuggestion(isFrom, station), 600L);
            return;
        }
        String partial = station.substring(0, pos + 1);
        String ch = station.substring(pos, pos + 1);
        String js = "(function(){"
                + inputFinder(isFrom)
                + "var e=findInput();if(!e)return 'NO_INPUT';"
                + "var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');"
                + "if(!d||!d.set)return 'NO_SET';"
                + "e.focus();"
                + "d.set.call(e," + JSONObject.quote(partial) + ");"
                + "e.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:" + JSONObject.quote(ch) + "}));"
                + "return 'OK:'+e.value;"
                + "})();";

        eval(js, res -> {
            if (!has(res, "OK:")) {
                fail("Typing failed: " + res);
                return;
            }
            handler.postDelayed(() -> typeStation(isFrom, station, pos + 1), TYPE_DELAY);
        });
    }

    private void selectSuggestion(boolean isFrom, String station) {
        if (!running) return;
        String js = "(function(){"
                + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var code=" + JSONObject.quote(station) + ".trim().toUpperCase();"
                + "var items=[...document.querySelectorAll('ul li,.dropdown-item,[role=option],mat-option')].filter(vis);"
                + "var found=items.find(e=>{"
                + "var t=(e.innerText||e.textContent||'').trim().toUpperCase();"
                + "return t===code||t.startsWith(code+' ')||t.includes('('+code+')')||t.includes(code);"
                + "});"
                + "if(!found)return 'WAIT_SUGGESTION';"
                + "found.scrollIntoView({block:'nearest'});found.click();"
                + "return 'SELECTED';"
                + "})();";

        eval(js, res -> {
            if (has(res, "SELECTED")) {
                retryCount = 0;
                if (isFrom) handler.postDelayed(this::fillTo, 1000L);
                else handler.postDelayed(this::fillDate, 800L);
            } else {
                retryCount++;
                if (retryCount >= MAX_RETRIES) fail("Suggestion match nahi mila: " + station);
                else handler.postDelayed(() -> selectSuggestion(isFrom, station), RETRY_DELAY);
            }
        });
    }

    private void fillDate() {
        if (!running) return;

        String formattedDate = date.replace("-", "/");
        try {
            String[] parts = date.replace("/", "-").split("-");
            if (parts.length == 3) {
                formattedDate = String.format(Locale.US, "%02d/%02d/%s",
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        parts[2]);
            }
        } catch (Exception ignored) {}

        final String fDate = formattedDate;

        String openCal =
                "(function(){"
                + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var dateInputs=[...document.querySelectorAll('input')].filter(vis).filter(x=>/dd.mm.yyyy|date|journey/i.test((x.placeholder||'')+' '+x.id+' '+x.name));"
                + "var trigger=dateInputs[0];"
                + "if(!trigger){"
                + "var label=[...document.querySelectorAll('*')].find(x=>vis(x)&&(x.innerText||'').trim().toLowerCase().includes('dd/mm/yyyy'));"
                + "if(label)trigger=label.parentElement;"
                + "}"
                + "if(!trigger)return 'NO_DATE_FIELD';"
                + "trigger.scrollIntoView({block:'center'});"
                + "trigger.click();"
                + "trigger.focus();"
                + "return 'CAL_OPENED';"
                + "})();";

        eval(openCal, res -> {
            if (!has(res, "CAL_OPENED")) {
                fail("Date field click nahi hua: " + res);
                return;
            }
            handler.postDelayed(() -> navigateAndPickDate(0, fDate), 600L);
        });
    }

    private void navigateAndPickDate(int step, String formattedDate) {
        if (!running) return;
        if (step > 12) {
            fail("Calendar mein target month nahi mila.");
            return;
        }

        int targetDay = 1, targetMonth = 1, targetYear = 2026;
        try {
            String[] parts = date.replace("/", "-").split("-");
            if (parts.length == 3) {
                targetDay = Integer.parseInt(parts[0]);
                targetMonth = Integer.parseInt(parts[1]);
                targetYear = Integer.parseInt(parts[2]);
            }
        } catch (Exception e) {
            fail("Date parse nahi hui: " + date);
            return;
        }

        final int fDay = targetDay;
        final int fMonth = targetMonth;
        final int fYear = targetYear;

        String js =
                "(function(){"
                + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var cal=[...document.querySelectorAll('div,section,table')].find(x=>vis(x)&&/january|february|march|april|may|june|july|august|september|october|november|december/i.test(x.innerText||'')&&(x.innerText||'').includes('Su'));"
                + "if(!cal)return 'NO_CALENDAR';"
                + "var text=(cal.innerText||'').toLowerCase();"
                + "var months=['january','february','march','april','may','june','july','august','september','october','november','december'];"
                + "var curMonth=months.findIndex(m=>text.includes(m));"
                + "var yearMatch=text.match(/20\\d{2}/);"
                + "var curYear=yearMatch?parseInt(yearMatch[0]):2026;"
                + "if(curMonth===-1)return 'MONTH_NOT_FOUND';"
                + "var targetMonth=" + (fMonth - 1) + ";"
                + "var targetYear=" + fYear + ";"
                + "if(curYear===targetYear&&curMonth===targetMonth){"
                + "var cells=[...cal.querySelectorAll('button,td,div,span,a')].filter(vis).filter(x=>{"
                + "var t=(x.innerText||'').trim();"
                + "return /^\\d{1,2}$/.test(t)&&parseInt(t)===" + fDay + ";"
                + "});"
                + "if(!cells.length)return 'DAY_NOT_FOUND';"
                + "var cell=cells.find(x=>{"
                + "var cl=(x.className||'').toString().toLowerCase();"
                + "var pe=getComputedStyle(x).pointerEvents;"
                + "return !cl.match(/disabled|muted|other-month/)&&pe!=='none';"
                + "});"
                + "if(!cell)cell=cells[cells.length-1];"
                + "cell.scrollIntoView({block:'center'});"
                + "var target=cell.querySelector('button,span,a')||cell;"
                + "var rect=target.getBoundingClientRect();"
                + "var cx=rect.left+rect.width/2;"
                + "var cy=rect.top+rect.height/2;"
                + "var opts={bubbles:true,cancelable:true,view:window,clientX:cx,clientY:cy};"
                + "target.dispatchEvent(new PointerEvent('pointerdown',opts));"
                + "target.dispatchEvent(new MouseEvent('mousedown',opts));"
                + "target.dispatchEvent(new PointerEvent('pointerup',opts));"
                + "target.dispatchEvent(new MouseEvent('mouseup',opts));"
                + "target.dispatchEvent(new MouseEvent('click',opts));"
                + "if(target.click)target.click();"
                + "if(cell!==target&&cell.click)cell.click();"
                + "return 'DATE_PICKED';"
                + "}"
                + "var nextArrow=curYear<targetYear||(curYear===targetYear&&curMonth<targetMonth);"
                + "if(!nextArrow)return 'DATE_OUT_OF_RANGE';"
                + "var arrow=[...cal.querySelectorAll('button,span,div,a')].filter(vis).find(x=>{"
                + "var t=(x.innerText||'').trim();"
                + "return t==='>'||t==='›'||t==='→'||/next/i.test(x.getAttribute('aria-label')||x.className||'');"
                + "});"
                + "if(!arrow)return 'NEXT_ARROW_NOT_FOUND';"
                + "arrow.click();"
                + "return 'MONTH_CLICKED';"
                + "})();";

        eval(js, res -> {
            if (has(res, "DATE_PICKED")) {
                handler.postDelayed(() -> verifyAndFallbackDate(formattedDate), 600L);
            } else if (has(res, "MONTH_CLICKED")) {
                handler.postDelayed(() -> navigateAndPickDate(step + 1, formattedDate), MONTH_WAIT);
            } else {
                fail("Calendar date pick failed: " + res);
            }
        });
    }

    private void verifyAndFallbackDate(String formattedDate) {
        if (!running) return;

        String checkJs =
                "(function(){"
                + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var e=document.querySelector('#jDate')||[...document.querySelectorAll('input')].find(x=>vis(x)&&/date|journey|dd.mm.yyyy/i.test((x.placeholder||'')+' '+x.id+' '+x.name));"
                + "if(!e)return 'NO_DATE';"
                + "return 'VAL:'+(e.value||'');"
                + "})();";

        eval(checkJs, res -> {
            if (has(res, "VAL:" + formattedDate)) {
                handler.postDelayed(this::fillClassAndQuota, 500L);
                return;
            }

            String setJs =
                    "(function(){"
                    + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                    + "var e=document.querySelector('#jDate')||[...document.querySelectorAll('input')].find(x=>vis(x)&&/date|journey|dd.mm.yyyy/i.test((x.placeholder||'')+' '+x.id+' '+x.name));"
                    + "if(!e)return 'NO_DATE';"
                    + "e.focus();"
                    + "var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');"
                    + "if(!d||!d.set)return 'NO_SET';"
                    + "e.removeAttribute('readonly');"
                    + "e.removeAttribute('disabled');"
                    + "d.set.call(e," + JSONObject.quote(formattedDate) + ");"
                    + "e.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:" + JSONObject.quote(formattedDate) + "}));"
                    + "e.dispatchEvent(new Event('change',{bubbles:true}));"
                    + "e.dispatchEvent(new Event('blur',{bubbles:true}));"
                    + "return 'FALLBACK_SET:'+e.value;"
                    + "})();";

            eval(setJs, r2 -> {
                if (has(r2, "FALLBACK_SET:")) {
                    handler.postDelayed(this::fillClassAndQuota, 500L);
                } else {
                    fail("Date set nahi hui: " + r2);
                }
            });
        });
    }

    private void fillClassAndQuota() {
        clickSearch();
    }

    private void clickSearch() {
        if (!running) return;
        String js = "(function(){"
                + "function vis(e){if(!e)return false;var r=e.getBoundingClientRect();var s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                + "var btns=[...document.querySelectorAll('button,[role=button],input[type=submit]')].filter(vis);"
                + "var b=btns.find(e=>/SEARCH|FIND TRAINS|SUBMIT/i.test((e.innerText||e.textContent||e.value||'').trim()));"
                + "if(!b)return 'NO_BUTTON';"
                + "b.scrollIntoView({block:'center'});b.click();"
                + "return 'SEARCH_OK';"
                + "})();";

        eval(js, res -> {
            if (has(res, "SEARCH_OK")) handler.postDelayed(this::complete, 1000L);
            else fail("Search button nahi mila: " + res);
        });
    }
}
