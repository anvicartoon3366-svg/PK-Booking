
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

        showJourneyInfo(from, to, date, travelClass, quota, selected);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int progress) {
                progressBar.setProgress(progress);
                progressBar.setVisibility(
                        progress == 100 ? ProgressBar.GONE : ProgressBar.VISIBLE);
            }
        });

        webView.loadUrl(
                "https://www.irctc.co.in/nget/train-search");
    }

    private void showJourneyInfo(
            String from,
            String to,
            String date,
            String travelClass,
            String quota,
            ArrayList<Integer> selected) {

        if (journeyInfo == null) return;

        StringBuilder info = new StringBuilder();

        info.append("Journey: ")
                .append(value(from))
                .append(" → ")
                .append(value(to))
                .append("\nDate: ")
                .append(value(date))
                .append("\nClass: ")
                .append(value(travelClass))
                .append("\nQuota: ")
                .append(value(quota));

        SharedPreferences preferences =
                getSharedPreferences(
                        "PKBookingPassengers", MODE_PRIVATE);

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            info.append("\nSelected Passengers:");

            if (selected != null) {
                for (Integer index : selected) {
                    if (index >= 0 && index < passengers.length()) {
                        JSONObject passenger =
                                passengers.getJSONObject(index);

                        info.append("\n• ")
                                .append(passenger.optString("name"))
                                .append(" (Age: ")
                                .append(passenger.optInt("age"))
                                .append(")");
                    }
                }
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Passenger details read nahi hui",
                    Toast.LENGTH_SHORT).show();
        }

        journeyInfo.setText(info.toString());
    }

    private String value(String text) {
        return text == null || text.trim().isEmpty()
                ? "Not provided" : text;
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
