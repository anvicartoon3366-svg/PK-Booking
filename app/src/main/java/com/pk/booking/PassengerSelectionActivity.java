package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

public class PassengerSelectionActivity extends Activity {

    private LinearLayout selectionContainer;
    private TextView selectionCount;

    private final ArrayList<Integer> selectedPassengers =
            new ArrayList<>();

    private String from, to, journeyDate;
    private String travelClass, travelQuota;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger_selection);

        selectionContainer =
                findViewById(R.id.selectionContainer);

        selectionCount =
                findViewById(R.id.selectionCount);

        Button continueButton =
                findViewById(R.id.btnContinueBooking);

        from = getIntent().getStringExtra("from_station");
        to = getIntent().getStringExtra("to_station");
        journeyDate = getIntent().getStringExtra("journey_date");
        travelClass = getIntent().getStringExtra("travel_class");
        travelQuota = getIntent().getStringExtra("travel_quota");

        loadPassengers();

        continueButton.setOnClickListener(
                v -> continueBooking());
    }

    private void loadPassengers() {

        selectionContainer.removeAllViews();
        selectedPassengers.clear();
        updateCount();

        SharedPreferences preferences =
                getSharedPreferences(
                        "PKBookingPassengers", MODE_PRIVATE);

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            if (passengers.length() == 0) {
                TextView empty = new TextView(this);
                empty.setText(
                        "No saved passengers. Please add passengers first.");
                empty.setTextSize(16);
                empty.setPadding(12, 25, 12, 25);
                selectionContainer.addView(empty);
                return;
            }

            for (int i = 0; i < passengers.length(); i++) {

                JSONObject passenger =
                        passengers.getJSONObject(i);

                final int index = i;

                CheckBox checkBox = new CheckBox(this);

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
                                Integer.valueOf(index));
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
                "Selected: " + selectedPassengers.size());
    }

    private void continueBooking() {

        if (selectedPassengers.isEmpty()) {
            Toast.makeText(this,
                    "Kam se kam ek passenger select kijiye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(
                this, WebViewActivity.class);

        intent.putIntegerArrayListExtra(
                "selected_passengers",
                selectedPassengers);

        intent.putExtra("from_station", from);
        intent.putExtra("to_station", to);
        intent.putExtra("journey_date", journeyDate);
        intent.putExtra("travel_class", travelClass);
        intent.putExtra("travel_quota", travelQuota);

        startActivity(intent);
    }
}

