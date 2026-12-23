
package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

public class PassengerActivity extends Activity {

    private EditText nameInput, ageInput;
    private Spinner genderSpinner, berthSpinner;
    private CheckBox seniorCitizen;
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger);

        nameInput = findViewById(R.id.passengerName);
        ageInput = findViewById(R.id.passengerAge);
        genderSpinner = findViewById(R.id.passengerGender);
        berthSpinner = findViewById(R.id.berthPreference);
        seniorCitizen = findViewById(R.id.seniorCitizen);
        Button saveButton = findViewById(R.id.addPassenger);

        preferences = getSharedPreferences(
                "PKBookingPassengers", MODE_PRIVATE);

        setSpinner(genderSpinner, new String[]{
                "Select Gender", "Male", "Female", "Transgender"
        });

        setSpinner(berthSpinner, new String[]{
                "No Preference", "Lower", "Middle",
                "Upper", "Side Lower", "Side Upper"
        });

        saveButton.setOnClickListener(v -> savePassenger());
    }

    private void setSpinner(Spinner spinner, String[] values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                values
        );
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void savePassenger() {
        String name = nameInput.getText().toString().trim();
        String ageText = ageInput.getText().toString().trim();

        if (name.isEmpty() || ageText.isEmpty()) {
            Toast.makeText(this,
                    "Name aur age bhariye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Valid age bhariye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (age < 1 || age > 120) {
            Toast.makeText(this, "Age 1 se 120 ke beech honi chahiye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (genderSpinner.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Gender select karein",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            JSONObject passenger = new JSONObject();
            passenger.put("name", name);
            passenger.put("age", age);
            passenger.put("gender",
                    genderSpinner.getSelectedItem().toString());
            passenger.put("berth",
                    berthSpinner.getSelectedItem().toString());
            passenger.put("seniorCitizen",
                    seniorCitizen.isChecked());

            passengers.put(passenger);

            preferences.edit()
                    .putString("passengers", passengers.toString())
                    .apply();

            Toast.makeText(this,
                    "Passenger successfully saved!",
                    Toast.LENGTH_LONG).show();

            nameInput.setText("");
            ageInput.setText("");
            genderSpinner.setSelection(0);
            berthSpinner.setSelection(0);
            seniorCitizen.setChecked(false);

        } catch (Exception e) {
            Toast.makeText(this,
                    "Passenger save nahi hua",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
