
package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class WebViewActivity extends Activity {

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

        String from = getIntent().getStringExtra("from_station");
        String to = getIntent().getStringExtra("to_station");
        String date = getIntent().getStringExtra("journey_date");
        String travelClass = getIntent().getStringExtra("travel_class");
        String quota = getIntent().getStringExtra("travel_quota");

        ArrayList<Integer> selected =
                getIntent().getIntegerArrayListExtra(
                        "selected_passengers");

        int accountIndex =
                getIntent().getIntExtra("selected_account_index", -1);

        String accountInfo = getSelectedAccountInfo(accountIndex);

        showJourneyInfo(
                from, to, date, travelClass,
                quota, selected, accountInfo
        );

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int progress) {
                progressBar.setProgress(progress);
                progressBar.setVisibility(
                        progress == 100
                                ? ProgressBar.GONE
                                : ProgressBar.VISIBLE
                );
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

            JSONObject account = accounts.get(index);

            String name =
                    account.optString("accountName", "IRCTC Account");

            String userId =
                    account.optString("userId", "");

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

        if (journeyInfo == null) return;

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
                        "PKBookingPassengers",
                        MODE_PRIVATE
                );

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]")
            );

            if (selected != null && !selected.isEmpty()) {

                for (Integer index : selected) {

                    if (index != null
                            && index >= 0
                            && index < passengers.length()) {

                        JSONObject passenger =
                                passengers.getJSONObject(index);

                        info.append("\n• ")
                                .append(passenger.optString("name"))
                                .append(" (Age: ")
                                .append(passenger.optInt("age"))
                                .append(")");
                    }
                }

            } else {
                info.append("\nNo passenger selected");
            }

        } catch (Exception e) {
            info.append("\nPassenger details unavailable");
        }

        journeyInfo.setText(info.toString());
    }

    private String value(String text) {
        return text == null || text.trim().isEmpty()
                ? "Not provided"
                : text;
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
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
