package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class PassengerListActivity extends Activity {

    private SharedPreferences preferences;
    private LinearLayout passengerContainer;
    private TextView passengerCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger_list);

        preferences = getSharedPreferences(
                "PKBookingPassengers", MODE_PRIVATE);

        passengerContainer = findViewById(R.id.passengerContainer);
        passengerCount = findViewById(R.id.passengerCount);

        Button addButton = findViewById(R.id.btnAddPassenger);

        addButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, PassengerActivity.class);
            startActivity(intent);
        });

        loadPassengers();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPassengers();
    }

    private void loadPassengers() {
        passengerContainer.removeAllViews();

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            passengerCount.setText(
                    "Total Passengers: " + passengers.length());

            if (passengers.length() == 0) {
                TextView empty = new TextView(this);
                empty.setText("No saved passengers yet.");
                empty.setTextSize(16);
                empty.setPadding(12, 20, 12, 20);
                passengerContainer.addView(empty);
                return;
            }

            for (int i = 0; i < passengers.length(); i++) {

                JSONObject passenger = passengers.getJSONObject(i);
                final int index = i;

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(16, 16, 16, 16);
                card.setBackgroundColor(0xFFFFFFFF);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);

                params.bottomMargin = 16;
                card.setLayoutParams(params);

                TextView details = new TextView(this);

                details.setText(
                        "Name: " + passenger.optString("name") +
                        "\nAge: " + passenger.optInt("age") +
                        "\nGender: " + passenger.optString("gender") +
                        "\nBerth: " + passenger.optString("berth") +
                        "\nSenior Citizen: " +
                        (passenger.optBoolean("seniorCitizen")
                                ? "Yes" : "No"));

                details.setTextSize(16);
                details.setTextColor(0xFF102B49);
                card.addView(details);

                Button editButton = new Button(this);
                editButton.setText("EDIT PASSENGER");

                editButton.setOnClickListener(v -> {
                    Intent intent = new Intent(
                            this, PassengerActivity.class);

                    intent.putExtra("passenger_index", index);
                    startActivity(intent);
                });

                card.addView(editButton);

                Button deleteButton = new Button(this);
                deleteButton.setText("DELETE PASSENGER");

                deleteButton.setOnClickListener(v ->
                        deletePassenger(index));

                card.addView(deleteButton);

                passengerContainer.addView(card);
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Passenger list load nahi hui",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void deletePassenger(int index) {
        try {
            JSONArray oldList = new JSONArray(
                    preferences.getString("passengers", "[]"));

            JSONArray newList = new JSONArray();

            for (int i = 0; i < oldList.length(); i++) {
                if (i != index) {
                    newList.put(oldList.getJSONObject(i));
                }
            }

            preferences.edit()
                    .putString("passengers", newList.toString())
                    .apply();

            Toast.makeText(this,
                    "Passenger deleted",
                    Toast.LENGTH_SHORT).show();

            loadPassengers();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Delete nahi ho paya",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
