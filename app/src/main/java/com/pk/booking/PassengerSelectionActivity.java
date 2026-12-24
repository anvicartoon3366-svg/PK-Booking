package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PassengerSelectionActivity extends Activity {

    private LinearLayout selectionContainer;
    private TextView selectionCount;
    private TextView journeyDetails;

    private Spinner savedJourneySpinner;
    private Spinner savedAccountSpinner;

    private final ArrayList<Integer> selectedPassengers =
            new ArrayList<>();

    private final ArrayList<JSONObject> journeys =
            new ArrayList<>();

    private final ArrayList<Integer> accountIndexes =
            new ArrayList<>();

    private String from, to, journeyDate;
    private String travelClass, travelQuota;

    private boolean journeySpinnerReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger_selection);

        selectionContainer =
                findViewById(R.id.selectionContainer);

        selectionCount =
                findViewById(R.id.selectionCount);

        journeyDetails =
                findViewById(R.id.journeyDetails);

        savedJourneySpinner =
                findViewById(R.id.savedJourneySpinner);

        savedAccountSpinner =
                findViewById(R.id.savedAccountSpinner);

        Button continueButton =
                findViewById(R.id.btnContinueBooking);

        from = getIntent().getStringExtra("from_station");
        to = getIntent().getStringExtra("to_station");
        journeyDate = getIntent().getStringExtra("journey_date");
        travelClass = getIntent().getStringExtra("travel_class");
        travelQuota = getIntent().getStringExtra("travel_quota");

        loadJourneys();
        loadAccounts();
        loadPassengers();

        continueButton.setOnClickListener(
                v -> continueBooking());
    }

    private void loadJourneys() {

        journeys.clear();

        ArrayList<String> journeyLabels =
                new ArrayList<>();

        SharedPreferences preferences =
                getSharedPreferences(
                        "PKBookingJourneys",
                        MODE_PRIVATE
                );

        try {
            JSONArray array = new JSONArray(
                    preferences.getString(
                            "saved_journeys",
                            "[]"
                    )
            );

            for (int i = 0; i < array.length(); i++) {

                JSONObject journey =
                        array.getJSONObject(i);

                journeys.add(journey);

                journeyLabels.add(
                        journey.optString("from") +
                        " → " +
                        journey.optString("to") +
                        " | " +
                        journey.optString("date")
                );
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Saved journeys load nahi hui",
                    Toast.LENGTH_SHORT).show();
        }

        if (journeys.isEmpty()) {

            JSONObject currentJourney = new JSONObject();

            try {
                currentJourney.put("from",
                        from == null ? "" : from);

                currentJourney.put("to",
                        to == null ? "" : to);

                currentJourney.put("date",
                        journeyDate == null ? "" : journeyDate);

                currentJourney.put("class",
                        travelClass == null ? "" : travelClass);

                currentJourney.put("quota",
                        travelQuota == null ? "" : travelQuota);

                journeys.add(currentJourney);

                journeyLabels.add("Current Journey");

            } catch (Exception e) {
                journeyDetails.setText(
                        "Journey details unavailable");
            }
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        journeyLabels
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
                    View view,
                    int position,
                    long id) {

                showJourneyDetails(position);
            }

            @Override
            public void onNothingSelected(
                    android.widget.AdapterView<?> parent) {
            }
        });

        journeySpinnerReady = true;

        showJourneyDetails(0);
    }

    private void showJourneyDetails(int position) {

        if (position < 0 || position >= journeys.size()) {
            return;
        }

        JSONObject journey = journeys.get(position);

        journeyDetails.setText(
                "From: " + journey.optString("from") +
                "\nTo: " + journey.optString("to") +
                "\nDate: " + journey.optString("date") +
                "\nClass: " + journey.optString("class") +
                "\nQuota: " + journey.optString("quota")
        );

        from = journey.optString("from");
        to = journey.optString("to");
        journeyDate = journey.optString("date");
        travelClass = journey.optString("class");
        travelQuota = journey.optString("quota");
    }

    private void loadAccounts() {

        accountIndexes.clear();

        ArrayList<String> accountLabels =
                new ArrayList<>();

        IrctcAccountStore store =
                new IrctcAccountStore(this);

        List<JSONObject> accounts =
                store.getAccounts();

        for (int i = 0; i < accounts.size(); i++) {

            JSONObject account = accounts.get(i);

            accountIndexes.add(i);

            accountLabels.add(
                    account.optString("accountName") +
                    " (" +
                    account.optString("userId") +
                    ")"
            );
        }

        if (accountLabels.isEmpty()) {

            accountLabels.add(
                    "No IRCTC account saved - Add account first"
            );

            Toast.makeText(this,
                    "Pehle IRCTC ID section mein account add karein",
                    Toast.LENGTH_LONG).show();
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        accountLabels
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        savedAccountSpinner.setAdapter(adapter);

        savedAccountSpinner.setEnabled(
                !accountIndexes.isEmpty()
        );
    }

    private void loadPassengers() {

        selectionContainer.removeAllViews();
        selectedPassengers.clear();
        updateCount();

        SharedPreferences preferences =
                getSharedPreferences(
                        "PKBookingPassengers",
                        MODE_PRIVATE
                );

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString(
                            "passengers",
                            "[]"
                    )
            );

            if (passengers.length() == 0) {

                TextView empty = new TextView(this);

                empty.setText(
                        "No saved passengers. Please add passengers first."
                );

                empty.setTextSize(16);
                empty.setPadding(12, 25, 12, 25);

                selectionContainer.addView(empty);
                return;
            }

            for (int i = 0; i < passengers.length(); i++) {

                JSONObject passenger =
                        passengers.getJSONObject(i);

                final int index = i;

                CheckBox checkBox =
                        new CheckBox(this);

                checkBox.setText(
                        passenger.optString("name") +
                        " | Age: " +
                        passenger.optInt("age") +
                        " | " +
                        passenger.optString("gender") +
                        "\nBerth: " +
                        passenger.optString("berth")
                );

                checkBox.setTextSize(16);
                checkBox.setTextColor(0xFF102B49);
                checkBox.setPadding(12, 12, 12, 12);

                checkBox.setOnCheckedChangeListener(
                        (buttonView, checked) -> {

                    if (checked) {

                        if (selectedPassengers.size() >= 6) {

                            buttonView.setChecked(false);

                            Toast.makeText(this,
                                    "Maximum 6 passengers allowed",
                                    Toast.LENGTH_SHORT).show();

                            return;
                        }

                        selectedPassengers.add(index);

                    } else {

                        selectedPassengers.remove(
                                Integer.valueOf(index)
                        );
                    }

                    updateCount();
                });

                selectionContainer.addView(checkBox);
            }

        } catch (Exception e) {

            Toast.makeText(this,
                    "Passenger list load nahi hui",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void updateCount() {

        selectionCount.setText(
                "Selected: " +
                selectedPassengers.size()
        );
    }

    private void continueBooking() {

        if (journeys.isEmpty()) {
            Toast.makeText(this,
                    "Journey select karein",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (accountIndexes.isEmpty()) {
            Toast.makeText(this,
                    "Pehle IRCTC ID add karein",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (selectedPassengers.isEmpty()) {
            Toast.makeText(this,
                    "Kam se kam ek passenger select kijiye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedAccountPosition =
                savedAccountSpinner.getSelectedItemPosition();

        if (selectedAccountPosition < 0 ||
                selectedAccountPosition >= accountIndexes.size()) {

            Toast.makeText(this,
                    "Valid IRCTC account select karein",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        showJourneyDetails(
                savedJourneySpinner.getSelectedItemPosition()
        );

        int selectedAccountIndex =
                accountIndexes.get(selectedAccountPosition);

        Intent intent = new Intent(
                this,
                WebViewActivity.class
        );

        intent.putIntegerArrayListExtra(
                "selected_passengers",
                selectedPassengers
        );

        intent.putExtra("from_station", from);
        intent.putExtra("to_station", to);
        intent.putExtra("journey_date", journeyDate);
        intent.putExtra("travel_class", travelClass);
        intent.putExtra("travel_quota", travelQuota);

        intent.putExtra(
                "selected_account_index",
                selectedAccountIndex
        );

        startActivity(intent);
    }
}

