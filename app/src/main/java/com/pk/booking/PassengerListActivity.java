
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
            startActivity(new Intent(
                    this, PassengerActivity.class));
        });

        loadPassengers();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (passengerContainer != null) {
            loadPassengers();
        }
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

                String name = passenger.optString("name");
                int age = passenger.optInt("age");
                String gender = passenger.optString("gender");
                String berth = passenger.optString("berth");
                boolean senior = passenger.optBoolean(
                        "seniorCitizen", false);

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(16, 16, 16, 16);
                card.setBackgroundColor(0xFFFFFFFF);

                LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);
                cardParams.bottomMargin = 16;
                card.setLayoutParams(cardParams);

                TextView details = new TextView(this);
                details.setText(
                        "Name: " + name +
                        "\nAge: " + age +
                        "\nGender: " + gender +
                        "\nBerth: " + berth +
                        "\nSenior Citizen: " + (senior ? "Yes" : "No")
                );
                details.setTextSize(16);
                details.setTextColor(0xFF102B49);
                card.addView(details);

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
