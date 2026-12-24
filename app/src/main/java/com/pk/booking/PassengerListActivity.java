package com.pk.booking;

import android.app.Activity;
import android.app.AlertDialog;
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
            Intent intent = new Intent(
                    this, PassengerActivity.class);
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

                JSONObject passenger =
                        passengers.getJSONObject(i);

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

                StringBuilder info = new StringBuilder();

                info.append("Name: ")
                        .append(passenger.optString("name"));

                info.append("\nAge: ")
                        .append(passenger.optInt("age"));

                info.append("\nGender: ")
                        .append(passenger.optString("gender"));

                info.append("\nBerth: ")
                        .append(passenger.optString("berth"));

                info.append("\nOpt Berth: ")
                        .append(passenger.optString("optBerth"));

                info.append("\nMeal: ")
                        .append(passenger.optString("meal"));

                info.append("\nBed Roll: ")
                        .append(passenger.optString("bedRoll"));

                info.append("\nSenior Citizen: ")
                        .append(passenger.optBoolean(
                                "seniorCitizen") ? "Yes" : "No");

                info.append("\nTravel Insurance: ")
                        .append(passenger.optString("travelInsurance"));

                info.append("\nNo Food: ")
                        .append(passenger.optBoolean("noFood")
                                ? "Yes" : "No");

                info.append("\nAuto Upgradation: ")
                        .append(passenger.optBoolean("autoUpgradation")
                                ? "Yes" : "No");

                info.append("\nConfirmed Berth Only: ")
                        .append(passenger.optBoolean("confirmedOnly")
                                ? "Yes" : "No");

                info.append("\nBooking Preference: ")
                        .append(passenger.optString(
                                "bookingPreference"));

                info.append("\nCoach Preference: ")
                        .append(passenger.optString(
                                "coachPreference"));

                info.append("\nCoach ID: ")
                        .append(passenger.optString("coachId"));

                info.append("\nMobile: ")
                        .append(passenger.optString("mobileNumber"));

                details.setText(info.toString());
                details.setTextSize(15);
                details.setTextColor(0xFF102B49);

                card.addView(details);

                // CHILD DETAILS

                JSONArray children =
                        passenger.optJSONArray("children");

                if (children != null && children.length() > 0) {

                    TextView childHeading = new TextView(this);
                    childHeading.setText("\nCHILD DETAILS");
                    childHeading.setTextSize(17);
                    childHeading.setTextColor(0xFF123B70);
                    childHeading.setTypeface(null, 1);

                    card.addView(childHeading);

                    for (int j = 0; j < children.length(); j++) {

                        JSONObject child =
                                children.optJSONObject(j);

                        if (child == null) continue;

                        TextView childDetails = new TextView(this);

                        childDetails.setText(
                                (j + 1) + ". " +
                                child.optString("name") +
                                "\nAge: " + child.optInt("age") +
                                "\nGender: " +
                                child.optString("gender")
                        );

                        childDetails.setTextSize(14);
                        childDetails.setTextColor(0xFF26384D);

                        card.addView(childDetails);
                    }
                }

                // GST DETAILS

                TextView gstDetails = new TextView(this);

                gstDetails.setText(
                        "\nGST DETAILS" +
                        "\nGSTIN: " + passenger.optString("gstNumber") +
                        "\nName: " + passenger.optString("gstName") +
                        "\nAddress: " + passenger.optString("gstAddress") +
                        "\nStreet: " + passenger.optString("gstStreet") +
                        "\nPIN: " + passenger.optString("gstPin") +
                        "\nArea: " + passenger.optString("gstArea") +
                        "\nCity: " + passenger.optString("gstCity")
                );

                gstDetails.setTextSize(14);
                gstDetails.setTextColor(0xFF26384D);
                card.addView(gstDetails);

                // EDIT BUTTON

                Button editButton = new Button(this);
                editButton.setText("EDIT PASSENGER");

                editButton.setOnClickListener(v -> {

                    Intent intent = new Intent(
                            this, PassengerActivity.class);

                    intent.putExtra("passenger_index", index);
                    startActivity(intent);
                });

                card.addView(editButton);

                // DELETE BUTTON

                Button deleteButton = new Button(this);
                deleteButton.setText("DELETE PASSENGER");

                deleteButton.setOnClickListener(v ->
                        confirmDelete(index,
                                passenger.optString("name")));

                card.addView(deleteButton);

                passengerContainer.addView(card);
            }

        } catch (Exception e) {

            Toast.makeText(this,
                    "Passenger list load nahi hui",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete(int index, String name) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Passenger?")
                .setMessage(
                        "Kya aap " + name +
                        " ko delete karna chahte hain?")
                .setPositiveButton("YES", (dialog, which) -> {
                    deletePassenger(index);
                })
                .setNegativeButton("NO", null)
                .show();
    }

    private void deletePassenger(int index) {

        try {
            JSONArray oldList = new JSONArray(
                    preferences.getString("passengers", "[]"));

            if (index < 0 || index >= oldList.length()) {
                Toast.makeText(this,
                        "Passenger nahi mila",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            JSONArray newList = new JSONArray();

            for (int i = 0; i < oldList.length(); i++) {

                if (i != index) {
                    newList.put(oldList.getJSONObject(i));
                }
            }

            boolean saved = preferences.edit()
                    .putString("passengers", newList.toString())
                    .commit();

            if (!saved) {
                throw new Exception("Storage write failed");
            }

            Toast.makeText(this,
                    "Passenger deleted successfully",
                    Toast.LENGTH_SHORT).show();

            loadPassengers();

        } catch (Exception e) {

            Toast.makeText(this,
                    "Delete nahi ho paya",
                    Toast.LENGTH_SHORT).show();
        }
    }
}

