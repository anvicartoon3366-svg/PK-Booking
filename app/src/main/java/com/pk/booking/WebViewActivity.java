package com.pk.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.util.Log;
import android.view.Gravity;
import android.webkit.*;
import android.widget.*;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.text.SimpleDateFormat;
import java.util.*;

public class WebViewActivity extends Activity {

    private static final String TAG = "PK_BOOKING";
    private static final String IRCTC_URL =
            "https://www.irctc.co.in/nget/train-search";

    private static final int RETRY_DELAY = 1500;
    private static final int MAX_ATTEMPTS = 120;

    private WebView webView;
    private Button copyDiagnosticButton;
    private String diagnosticOutput = "";

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private String userId = "";
    private String password = "";
    private String fromStation = "";
    private String toStation = "";
    private String journeyDate = "";

    private boolean englishClicked;
    private boolean profileClicked;
    private boolean loginMenuClicked;
    private boolean loginFilled;
    private boolean signInClicked;
    private boolean watcherStarted;
    private boolean inspectionStarted;
    private boolean searchAutomationStarted;

    private int attempts = 0;

    private final Runnable loginWatcher = new Runnable() {
        @Override
        public void run() {

            if (webView == null || isFinishing() ||
                    signInClicked) return;

            if (attempts >= MAX_ATTEMPTS) {
                showMessage("Login process poora nahi hua.");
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

        if (!loadSelectedAccount()) return;

        fromStation = getIntent().getStringExtra("from_station");
        toStation = getIntent().getStringExtra("to_station");
        journeyDate = getIntent().getStringExtra("journey_date");

        if (fromStation == null) fromStation = "";
        if (toStation == null) toStation = "";
        if (journeyDate == null) journeyDate = "";

        Log.d(TAG, "FROM=" + fromStation);
        Log.d(TAG, "TO=" + toStation);
        Log.d(TAG, "DATE=" + journeyDate);

        webView = new WebView(this);

        FrameLayout root = new FrameLayout(this);
        root.addView(webView, new FrameLayout.LayoutParams(
                -1, -1));

        copyDiagnosticButton = new Button(this);
        copyDiagnosticButton.setText("COPY DIAGNOSTIC");
        copyDiagnosticButton.setTextSize(11);
        copyDiagnosticButton.setAllCaps(false);
        copyDiagnosticButton.setEnabled(false);

        FrameLayout.LayoutParams bp =
                new FrameLayout.LayoutParams(
                        -2, -2, Gravity.TOP | Gravity.END);

        bp.setMargins(0, 12, 12, 0);
        root.addView(copyDiagnosticButton, bp);
        setContentView(root);

        copyDiagnosticButton.setOnClickListener(v -> {
            if (diagnosticOutput.isEmpty()) {
                showMessage("Diagnostic available nahi hai.");
                return;
            }

            ClipboardManager cm = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);

            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(
                        "PK Booking Diagnostic", diagnosticOutput));
                showMessage("Diagnostic copy ho gaya.");
            }
        });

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
            IrctcAccountStore store = new IrctcAccountStore(this);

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

