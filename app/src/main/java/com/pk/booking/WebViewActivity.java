
package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";
    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private static final int RETRY_DELAY = 1800;
    private static final int MAX_ATTEMPTS = 100;

    private WebView webView;
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";
    private String fromStation = "";
    private String toStation = "";
    private String journeyDate = "";

    private boolean englishDone = false;
    private boolean profileDone = false;
    private boolean loginMenuDone = false;
    private boolean loginFilled = false;
    private boolean signInClicked = false;
    private boolean watcherStarted = false;
    private boolean journeyStarted = false;
    private boolean actionRunning = false;

    private int attempts = 0;

    private final Runnable loginWatcher = new Runnable() {
        @Override
        public void run() {

            if (webView == null || isFinishing() ||
                    signInClicked || actionRunning) {
                return;
            }

            if (attempts >= MAX_ATTEMPTS) {
                showMessage(
                        "Automatic process ruk gaya. " +
                        "IRCTC screen manually check karein."
                );
                return;
            }

            attempts++;

            if (!englishDone) {
                clickEnglish();
            } else if (!profileDone) {
                clickProfileIcon();
            } else if (!loginMenuDone) {
                clickLoginMenu();
            } else if (!loginFilled) {
                fillLoginDetails();
            } else {
                clickSignIn();
            }
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!loadSelectedAccount()) {
            return;
        }

        fromStation = getIntent().getStringExtra("from_station");
        toStation = getIntent().getStringExtra("to_station");
        journeyDate = getIntent().getStringExtra("journey_date");

        if (fromStation == null) fromStation = "";
        if (toStation == null) toStation = "";
        if (journeyDate == null) journeyDate = "";

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);

        if (Build.VERSION.SDK_INT >= 21) {
            cookies.setAcceptThirdPartyCookies(webView, true);
        }

        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                Log.d(TAG, "Page loaded: " + url);

                if (url != null &&
                        url.startsWith("https://www.irctc.co.in/") &&
                        !watcherStarted) {

                    watcherStarted = true;
                    handler.postDelayed(loginWatcher, 2500);
                }
            }
        });

        webView.loadUrl(IRCTC_URL);
    }

    private boolean loadSelectedAccount() {
        try {
            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            int index = getIntent().getIntExtra(
                    "selected_account_index", -1);

            List<JSONObject> accounts = store.getAccounts();

            if (index < 0 || index >= accounts.size()) {
                showMessage("Saved IRCTC account nahi mila.");
                finish();
                return false;
            }

            JSONObject account = accounts.get(index);
            userId = account.optString("userId", "");
            password = store.getPassword(index);

            if (userId.trim().isEmpty() ||
                    password == null || password.isEmpty()) {
                showMessage("IRCTC ID ya Password khali hai.");
                finish();
                return false;
            }

            return true;

        } catch (Exception e) {
            Log.e(TAG, "Account loading error", e);
            showMessage("Secure IRCTC account load nahi hua.");
            finish();
            return false;
        }
    }

    private void scheduleNextAttempt() {
        actionRunning = false;

        if (webView != null && !isFinishing() &&
                !signInClicked) {
            handler.removeCallbacks(loginWatcher);
            handler.postDelayed(loginWatcher, RETRY_DELAY);
        }
    }

    private void runJavaScript(
            String js,
            android.webkit.ValueCallback<String> callback) {

        if (webView == null || isFinishing()) return;
        webView.evaluateJavascript(js, callback);
    }

    // STEP 1: English button. Already-English page is accepted.
    private void clickEnglish() {
        actionRunning = true;

        String js =
                "(function(){" +
                "var visible=e=>{var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';};" +
                "var a=[...document.querySelectorAll(" +
                "'button,a,[role=button],span')];" +
                "var e=a.find(x=>visible(x)&&" +
                "(x.innerText||x.textContent||'').trim().toLowerCase()==='english');" +
                "if(e){e.click();return 'ENGLISH_CLICKED';}" +
                "var body=(document.body.innerText||'').toLowerCase();" +
                "if(body.includes('irctc')||" +
                "document.getElementById('origin'))return 'ALREADY_ENGLISH';" +
                "return 'ENGLISH_WAIT';" +
                "})();";

        runJavaScript(js, value -> {
            Log.d(TAG, "English result: " + value);

            if (value != null &&
                    (value.contains("ENGLISH_CLICKED") ||
                     value.contains("ALREADY_ENGLISH"))) {
                englishDone = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 2: Top-right person/profile icon.
    private void clickProfileIcon() {
        actionRunning = true;

        String js =
                "(function(){" +
                "var visible=e=>{var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';};" +

                "if([...document.querySelectorAll('input[type=password]')]" +
                ".some(visible))return 'PROFILE_ALREADY_OPEN';" +

                "var all=[...document.querySelectorAll(" +
                "'button,a,[role=button]')].filter(visible);" +

                "var named=all.find(e=>{" +
                "var t=((e.getAttribute('aria-label')||'')+' '+" +
                "(e.title||'')+' '+(e.className||'')+' '+" +
                "(e.innerHTML||'' )).toLowerCase();" +
                "return /profile|account|user|person|pi-user|fa-user/.test(t);" +
                "});" +

                "if(named){named.click();return 'PROFILE_CLICKED';}" +

                "var headers=[...document.querySelectorAll(" +
                "'header,nav,.header,.ui-header,.navbar')];" +
                "for(var h of headers){" +
                "var buttons=[...h.querySelectorAll(" +
                "'button,a,[role=button]')].filter(visible);" +
                "var iconButtons=buttons.filter(e=>" +
                "!((e.innerText||e.textContent||'').trim())&&" +
                "e.querySelector('svg,i,img')); " +
                "if(iconButtons.length>=2){" +
                "iconButtons[iconButtons.length-1].click();" +
                "return 'PROFILE_CLICKED';}" +
                "}" +
                "return 'PROFILE_NOT_FOUND';" +
                "})();";

        runJavaScript(js, value -> {
            Log.d(TAG, "Profile result: " + value);

            if (value != null &&
                    (value.contains("PROFILE_CLICKED") ||
                     value.contains("PROFILE_ALREADY_OPEN"))) {
                profileDone = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 3: Login/Register menu.
    private void clickLoginMenu() {
        actionRunning = true;

        String js =
                "(function(){" +
                "var visible=e=>{var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';};" +

                "if([...document.querySelectorAll('input[type=password]')]" +
                ".some(visible))return 'LOGIN_ALREADY_OPEN';" +

                "var a=[...document.querySelectorAll(" +
                "'button,a,[role=button],li,span')].filter(visible);" +
                "var e=a.find(x=>{" +
                "var t=(x.innerText||x.textContent||'').trim().toLowerCase();" +
                "return t==='login'||t==='log in'||" +
                "t==='login/register'||t==='login / register';" +
                "});" +
                "if(e){e.click();return 'LOGIN_CLICKED';}" +
                "return 'LOGIN_NOT_FOUND';" +
                "})();";

        runJavaScript(js, value -> {
            Log.d(TAG, "Login menu result: " + value);

            if (value != null &&
                    (value.contains("LOGIN_CLICKED") ||
                     value.contains("LOGIN_ALREADY_OPEN"))) {
                loginMenuDone = true;
            }

            scheduleNextAttempt();
        });
    }
    // STEP 4-5: IRCTC ID aur Password fill.
    private void fillLoginDetails() {
        if (userId == null || userId.trim().isEmpty() ||
                password == null || password.isEmpty()) {
            showMessage("IRCTC ID ya Password available nahi hai.");
            return;
        }

        actionRunning = true;

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function(){" +
                "var visible=e=>{if(!e)return false;" +
                "var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';};" +

                "var pass=[...document.querySelectorAll(" +
                "'input[type=password]')].find(visible);" +

                "var user=[...document.querySelectorAll(" +
                "'input:not([type=password]):not([type=hidden])')]" +
                ".find(e=>visible(e)&&" +
                "['text','email',''].includes((e.type||'').toLowerCase()));" +

                "if(!user||!pass)return 'LOGIN_FIELDS_NOT_FOUND';" +

                "var d=Object.getOwnPropertyDescriptor(" +
                "HTMLInputElement.prototype,'value');" +
                "if(!d||!d.set)return 'VALUE_SETTER_NOT_FOUND';" +

                "d.set.call(user," + safeUser + ");" +
                "user.dispatchEvent(new Event('input',{bubbles:true}));" +
                "user.dispatchEvent(new Event('change',{bubbles:true}));" +

                "d.set.call(pass," + safePassword + ");" +
                "pass.dispatchEvent(new Event('input',{bubbles:true}));" +
                "pass.dispatchEvent(new Event('change',{bubbles:true}));" +

                "return user.value&&pass.value?" +
                "'LOGIN_FILLED':'LOGIN_FILL_FAILED';" +
                "})();";

        runJavaScript(js, value -> {
            Log.d(TAG, "Autofill result: " + value);

            if (value != null && value.contains("LOGIN_FILLED")) {
                loginFilled = true;
                password = "";
                showMessage("IRCTC ID aur Password fill ho gaye.");
            } else {
                showMessage(
                        "Login fields nahi mile. Login screen manually check karein."
                );
            }

            scheduleNextAttempt();
        });
    }

    // STEP 6: Sign In button.
    private void clickSignIn() {
        actionRunning = true;

        String js =
                "(function(){" +
                "var visible=e=>{var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';};" +

                "var pass=[...document.querySelectorAll(" +
                "'input[type=password]')].find(visible);" +
                "if(!pass||!pass.value)return 'PASSWORD_NOT_READY';" +

                "var a=[...document.querySelectorAll(" +
                "'button,input[type=submit],[role=button],a')]" +
                ".filter(visible);" +

                "var b=a.find(e=>{" +
                "var t=(e.innerText||e.textContent||e.value||'')" +
                ".trim().toLowerCase();" +
                "return t==='sign in'||t==='login';" +
                "});" +

                "if(!b)return 'SIGN_IN_NOT_FOUND';" +
                "if(b.disabled)return 'SIGN_IN_DISABLED';" +
                "b.click();return 'SIGN_IN_CLICKED';" +
                "})();";

        runJavaScript(js, value -> {
            Log.d(TAG, "Sign In result: " + value);

            if (value != null && value.contains("SIGN_IN_CLICKED")) {
                signInClicked = true;
                password = "";

                handler.postDelayed(
                        this::waitForTrainSearchPage, 2500
                );
            } else {
                scheduleNextAttempt();
            }
        });
    }

    // Login ke baad Train Search page check.
    private void waitForTrainSearchPage() {
        if (webView == null || isFinishing() || journeyStarted) {
            return;
        }

        String js =
                "(function(){" +
                "var a=document.getElementById('origin');" +
                "var b=document.getElementById('destination');" +
                "var c=document.getElementById('jDate');" +
                "return a&&b&&c?'SEARCH_PAGE_READY':'WAIT';" +
                "})();";

        runJavaScript(js, value -> {
            if (value != null && value.contains("SEARCH_PAGE_READY")) {
                journeyStarted = true;
                startJourneyAutomation();
            } else {
                handler.postDelayed(
                        this::waitForTrainSearchPage, 2000
                );
            }
        });
    }

    // Saved date ko dd/MM/yyyy mein badlein.
    private String formatJourneyDate(String input) {
        String[] formats = {"dd-MM-yyyy", "dd/MM/yyyy"};

        for (String format : formats) {
            try {
                SimpleDateFormat source =
                        new SimpleDateFormat(format, Locale.US);
                source.setLenient(false);

                Date date = source.parse(input);

                if (date != null) {
                    return new SimpleDateFormat(
                            "dd/MM/yyyy", Locale.US
                    ).format(date);
                }
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    // From -> To -> Date -> Search.
    private void startJourneyAutomation() {
        if (fromStation.trim().isEmpty() ||
                toStation.trim().isEmpty() ||
                journeyDate.trim().isEmpty()) {
            showMessage(
                    "Saved Journey mein From, To ya Date missing hai."
            );
            return;
        }

        String date = formatJourneyDate(journeyDate);

        if (date.isEmpty()) {
            showMessage("Journey Date ka format galat hai.");
            return;
        }

        fillStation(
                "origin",
                fromStation.trim(),
                () -> fillStation(
                        "destination",
                        toStation.trim(),
                        () -> selectJourneyDate(
                                date,
                                this::clickSearchTrains
                        )
                )
        );
    }

    // Station field mein value enter karein.
    private void fillStation(
            String inputId,
            String stationValue,
            Runnable onSuccess) {

        String js =
                "(function(){" +
                "var e=document.getElementById(" +
                JSONObject.quote(inputId) + ");" +
                "if(!e)return 'INPUT_NOT_FOUND';" +
                "e.focus();" +
                "var d=Object.getOwnPropertyDescriptor(" +
                "HTMLInputElement.prototype,'value');" +
                "if(!d||!d.set)return 'SETTER_NOT_FOUND';" +
                "d.set.call(e," +
                JSONObject.quote(stationValue) + ");" +
                "e.dispatchEvent(new Event('input',{bubbles:true}));" +
                "e.dispatchEvent(new Event('keyup',{bubbles:true}));" +
                "e.dispatchEvent(new Event('change',{bubbles:true}));" +
                "return 'STATION_TYPED';" +
                "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, inputId + " typing: " + result);

            if (result == null || !result.contains("STATION_TYPED")) {
                showMessage(
                        inputId + " station field nahi mila."
                );
                return;
            }

            handler.postDelayed(
                    () -> chooseExactStation(
                            inputId, stationValue, onSuccess
                    ),
                    1800
            );
        });
    }

    // Sirf ek exact autocomplete suggestion select karein.
    private void chooseExactStation(
            String inputId,
            String stationValue,
            Runnable onSuccess) {

        String js =
                "(function(){" +
                "var input=document.getElementById(" +
                JSONObject.quote(inputId) + ");" +
                "if(!input)return 'INPUT_NOT_FOUND';" +

                "var target=" +
                JSONObject.quote(stationValue) +
                ".trim().toLowerCase();" +

                "var selectors=" +
                "'.ui-autocomplete-panel li," +
                ".ui-autocomplete-items li," +
                ".ui-autocomplete-list-item,[role=option]';" +

                "var all=[...document.querySelectorAll(selectors)];" +
                "var visible=all.filter(e=>{" +
                "var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);" +
                "return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';" +
                "});" +

                "var matches=visible.filter(e=>{" +
                "var t=(e.innerText||e.textContent||'')" +
                ".replace(/\\\\s+/g,' ').trim().toLowerCase();" +
                "if(/^[a-z0-9]{2,5}$/i.test(target)){" +
                "var re=new RegExp('-\\\\s*'+target+'(?:\\\\s|$|\\\\()','i');" +
                "return re.test(t);" +
                "}" +
                "return t===target;" +
                "});" +

                "if(matches.length===0)return 'OPTION_NOT_FOUND';" +
                "if(matches.length>1)return 'AMBIGUOUS_OPTIONS';" +
                "matches[0].click();" +
                "return 'STATION_SELECTED';" +
                "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, inputId + " selection: " + result);

            if (result != null && result.contains("STATION_SELECTED")) {
                handler.postDelayed(onSuccess, 700);
            } else if (result != null &&
                    result.contains("AMBIGUOUS_OPTIONS")) {
                showMessage(
                        "Ek se adhik station match hue. " +
                        "Sahi station manually select karein."
                );
            } else {
                showMessage(
                        "Station suggestion nahi mila. " +
                        "Station manually select karein."
                );
            }
        });
    }

    // Date field par calendar open karein.
    private void selectJourneyDate(
            String targetDate,
            Runnable onSuccess) {

        String js =
                "(function(){" +
                "var e=document.getElementById('jDate');" +
                "if(!e)return 'DATE_INPUT_NOT_FOUND';" +
                "e.focus();e.click();" +
                "return 'CALENDAR_OPENED';" +
                "})();";

        runJavaScript(js, result -> {
            if (result == null || !result.contains("CALENDAR_OPENED")) {
                showMessage("Date calendar open nahi hua.");
                return;
            }

            handler.postDelayed(
                    () -> moveCalendarToDate(
                            targetDate, 0, onSuccess
                    ),
                    700
            );
        });
    }
    // Target date ke month aur year tak calendar le jayein.
    private void moveCalendarToDate(
            String targetDate,
            int tries,
            Runnable onSuccess) {

        if (tries > 24) {
            showMessage(
                    "Target month nahi mila. Date manually select karein."
            );
            return;
        }

        String[] parts = targetDate.split("/");

        if (parts.length != 3) {
            showMessage("Date format galat hai.");
            return;
        }

        final int targetDay;
        final int targetMonth;
        final int targetYear;

        try {
            targetDay = Integer.parseInt(parts[0]);
            targetMonth = Integer.parseInt(parts[1]);
            targetYear = Integer.parseInt(parts[2]);
        } catch (Exception e) {
            showMessage("Date read nahi ho paayi.");
            return;
        }

        String js =
                "(function(){" +
                "var p=document.querySelector('.ui-datepicker');" +
                "if(!p)return 'CALENDAR_NOT_FOUND';" +
                "var m=p.querySelector('.ui-datepicker-month');" +
                "var y=p.querySelector('.ui-datepicker-year');" +
                "if(!m||!y)return 'MONTH_YEAR_NOT_FOUND';" +
                "return JSON.stringify({" +
                "month:m.textContent.trim()," +
                "year:y.textContent.trim()" +
                "});" +
                "})();";

        runJavaScript(js, value -> {
            try {
                if (value == null ||
                        value.equals("null") ||
                        value.contains("CALENDAR_NOT_FOUND") ||
                        value.contains("MONTH_YEAR_NOT_FOUND")) {
                    showMessage(
                            "Calendar selector nahi mila. " +
                            "Date manually select karein."
                    );
                    return;
                }

                Object parsed = new org.json.JSONTokener(value)
                        .nextValue();

                if (!(parsed instanceof String)) {
                    showMessage("Calendar data read nahi hua.");
                    return;
                }

                JSONObject info = new JSONObject((String) parsed);

                int shownMonth = monthNumber(
                        info.optString("month", "")
                );

                int shownYear = Integer.parseInt(
                        info.optString("year", "0")
                );

                if (shownMonth < 1 || shownYear < 1) {
                    showMessage("Calendar month/year identify nahi hua.");
                    return;
                }

                int shown = shownYear * 12 + shownMonth;
                int target = targetYear * 12 + targetMonth;

                if (shown == target) {
                    clickCalendarDay(targetDay, onSuccess);
                } else {
                    clickCalendarArrow(
                            target > shown,
                            () -> handler.postDelayed(
                                    () -> moveCalendarToDate(
                                            targetDate,
                                            tries + 1,
                                            onSuccess
                                    ),
                                    500
                            )
                    );
                }

            } catch (Exception e) {
                Log.e(TAG, "Calendar read error", e);
                showMessage(
                        "Calendar read nahi hua. Date manually select karein."
                );
            }
        });
    }

    private int monthNumber(String month) {
        String m = month.toLowerCase(Locale.US);

        String[] names = {
                "january", "february", "march", "april",
                "may", "june", "july", "august",
                "september", "october", "november", "december"
        };

        for (int i = 0; i < names.length; i++) {
            if (m.startsWith(names[i]) ||
                    m.startsWith(names[i].substring(0, 3))) {
                return i + 1;
            }
        }

        return -1;
    }

    // Next/previous month arrow.
    private void clickCalendarArrow(
            boolean next,
            Runnable onSuccess) {

        String selector = next
                ? ".ui-datepicker-next"
                : ".ui-datepicker-prev";

        String js =
                "(function(){" +
                "var p=document.querySelector('.ui-datepicker');" +
                "if(!p)return 'CALENDAR_NOT_FOUND';" +
                "var e=p.querySelector(" +
                JSONObject.quote(selector) + ");" +
                "if(!e)return 'ARROW_NOT_FOUND';" +
                "var r=e.getBoundingClientRect();" +
                "if(r.width<=0||r.height<=0)return 'ARROW_HIDDEN';" +
                "e.click();return 'ARROW_CLICKED';" +
                "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "Calendar arrow: " + result);

            if (result != null && result.contains("ARROW_CLICKED")) {
                onSuccess.run();
            } else {
                showMessage(
                        "Calendar arrow nahi mila. Date manually select karein."
                );
            }
        });
    }

    // Sirf current month ka exact day select karein.
    private void clickCalendarDay(
            int day,
            Runnable onSuccess) {

        String js =
                "(function(){" +
                "var p=document.querySelector('.ui-datepicker');" +
                "if(!p)return 'CALENDAR_NOT_FOUND';" +

                "var cells=[...p.querySelectorAll(" +
                ".ui-datepicker-calendar " +
                "td:not(.ui-datepicker-other-month) a)];" +

                "var matches=cells.filter(e=>" +
                "e.textContent.trim()===" +
                JSONObject.quote(String.valueOf(day)) +
                ");" +

                "if(matches.length===0)return 'DAY_NOT_FOUND';" +
                "if(matches.length>1)return 'DAY_AMBIGUOUS';" +
                "matches[0].click();" +
                "return 'DAY_SELECTED';" +
                "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "Calendar day: " + result);

            if (result != null && result.contains("DAY_SELECTED")) {
                handler.postDelayed(onSuccess, 700);
            } else {
                showMessage(
                        "Exact date select nahi hui. " +
                        "Calendar se manually date select karein."
                );
            }
        });
    }

    // Final step: Search Trains.
    private void clickSearchTrains() {

        String js =
                "(function(){" +
                "var from=document.getElementById('origin');" +
                "var to=document.getElementById('destination');" +
                "var date=document.getElementById('jDate');" +

                "if(!from||!to||!date)return 'FIELDS_NOT_FOUND';" +
                "if(!from.value||!to.value||!date.value)" +
                "return 'FIELDS_EMPTY';" +

                "var b=document.querySelector(" +
                "'button.search_btn.train_Search');" +

                "if(!b){" +
                "b=[...document.querySelectorAll('button')].find(e=>" +
                "(e.innerText||e.textContent||'')" +
                ".trim().toLowerCase()==='search trains');" +
                "}" +

                "if(!b)return 'SEARCH_BUTTON_NOT_FOUND';" +
                "if(b.disabled)return 'SEARCH_DISABLED';" +
                "b.click();return 'SEARCH_CLICKED';" +
                "})();";

        runJavaScript(js, result -> {
            Log.d(TAG, "Search Trains result: " + result);

            if (result != null && result.contains("SEARCH_CLICKED")) {
                showMessage("Search Trains click ho gaya.");
            } else {
                showMessage(
                        "Search nahi hua. From, To aur Date manually verify karein."
                );
            }
        });
    }

    private void showMessage(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        userId = "";
        password = "";

        if (webView != null) {
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
