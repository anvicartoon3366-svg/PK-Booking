
package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PassengerSelectionActivity extends Activity {

    private TextView journeyDetails;
    private Spinner savedJourneySpinner;
    private Spinner savedAccountSpinner;

    private final ArrayList<JSONObject> journeys =
            new ArrayList<>();

    private final ArrayList<Integer> accountIndexes =
            new ArrayList<>();

    private String from, to, journeyDate;
    private String travelClass, travelQuota;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger_selection);

        journeyDetails = findViewById(R.id.journeyDetails);
        savedJourneySpinner = findViewById(R.id.savedJourneySpinner);
        savedAccountSpinner = findViewById(R.id.savedAccountSpinner);

        Button bookNow = findViewById(R.id.btnContinueBooking);

        from = getIntent().getStringExtra("from_station");
        to = getIntent().getStringExtra("to_station");
        journeyDate = getIntent().getStringExtra("journey_date");
        travelClass = getIntent().getStringExtra("travel_class");
        travelQuota = getIntent().getStringExtra("travel_quota");

        loadJourneys();
        loadAccounts();

        bookNow.setOnClickListener(v -> continueBooking());
    }

    private void loadJourneys() {

        journeys.clear();

        ArrayList<String> labels = new ArrayList<>();

        SharedPreferences preferences =
                getSharedPreferences("PKBookingJourneys", MODE_PRIVATE);

        try {
            JSONArray array = new JSONArray(
                    preferences.getString("saved_journeys", "[]")
            );

            for (int i = 0; i < array.length(); i++) {
                JSONObject journey = array.getJSONObject(i);
                journeys.add(journey);

                labels.add(
                        journey.optString("from") + " → " +
                        journey.optString("to") + " | " +
                        journey.optString("date")
                );
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Saved journeys load nahi hui",
                    Toast.LENGTH_SHORT).show();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                labels
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        savedJourneySpinner.setAdapter(adapter);

        savedJourneySpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

            @Override
            public void onItemSelected(
                    android.widget.AdapterView<?> parent,
                    android.view.View view,
                    int position,
                    long id) {
                showJourneyDetails(position);
            }

            @Override
            public void onNothingSelected(
                    android.widget.AdapterView<?> parent) {
            }
        });

        showJourneyDetails(0);
    }

    private void showJourneyDetails(int position) {

        if (position < 0 || position >= journeys.size()) {
            journeyDetails.setText("No saved journey available");
            return;
        }

        JSONObject journey = journeys.get(position);

        from = journey.optString("from");
        to = journey.optString("to");
        journeyDate = journey.optString("date");
        travelClass = journey.optString("class");
        travelQuota = journey.optString("quota");

        journeyDetails.setText(
                "From: " + from +
                "\nTo: " + to +
                "\nDate: " + journeyDate +
                "\nClass: " + travelClass +
                "\nQuota: " + travelQuota
        );
    }

    private void loadAccounts() {

        accountIndexes.clear();

        ArrayList<String> labels = new ArrayList<>();

        IrctcAccountStore store = new IrctcAccountStore(this);
        List<JSONObject> accounts = store.getAccounts();

        for (int i = 0; i < accounts.size(); i++) {
            JSONObject account = accounts.get(i);

            accountIndexes.add(i);

            labels.add(
                    account.optString("accountName") +
                    " (" + account.optString("userId") + ")"
            );
        }

        if (labels.isEmpty()) {
            labels.add("No IRCTC account saved - Add account first");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                labels
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        savedAccountSpinner.setAdapter(adapter);
        savedAccountSpinner.setEnabled(!accountIndexes.isEmpty());
    }

    private void continueBooking() {

        if (journeys.isEmpty()) {
            Toast.makeText(this,
                    "Pehle Passenger Details mein Journey Save karein",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (accountIndexes.isEmpty()) {
            Toast.makeText(this,
                    "Pehle IRCTC ID add karein",
                    Toast.LENGTH_LONG).show();
            return;
        }

        int journeyPosition =
                savedJourneySpinner.getSelectedItemPosition();

        if (journeyPosition < 0 || journeyPosition >= journeys.size()) {
            Toast.makeText(this,
                    "Journey select karein",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int accountPosition =
                savedAccountSpinner.getSelectedItemPosition();

        if (accountPosition < 0 || accountPosition >= accountIndexes.size()) {
            Toast.makeText(this,
                    "Valid IRCTC ID select karein",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        showJourneyDetails(journeyPosition);

        int accountIndex = accountIndexes.get(accountPosition);

        Intent intent = new Intent(
                PassengerSelectionActivity.this,
                WebViewActivity.class
        );

        intent.putExtra("from_station", from);
        intent.putExtra("to_station", to);
        intent.putExtra("journey_date", journeyDate);
        intent.putExtra("travel_class", travelClass);
        intent.putExtra("travel_quota", travelQuota);
        intent.putExtra("selected_account_index", accountIndex);

        startActivity(intent);
    }
}
