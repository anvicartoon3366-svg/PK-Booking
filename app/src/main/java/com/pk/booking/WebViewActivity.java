package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;

import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import android.widget.ProgressBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class WebViewActivity extends Activity {

    private static final String PREF_NAME = "PK_BOOKING";
    private static final String PASSENGERS_KEY = "passengers";

    private WebView webView;
    private ProgressBar progressBar;
    private TextView journeyInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_webview);

        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        journeyInfo = findViewById(R.id.journeyInfo);

        String from =
                getIntent().getStringExtra("from_station");

        String to =
                getIntent().getStringExtra("to_station");

        String date =
                getIntent().getStringExtra("journey_date");

        String travelClass =
                getIntent().getStringExtra("travel_class");

        String quota =
                getIntent().getStringExtra("travel_quota");

        ArrayList<Integer> selected =
                getIntent().getIntegerArrayListExtra(
                        "selected_passengers"
                );

        int accountIndex = getIntent().getIntExtra(
                "selected_account_index",
                getIntent().getIntExtra("account_index", -1)
        );

        String accountInfo =
                getSelectedAccountInfo(accountIndex);

        showJourneyInfo(
                from,
                to,
                date,
                travelClass,
                quota,
                selected,
                accountInfo
        );

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onProgressChanged(
                    WebView view,
                    int progress) {

                if (progressBar != null) {

                    progressBar.setProgress(progress);

                    progressBar.setVisibility(
                            progress == 100
                                    ? ProgressBar.GONE
                                    : ProgressBar.VISIBLE
                    );
                }
            }
        });

        webView.loadUrl(
                "https://www.irctc.co.in/nget/train-search"
        );
    }

    private String getSelectedAccountInfo(int index) {

        if (index < 0) {
            return "No IRCTC account selected";
        }

        try {

            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            List<JSONObject> accounts =
                    store.getAccounts();

            if (index >= accounts.size()) {
                return "Selected IRCTC account not found";
            }

            JSONObject account =
                    accounts.get(index);

            String name =
                    account.optString(
                            "accountName",
                            "IRCTC Account"
                    );

            String userId =
                    account.optString(
                            "userId",
                            ""
                    );

            return "IRCTC Account: " + name
                    + "\nUser ID: " + userId;

        } catch (Exception e) {

            return "IRCTC account details unavailable";
        }
    }

    private void showJourneyInfo(
            String from,
            String to,
            String date,
            String travelClass,
            String quota,
            ArrayList<Integer> selected,
            String accountInfo) {

        if (journeyInfo == null) {
            return;
        }

        StringBuilder info = new StringBuilder();

        info.append("PK BOOKING")
                .append("\n\nJourney: ")
                .append(value(from))
                .append(" → ")
                .append(value(to))
                .append("\nDate: ")
                .append(value(date))
                .append("\nClass: ")
                .append(value(travelClass))
                .append("\nQuota: ")
                .append(value(quota))
                .append("\n\n")
                .append(accountInfo)
                .append("\n\nSelected Passengers:");

        SharedPreferences preferences =
                getSharedPreferences(
                        PREF_NAME,
                        MODE_PRIVATE
                );

        try {

            JSONArray passengers =
                    new JSONArray(
                            preferences.getString(
                                    PASSENGERS_KEY,
                                    "[]"
                            )
                    );

            if (selected != null && !selected.isEmpty()) {

                for (Integer index : selected) {

                    if (index != null) {
                        appendPassenger(
                                info,
                                passengers,
                                index
                        );
                    }
                }

            } else if (passengers.length() > 0) {

                for (int i = 0;
                     i < passengers.length();
                     i++) {

                    appendPassenger(
                            info,
                            passengers,
                            i
                    );
                }

            } else {

                info.append("\nNo passenger saved");
            }

        } catch (Exception e) {

            info.append("\nPassenger details unavailable");
        }

        journeyInfo.setText(info.toString());
    }

    private void appendPassenger(
            StringBuilder info,
            JSONArray passengers,
            int index) {

        if (index < 0 ||
                index >= passengers.length()) {
            return;
        }

        JSONObject passenger =
                passengers.optJSONObject(index);

        if (passenger == null) {
            return;
        }

        info.append("\n• ")
                .append(passenger.optString("name", ""))
                .append(" (Age: ")
                .append(passenger.optString("age", ""))
                .append(", Gender: ")
                .append(passenger.optString("gender", ""))
                .append(", Berth: ")
                .append(passenger.optString("berth", ""))
                .append(")");
    }

    private String value(String text) {

        return text == null ||
                text.trim().isEmpty()
                ? "Not provided"
                : text;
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

        if (webView != null) {

            webView.stopLoading();
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}

