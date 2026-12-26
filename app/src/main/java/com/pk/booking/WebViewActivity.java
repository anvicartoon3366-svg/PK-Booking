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
import org.json.JSONTokener;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";

    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private static final int RETRY_DELAY = 1500;
    private static final int MAX_ATTEMPTS = 120;

    private WebView webView;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";

    private String fromStation = "";
    private String toStation = "";
    private String journeyDate = "";

    private boolean englishClicked = false;
    private boolean profileClicked = false;
    private boolean loginMenuClicked = false;
    private boolean loginFilled = false;
    private boolean signInClicked = false;

    private boolean watcherStarted = false;
    private boolean searchAutomationStarted = false;

    private int attempts = 0;

    private final Runnable loginWatcher = new Runnable() {
        @Override
        public void run() {

            if (webView == null ||
                    isFinishing() ||
                    signInClicked) {
                return;
            }

            if (attempts >= MAX_ATTEMPTS) {
                showMessage(
                        "Login process ruk gaya. Screen manually check karein."
                );
                return;
            }

            attempts++;

            if (!englishClicked) {
                clickEnglish();

            } else if (!profileClicked) {
                clickProfileIcon();

            } else if (!loginMenuClicked) {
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

        Log.d(TAG, "FROM = " + fromStation);
        Log.d(TAG, "TO = " + toStation);
        Log.d(TAG, "DATE = " + journeyDate);

        // Existing full-screen in-app WebView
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
            public void onPageFinished(
                    WebView view,
                    String url) {

                super.onPageFinished(view, url);

                Log.d(TAG, "Page loaded: " + url);

                if (url != null &&
                        url.startsWith("https://www.irctc.co.in/") &&
                        !watcherStarted) {

                    watcherStarted = true;

                    handler.postDelayed(
                            loginWatcher,
                            2500
                    );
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
                    "selected_account_index",
                    -1
            );

            List<JSONObject> accounts =
                    store.getAccounts();

            if (index < 0 || index >= accounts.size()) {
                showMessage("Saved IRCTC account nahi mila.");
                finish();
                return false;
            }

            JSONObject account = accounts.get(index);

            userId = account.optString("userId", "");
            password = store.getPassword(index);

            if (userId.trim().isEmpty() ||
                    password.isEmpty()) {

                showMessage("IRCTC ID ya Password khali hai.");
                finish();
                return false;
            }

            return true;

        } catch (Exception e) {

            Log.e(TAG, "Secure account loading failed", e);

            showMessage("Secure account load nahi hua.");
            finish();

            return false;
        }
    }

    private void scheduleNextAttempt() {

        if (webView != null &&
                !isFinishing() &&
                !signInClicked) {

            handler.postDelayed(
                    loginWatcher,
                    RETRY_DELAY
            );
        }
    }

    // STEP 1: English
    private void clickEnglish() {

        String js =
                "(function(){" +
                "var a=document.querySelectorAll(" +
                "'button,a,[role=button],span');" +

                "for(var e of a){" +
                "var t=(e.innerText||e.textContent||'')" +
                ".trim().toLowerCase();" +

                "if(t==='english'){" +
                "e.click();" +
                "return 'ENGLISH_CLICKED';" +
                "}" +
                "}" +

                "return 'ENGLISH_NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "English: " + value);

            if (value != null &&
                    value.contains("ENGLISH_CLICKED")) {

                englishClicked = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 2: Profile icon
    private void clickProfileIcon() {

        String js =
                "(function(){" +

                "function visible(e){" +
                "var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);" +
                "return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&" +
                "s.visibility!=='hidden';" +
                "}" +

                "var a=[...document.querySelectorAll(" +
                "'button,a,[role=button]')];" +

                "for(var e of a){" +
                "if(!visible(e))continue;" +

                "var t=(" +
                "(e.innerText||e.textContent||'')+' '+" +
                "(e.getAttribute('aria-label')||'')+' '+" +
                "(e.title||'')+' '+" +
                "(e.className||'')" +
                ").toLowerCase();" +

                "if(t.includes('profile')||" +
                "t.includes('account')||" +
                "t.includes('user')){" +

                "e.click();" +
                "return 'PROFILE_CLICKED';" +
                "}" +
                "}" +

                "return 'PROFILE_NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Profile: " + value);

            if (value != null &&
                    value.contains("PROFILE_CLICKED")) {

                profileClicked = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 3: Login/Register
    private void clickLoginMenu() {

        String js =
                "(function(){" +

                "function visible(e){" +
                "var r=e.getBoundingClientRect();" +
                "return r.width>0&&r.height>0;" +
                "}" +

                "var a=document.querySelectorAll(" +
                "'button,a,[role=button],li,span');" +

                "for(var e of a){" +
                "if(!visible(e))continue;" +

                "var t=(e.innerText||e.textContent||'')" +
                ".trim().toLowerCase();" +

                "if(t==='login'||" +
                "t==='log in'||" +
                "t==='login/register'||" +
                "t==='login / register'){" +

                "e.click();" +
                "return 'LOGIN_CLICKED';" +
                "}" +
                "}" +

                "return 'LOGIN_NOT_FOUND';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Login menu: " + value);

            if (value != null &&
                    value.contains("LOGIN_CLICKED")) {

                loginMenuClicked = true;
            }

            scheduleNextAttempt();
        });
    }

    // STEP 4-5: IRCTC ID aur Password Autofill
    private void fillLoginDetails() {

        if (userId == null || userId.trim().isEmpty() ||
                password == null || password.isEmpty()) {

            showMessage("IRCTC ID ya Password available nahi hai.");
            return;
        }

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function(){" +

                "function visible(e){" +
                "if(!e)return false;" +
                "var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);" +
                "return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&" +
                "s.visibility!=='hidden';" +
                "}" +

                "var pass=[...document.querySelectorAll(" +
                "'input[type=password]')].find(visible);" +

                "var user=[...document.querySelectorAll(" +
                "'input[type=text],input[type=email]')]" +
                ".find(e=>visible(e)&&e!==pass);" +

                "if(!user||!pass)return 'LOGIN_FIELDS_NOT_FOUND';" +

                "var setter=Object.getOwnPropertyDescriptor(" +
                "HTMLInputElement.prototype,'value').set;" +

                "setter.call(user," + safeUser + ");" +
                "user.dispatchEvent(new Event('input',{bubbles:true}));" +
                "user.dispatchEvent(new Event('change',{bubbles:true}));" +

                "setter.call(pass," + safePassword + ");" +
                "pass.dispatchEvent(new Event('input',{bubbles:true}));" +
                "pass.dispatchEvent(new Event('change',{bubbles:true}));" +

                "return user.value&&pass.value?" +
                "'LOGIN_FILLED':'LOGIN_FILL_FAILED';" +

                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Login autofill result: " + value);

            if (value != null &&
                    value.contains("LOGIN_FILLED")) {

                loginFilled = true;

                // Java memory se password clear karein.
                password = "";

                showMessage("IRCTC ID aur Password fill ho gaye.");

            } else {

                showMessage(
                        "Login fields nahi mile. Screen manually check karein."
                );
            }

            scheduleNextAttempt();
        });
    }

    // STEP 6: Sign In button
    private void clickSignIn() {

        String js =
                "(function(){" +

                "function visible(e){" +
                "var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);" +
                "return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&" +
                "s.visibility!=='hidden';" +
                "}" +

                "var p=[...document.querySelectorAll(" +
                "'input[type=password]')].find(visible);" +

                "if(!p||!p.value)return 'LOGIN_NOT_READY';" +

                "var a=[...document.querySelectorAll(" +
                "'button,input[type=submit],[role=button],a')]" +
                ".filter(visible);" +

                "var b=a.find(e=>" +
                "((e.innerText||e.textContent||e.value||'')" +
                ".trim().toLowerCase()==='sign in'));" +

                "if(!b)return 'SIGN_IN_NOT_FOUND';" +
                "if(b.disabled)return 'SIGN_IN_DISABLED';" +

                "b.click();" +
                "return 'SIGN_IN_CLICKED';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(TAG, "Sign In result: " + value);

            if (value != null &&
                    value.contains("SIGN_IN_CLICKED")) {

                signInClicked = true;
                password = "";

                handler.postDelayed(
                        this::waitForTrainSearchPage,
                        4000
                );

            } else {
                scheduleNextAttempt();
            }
        });
    }

    // Login ke baad Train Search page ka wait
    private void waitForTrainSearchPage() {

        if (webView == null ||
                isFinishing() ||
                searchAutomationStarted) {
            return;
        }

        String js =
                "(function(){" +
                "return document.getElementById('origin')&&" +
                "document.getElementById('destination')&&" +
                "document.getElementById('jDate')" +
                "?'READY':'WAIT';" +
                "})();";

        webView.evaluateJavascript(js, value -> {

            if (value != null && value.contains("READY")) {

                searchAutomationStarted = true;
                startJourneyAutomation();

            } else {

                handler.postDelayed(
                        this::waitForTrainSearchPage,
                        2500
                );
            }
        });
    }

    // Saved date ko IRCTC date format mein badlein
    private String formatJourneyDate(String input) {

        String[] formats = {
                "dd-MM-yyyy",
                "dd/MM/yyyy"
        };

        for (String format : formats) {

            try {
                SimpleDateFormat source =
                        new SimpleDateFormat(format, Locale.US);

                source.setLenient(false);

                Date date = source.parse(input);

                if (date != null) {
                    return new SimpleDateFormat(
                            "dd/MM/yyyy",
                            Locale.US
                    ).format(date);
                }

            } catch (Exception ignored) {
            }
        }

        return "";
    }

    // From -> To -> Date -> Search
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

    // Station field mein value type karein
    private void fillStation(
            String inputId,
            String stationValue,
            Runnable onSuccess) {

        String js =
                "(function(){" +

                "var e=document.getElementById(" +
                JSONObject.quote(inputId) + ");" +

                "if(!e)return 'INPUT_NOT_FOUND';" +

                "var d=Object.getOwnPropertyDescriptor(" +
                "HTMLInputElement.prototype,'value');" +

                "d.set.call(e," +
                JSONObject.quote(stationValue) + ");" +

                "e.dispatchEvent(new Event('input'," +
                "{bubbles:true}));" +

                "e.dispatchEvent(new Event('keyup'," +
                "{bubbles:true}));" +

                "e.dispatchEvent(new Event('change'," +
                "{bubbles:true}));" +

                "e.focus();" +
                "return 'TYPED';" +
                "})();";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, inputId + " typing: " + result);

            if (result == null ||
                    !result.contains("TYPED")) {

                showMessage(
                        "Station input field nahi mila: " + inputId
                );
                return;
            }

            handler.postDelayed(
                    () -> chooseExactStation(
                            inputId,
                            stationValue,
                            onSuccess
                    ),
                    1800
            );
        });
    }

    // Suggestion mein exact station code/name match karein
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

                "var all=[...document.querySelectorAll(" +
                "'.ui-autocomplete-panel li," +
                ".ui-autocomplete-items li," +
                ".ui-autocomplete-list-item," +
                "[role=option]')];" +

                "var visible=all.filter(e=>{" +
                "var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);" +
                "return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&" +
                "s.visibility!=='hidden';" +
                "});" +

                "var norm=s=>s.replace(/\\s+/g,' ')" +
                ".trim().toLowerCase();" +

                "var code=target.match(/^[a-z0-9]{2,5}$/i);" +

                "var matches=visible.filter(e=>{" +
                "var t=norm(e.innerText||e.textContent||'');" +

                "if(code){" +
                "var re=new RegExp('-\\\\s*'+target+" +
                "'(?:\\\\s|$|\\\\()','i');" +
                "return re.test(t);" +
                "}" +

                "return t===target;" +
                "});" +

                "if(matches.length===0)" +
                "return 'OPTION_NOT_FOUND';" +

                "if(matches.length>1)" +
                "return 'AMBIGUOUS_OPTIONS';" +

                "matches[0].click();" +
                "return 'STATION_SELECTED';" +
                "})();";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, inputId + " station result: " + result);

            if (result != null &&
                    result.contains("STATION_SELECTED")) {

                handler.postDelayed(onSuccess, 700);

            } else if (result != null &&
                    result.contains("AMBIGUOUS_OPTIONS")) {

                showMessage(
                        "Ek se adhik station match hue. " +
                        "Sahi station manually select karein."
                );

            } else {

                showMessage(
                        "Exact station suggestion nahi mila: " +
                        stationValue
                );
            }
        });
    }

    // Calendar open karein
    private void selectJourneyDate(
            String targetDate,
            Runnable onSuccess) {

        String js =
                "(function(){" +

                "var input=document.getElementById('jDate');" +

                "if(!input)return 'DATE_INPUT_NOT_FOUND';" +

                "input.click();" +
                "input.focus();" +

                "return 'CALENDAR_OPENED';" +
                "})();";

        webView.evaluateJavascript(js, result -> {

            if (result == null ||
                    !result.contains("CALENDAR_OPENED")) {

                showMessage("Calendar open nahi hua.");
                return;
            }

            handler.postDelayed(
                    () -> moveCalendarToDate(
                            targetDate,
                            0,
                            onSuccess
                    ),
                    700
            );
        });
    }

    // Calendar ka displayed month/year check karein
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

        int targetDay;
        int targetMonth;
        int targetYear;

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

                "var panel=document.querySelector('.ui-datepicker');" +

                "if(!panel)return 'CALENDAR_NOT_FOUND';" +

                "var month=panel.querySelector('.ui-datepicker-month');" +
                "var year=panel.querySelector('.ui-datepicker-year');" +

                "if(!month||!year)return 'MONTH_YEAR_NOT_FOUND';" +

                "return JSON.stringify({" +
                "month:month.textContent.trim()," +
                "year:year.textContent.trim()" +
                "});" +

                "})();";

        webView.evaluateJavascript(js, value -> {

            try {
                if (value == null ||
                        value.equals("null") ||
                        value.contains("CALENDAR_NOT_FOUND") ||
                        value.contains("MONTH_YEAR_NOT_FOUND")) {

                    showMessage(
                            "Calendar format identify nahi hua. " +
                            "Date manually select karein."
                    );
                    return;
                }

                Object parsed =
                        new JSONTokener(value).nextValue();

                String json;

                if (parsed instanceof String) {
                    json = (String) parsed;
                } else {
                    json = parsed.toString();
                }

                JSONObject info = new JSONObject(json);

                int shownMonth = monthNumber(
                        info.optString("month", "")
                );

                int shownYear = Integer.parseInt(
                        info.optString("year", "0")
                );

                if (shownMonth < 1 || shownYear < 1) {
                    showMessage(
                            "Calendar month/year identify nahi hua."
                    );
                    return;
                }

                int shown =
                        shownYear * 12 + shownMonth;

                int target =
                        targetYear * 12 + targetMonth;

                if (shown == target) {

                    clickCalendarDay(
                            targetDay,
                            onSuccess
                    );

                } else {

                    boolean next = target > shown;

                    clickCalendarArrow(
                            next,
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
                "january",
                "february",
                "march",
                "april",
                "may",
                "june",
                "july",
                "august",
                "september",
                "october",
                "november",
                "december"
        };

        for (int i = 0; i < names.length; i++) {

            if (m.startsWith(names[i]) ||
                    m.startsWith(names[i].substring(0, 3))) {

                return i + 1;
            }
        }

        return -1;
    }

    // Calendar next/previous arrow
    private void clickCalendarArrow(
            boolean next,
            Runnable onSuccess) {

        String selector = next
                ? ".ui-datepicker-next"
                : ".ui-datepicker-prev";

        String js =
                "(function(){" +

                "var panel=document.querySelector('.ui-datepicker');" +
                "if(!panel)return 'CALENDAR_NOT_FOUND';" +

                "var e=panel.querySelector(" +
                JSONObject.quote(selector) + ");" +

                "if(!e)return 'ARROW_NOT_FOUND';" +

                "var r=e.getBoundingClientRect();" +
                "if(r.width<=0||r.height<=0)" +
                "return 'ARROW_NOT_VISIBLE';" +

                "e.click();" +
                "return 'ARROW_CLICKED';" +

                "})();";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "Calendar arrow: " + result);

            if (result != null &&
                    result.contains("ARROW_CLICKED")) {

                onSuccess.run();

            } else {

                showMessage(
                        "Calendar arrow nahi mila. " +
                        "Date manually select karein."
                );
            }
        });
    }

    // Calendar mein exact day select karein
    private void clickCalendarDay(
            int day,
            Runnable onSuccess) {

        String js =
                "(function(){" +

                "var panel=document.querySelector('.ui-datepicker');" +
                "if(!panel)return 'CALENDAR_NOT_FOUND';" +

                "var cells=[...panel.querySelectorAll(" +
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

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "Calendar day: " + result);

            if (result != null &&
                    result.contains("DAY_SELECTED")) {

                handler.postDelayed(
                        onSuccess,
                        600
                );

            } else {

                showMessage(
                        "Calendar mein exact date nahi mili. " +
                        "Date manually select karein."
                );
            }
        });
    }

    // STEP 11: Search Trains
    private void clickSearchTrains() {

        String js =
                "(function(){" +

                "var b=document.querySelector(" +
                "'button.search_btn.train_Search');" +

                "if(!b){" +
                "b=[...document.querySelectorAll('button')]" +
                ".find(e=>" +
                "(e.innerText||e.textContent||'')" +
                ".trim().toLowerCase()==='search trains');" +
                "}" +

                "if(!b)return 'SEARCH_BUTTON_NOT_FOUND';" +
                "if(b.disabled)return 'SEARCH_DISABLED';" +

                "var from=document.getElementById('origin');" +
                "var to=document.getElementById('destination');" +
                "var date=document.getElementById('jDate');" +

                "if(!from||!to||!date)" +
                "return 'FIELDS_NOT_FOUND';" +

                "if(!from.value||!to.value||!date.value)" +
                "return 'FIELDS_EMPTY';" +

                "b.click();" +
                "return 'SEARCH_CLICKED';" +

                "})();";

        webView.evaluateJavascript(js, result -> {

            Log.d(TAG, "Search Trains result: " + result);

            if (result != null &&
                    result.contains("SEARCH_CLICKED")) {

                showMessage("Search Trains click ho gaya.");

            } else {

                showMessage(
                        "Search button ya journey details verify nahi hue. " +
                        "Screen manually check karein."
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

        if (webView != null &&
                webView.canGoBack()) {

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