            if (userId.trim().isEmpty() || password.isEmpty()) {
                showMessage("IRCTC ID ya Password khali hai.");
                finish();
                return false;
            }
            return true;

        } catch (Exception e) {
            Log.e(TAG, "Account loading failed", e);
            showMessage("Secure account load nahi hua.");
            finish();
            return false;
        }
    }

    private void scheduleNextAttempt() {
        if (webView != null && !isFinishing() && !signInClicked) {
            handler.postDelayed(loginWatcher, RETRY_DELAY);
        }
    }

    private void clickEnglish() {
        String js =
                "(function(){var a=document.querySelectorAll(" +
                "'button,a,[role=button],span');" +
                "for(var e of a){var t=(e.innerText||e.textContent||'')" +
                ".trim().toLowerCase();if(t==='english'){e.click();" +
                "return 'CLICKED';}}return 'NOT_FOUND';})();";

        webView.evaluateJavascript(js, value -> {
            if (value != null && value.contains("CLICKED"))
                englishClicked = true;
            scheduleNextAttempt();
        });
    }

    private void clickProfileIcon() {
        String js =
                "(function(){function v(e){var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';}" +
                "var a=[...document.querySelectorAll('button,a,[role=button]')];" +
                "for(var e of a){if(!v(e))continue;var t=(" +
                "(e.innerText||e.textContent||'')+' '+(e.getAttribute('aria-label')||'')+' '+" +
                "(e.title||'')+' '+e.className).toLowerCase();" +
                "if(t.includes('profile')||t.includes('account')||t.includes('user')){" +
                "e.click();return 'PROFILE_CLICKED';}}" +
                "return 'PROFILE_NOT_FOUND';})();";

        webView.evaluateJavascript(js, value -> {
            if (value != null && value.contains("PROFILE_CLICKED"))
                profileClicked = true;
            scheduleNextAttempt();
        });
    }

    private void clickLoginMenu() {
        String js =
                "(function(){function v(e){var r=e.getBoundingClientRect();" +
                "return r.width>0&&r.height>0;}" +
                "var a=document.querySelectorAll('button,a,[role=button],li,span');" +
                "for(var e of a){if(!v(e))continue;var t=(" +
                "e.innerText||e.textContent||'').trim().toLowerCase();" +
                "if(t==='login'||t==='log in'||t==='login/register'||" +
                "t==='login / register'){e.click();return 'LOGIN_CLICKED';}}" +
                "return 'NOT_FOUND';})();";

        webView.evaluateJavascript(js, value -> {
            if (value != null && value.contains("LOGIN_CLICKED"))
                loginMenuClicked = true;
            scheduleNextAttempt();
        });
    }
        private void fillLoginDetails() {
        if (userId.isEmpty() || password.isEmpty()) return;

        String safeUser = JSONObject.quote(userId);
        String safePassword = JSONObject.quote(password);

        String js =
                "(function(){" +
                "function v(e){var r=e.getBoundingClientRect();" +
                "var s=getComputedStyle(e);return r.width>0&&r.height>0&&" +
                "s.display!=='none'&&s.visibility!=='hidden';}" +
                "var a=[...document.querySelectorAll('input')].filter(v);" +
                "var p=a.find(e=>(e.type||'').toLowerCase()==='password');" +
                "if(!p)return 'PASSWORD_NOT_FOUND';" +
                "var f=p.closest('form')||p.parentElement.parentElement.parentElement;" +
                "if(!f)return 'FORM_NOT_FOUND';" +
                "var u=[...f.querySelectorAll('input')].filter(v).find(e=>" +
                "e!==p&&(['text','email'].includes((e.type||'').toLowerCase())));" +
                "if(!u)return 'USER_NOT_FOUND';" +
                "function set(e,x){var s=Object.getOwnPropertyDescriptor(" +
                "HTMLInputElement.prototype,'value').set;s.call(e,x);" +
                "e.dispatchEvent(new Event('input',{bubbles:true}));" +
                "e.dispatchEvent(new Event('change',{bubbles:true}));}" +
                "set(u," + safeUser + ");set(p," + safePassword + ");" +
                "return 'LOGIN_FILLED';})();";

        webView.evaluateJavascript(js, value -> {
            Log.d(TAG, "Autofill result: " + value);

            if (value != null && value.contains("LOGIN_FILLED")) {
                loginFilled = true;
                password = "";
                showMessage("IRCTC ID aur Password fill ho gaye.");
            }
            scheduleNextAttempt();
        });
    }

    private void clickSignIn() {
        String js =
                "(function(){function v(e){var r=e.getBoundingClientRect();" +
                "return r.width>0&&r.height>0&&getComputedStyle(e).display!=='none';}" +
                "var p=[...document.querySelectorAll('input[type=password]')].find(v);" +
                "if(!p||!p.value)return 'LOGIN_NOT_READY';" +
                "var a=[...document.querySelectorAll(" +
                "'button,input[type=submit],[role=button],a')].filter(v);" +
                "var b=a.find(e=>((e.innerText||e.textContent||e.value||'')" +
                ".trim().toLowerCase()==='sign in'));" +
                "if(!b)return 'SIGN_IN_NOT_FOUND';" +
                "if(b.disabled)return 'SIGN_IN_DISABLED';" +
                "b.click();return 'SIGN_IN_CLICKED';})();";

        webView.evaluateJavascript(js, value -> {
            Log.d(TAG, "Sign in result: " + value);

            if (value != null && value.contains("SIGN_IN_CLICKED")) {
                signInClicked = true;
                password = "";
                showMessage("Sign In click ho gaya. CAPTCHA/OTP khud complete karein.");
                handler.postDelayed(this::waitForTrainSearchPage, 4000);
            } else {
                scheduleNextAttempt();
            }
        });
    }

    private void waitForTrainSearchPage() {
        if (webView == null || isFinishing() || searchAutomationStarted)
            return;

        String js =
                "(function(){return document.getElementById('origin')&&" +
                "document.getElementById('destination')&&" +
                "document.getElementById('jDate')?'READY':'WAIT';})();";

        webView.evaluateJavascript(js, value -> {
            if (value != null && value.contains("READY")) {
                searchAutomationStarted = true;
                startJourneyAutomation();
            } else {
                handler.postDelayed(this::waitForTrainSearchPage, 2500);
            }
        });
    }

    private String formatJourneyDate(String input) {
        try {
            SimpleDateFormat source =
                    new SimpleDateFormat("dd-MM-yyyy", Locale.US);
            source.setLenient(false);

            Date date = source.parse(input);

            return new SimpleDateFormat(
                    "dd/MM/yyyy", Locale.US).format(date);

        } catch (Exception ignored) {
            try {
                SimpleDateFormat source =
                        new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                source.setLenient(false);
                Date date = source.parse(input);
                return new SimpleDateFormat(
                        "dd/MM/yyyy", Locale.US).format(date);
            } catch (Exception e) {
                return "";
            }
        }
    }

    private void startJourneyAutomation() {
        if (fromStation.trim().isEmpty() ||
                toStation.trim().isEmpty() ||
                journeyDate.trim().isEmpty()) {
            showMessage("Saved Journey mein From, To ya Date missing hai.");
            return;
        }

        String date = formatJourneyDate(journeyDate);
        if (date.isEmpty()) {
            showMessage("Journey Date ka format samajh nahi aaya.");
            return;
        }

        fillStation("origin", fromStation.trim(), () ->
                fillStation("destination", toStation.trim(), () ->
                        selectJourneyDate(date, () ->
                                clickSearchTrains()
                        )
                )
        );
    }

    private void fillStation(
            String inputId,
            String stationValue,
            Runnable onSuccess) {

        String safeStation = JSONObject.quote(stationValue);

        String js =
                "(function(){" +
                "var e=document.getElementById(" +
                JSONObject.quote(inputId) + ");" +
                "if(!e)return 'INPUT_NOT_FOUND';" +
                "var s=Object.getOwnPropertyDescriptor(" +
                "HTMLInputElement.prototype,'value').set;" +
                "s.call(e," + safeStation + ");" +
                "e.dispatchEvent(new Event('input',{bubbles:true}));" +
                "e.dispatchEvent(new Event('keyup',{bubbles:true}));" +
                "e.dispatchEvent(new Event('change',{bubbles:true}));" +
                "e.focus();return 'TYPED';})();";

        webView.evaluateJavascript(js, result -> {
            if (result == null || !result.contains("TYPED")) {
                showMessage("Station field nahi mila: " + inputId);
                return;
            }

            handler.postDelayed(() ->
                    chooseExactStation(inputId, stationValue, onSuccess),
                    1800);
        });
    }

    private void chooseExactStation(
            String inputId,
            String stationValue,
            Runnable onSuccess) {

        String safeStation = JSONObject.quote(stationValue);

        String js =
                "(function(){" +
                "var target=" + safeStation + ".trim().toLowerCase();" +
                "var input=document.getElementById(" +
                JSONObject.quote(inputId) + ");" +
                "if(!input)return 'INPUT_NOT_FOUND';" +
                "var panels=[...document.querySelectorAll(" +
                "'.ui-autocomplete-panel li,.ui-autocomplete-items li," +
                "[role=option],.ui-autocomplete-list-item')];" +
                "var visible=panels.filter(e=>{" +
                "var r=e.getBoundingClientRect();" +
                "return r.width>0&&r.height>0&&getComputedStyle(e).display!=='none';});" +
                "var norm=s=>s.replace(/\\s+/g,' ').trim().toLowerCase();" +
                "var exact=visible.find(e=>norm(e.innerText||e.textContent||'')===target);" +
                "if(!exact)exact=visible.find(e=>norm(e.innerText||e.textContent||'')" +
                ".includes(target));" +
                "if(!exact)return 'OPTION_NOT_FOUND';" +
                "exact.click();return 'STATION_SELECTED';})();";

        webView.evaluateJavascript(js, result -> {
            Log.d(TAG, inputId + " selection: " + result);

            if (result != null && result.contains("STATION_SELECTED")) {
                handler.postDelayed(onSuccess, 700);
            } else {
                showMessage("Station ka exact suggestion nahi mila: " +
                        stationValue + ". Aage nahi badhe.");
            }
        });
    }
        private void selectJourneyDate(
            String targetDate,
            Runnable onSuccess) {

        String js =
                "(function(){" +
                "var input=document.getElementById('jDate');" +
                "if(!input)return 'DATE_INPUT_NOT_FOUND';" +
                "input.click();input.focus();" +
                "return 'CALENDAR_OPENED';})();";

        webView.evaluateJavascript(js, result -> {
            if (result == null || !result.contains("CALENDAR_OPENED")) {
                showMessage("Calendar open nahi hua.");
                return;
            }

            handler.postDelayed(
                    () -> moveCalendarToDate(targetDate, 0, onSuccess),
                    700
            );
        });
    }

    private void moveCalendarToDate(
            String targetDate,
            int tries,
            Runnable onSuccess) {

        if (tries > 24) {
            showMessage("Calendar ka target month nahi mila. Manual select karein.");
            return;
        }

        String[] parts = targetDate.split("/");
        if (parts.length != 3) {
            showMessage("Date format galat hai.");
            return;
        }

        int targetDay = Integer.parseInt(parts[0]);
        int targetMonth = Integer.parseInt(parts[1]);
        int targetYear = Integer.parseInt(parts[2]);

        String js =
                "(function(){" +
                "var input=document.getElementById('jDate');" +
                "var panel=document.querySelector(" +
                ".ui-datepicker:not([style*='display: none'])," +
                ".ui-datepicker);" +
                "if(!input||!panel)return 'CALENDAR_NOT_FOUND';" +
                "var month=panel.querySelector('.ui-datepicker-month');" +
                "var year=panel.querySelector('.ui-datepicker-year');" +
                "if(!month||!year)return 'MONTH_YEAR_NOT_FOUND';" +
                "return JSON.stringify({month:month.textContent.trim()," +
                "year:year.textContent.trim()});})();";

        webView.evaluateJavascript(js, value -> {
            try {
                if (value == null || value.equals("null") ||
                        value.contains("CALENDAR_NOT_FOUND")) {
                    showMessage("Calendar selector nahi mila. Manual select karein.");
                    return;
                }

                Object parsed = new JSONTokener(value).nextValue();
                String json = parsed instanceof String
                        ? (String) parsed : parsed.toString();

                JSONObject info = new JSONObject(json);

                int shownMonth = monthNumber(
                        info.optString("month", ""));
                int shownYear = Integer.parseInt(
                        info.optString("year", "0"));

                if (shownMonth < 1 || shownYear < 1) {
                    showMessage("Calendar month identify nahi hua.");
                    return;
                }

                int shown = shownYear * 12 + shownMonth;
                int target = targetYear * 12 + targetMonth;

                if (shown == target) {
                    clickCalendarDay(targetDay, onSuccess);
                } else {
                    clickCalendarArrow(target > shown, () ->
                            handler.postDelayed(
                                    () -> moveCalendarToDate(
                                            targetDate, tries + 1, onSuccess),
                                    400
                            )
                    );
                }

            } catch (Exception e) {
                Log.e(TAG, "Calendar read error", e);
                showMessage("Calendar read nahi hua. Manual select karein.");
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

    private void clickCalendarArrow(
            boolean next,
            Runnable onSuccess) {

        String selector = next
                ? ".ui-datepicker-next"
                : ".ui-datepicker-prev";

        String js =
                "(function(){" +
                "var e=document.querySelector(" +
                JSONObject.quote(selector) + ");" +
                "if(!e)return 'ARROW_NOT_FOUND';" +
                "e.click();return 'ARROW_CLICKED';})();";

        webView.evaluateJavascript(js, result -> {
            if (result != null && result.contains("ARROW_CLICKED")) {
                onSuccess.run();
            } else {
                showMessage("Calendar arrow nahi mila. Manual select karein.");
            }
        });
    }

    private void clickCalendarDay(
            int day,
            Runnable onSuccess) {

        String js =
                "(function(){" +
                "var cells=[...document.querySelectorAll(" +
                ".ui-datepicker-calendar td:not(.ui-datepicker-other-month) a," +
                ".ui-datepicker-calendar td:not(.ui-datepicker-other-month) span)];" +
                "var target=cells.find(e=>" +
                "e.textContent.trim()===" +
                JSONObject.quote(String.valueOf(day)) + ");" +
                "if(!target)return 'DAY_NOT_FOUND';" +
                "target.click();return 'DAY_SELECTED';})();";

        webView.evaluateJavascript(js, result -> {
            if (result != null && result.contains("DAY_SELECTED")) {
                handler.postDelayed(onSuccess, 500);
            } else {
                showMessage("Calendar mein exact date nahi mili. Manual select karein.");
            }
        });
    }

    private void clickSearchTrains() {
        String js =
                "(function(){" +
                "var b=document.querySelector('button.search_btn.train_Search');" +
                "if(!b)b=[...document.querySelectorAll('button')].find(e=>" +
                "(e.innerText||'').trim().toLowerCase()==='search trains');" +
                "if(!b)return 'SEARCH_BUTTON_NOT_FOUND';" +
                "if(b.disabled)return 'SEARCH_DISABLED';" +
                "b.click();return 'SEARCH_CLICKED';})();";

        webView.evaluateJavascript(js, result -> {
            Log.d(TAG, "Search Trains: " + result);

            if (result != null && result.contains("SEARCH_CLICKED")) {
                showMessage("Search Trains click ho gaya.");
            } else {
                showMessage("Search Trains button nahi mila. Khud click karein.");
            }
        });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
        diagnosticOutput = "";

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
