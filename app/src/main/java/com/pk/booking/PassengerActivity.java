
package com.pk.booking;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class PassengerActivity extends Activity {

    private EditText nameInput, ageInput;
    private Spinner genderInput, berthInput;
    private CheckBox seniorCitizen;
    private SharedPreferences preferences;
    private int editIndex = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger);

        preferences = getSharedPreferences(
                "PKBookingPassengers", MODE_PRIVATE);

        nameInput = findViewById(R.id.passengerName);
        ageInput = findViewById(R.id.passengerAge);
        genderInput = findViewById(R.id.passengerGender);
        berthInput = findViewById(R.id.berthPreference);
        seniorCitizen = findViewById(R.id.seniorCitizen);

        Button saveButton = findViewById(R.id.addPassenger);

        editIndex = getIntent().getIntExtra(
                "passenger_index", -1);

        if (editIndex >= 0) {
            loadPassenger();
            saveButton.setText("UPDATE PASSENGER");
        }

        saveButton.setOnClickListener(v -> savePassenger());
    }

    private void loadPassenger() {
        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            if (editIndex >= passengers.length()) {
                Toast.makeText(this,
                        "Passenger nahi mila",
                        Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            JSONObject passenger =
                    passengers.getJSONObject(editIndex);

            nameInput.setText(passenger.optString("name"));
            ageInput.setText(String.valueOf(
                    passenger.optInt("age")));

            setSpinnerValue(genderInput,
                    passenger.optString("gender"));

            setSpinnerValue(berthInput,
                    passenger.optString("berth"));

            seniorCitizen.setChecked(
                    passenger.optBoolean("seniorCitizen", false));

        } catch (Exception e) {
            Toast.makeText(this,
                    "Details load nahi hui: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void setSpinnerValue(
            Spinner spinner, String value) {

        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i)
                    .toString().equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                return;
            }
        }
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

        if (genderInput.getSelectedItemPosition() == 0) {
            Toast.makeText(this,
                    "Gender select kijiye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int age;

        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            Toast.makeText(this,
                    "Valid age bhariye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (age < 1 || age > 120) {
            Toast.makeText(this,
                    "Age 1 se 120 ke beech honi chahiye",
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
                    genderInput.getSelectedItem().toString());
            passenger.put("berth",
                    berthInput.getSelectedItem().toString());
            passenger.put("seniorCitizen",
                    seniorCitizen.isChecked());

            if (editIndex >= 0) {
                if (editIndex >= passengers.length()) {
                    Toast.makeText(this,
                            "Passenger nahi mila",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                passengers.put(editIndex, passenger);
            } else {
                passengers.put(passenger);
            }

            boolean saved = preferences.edit()
                    .putString("passengers", passengers.toString())
                    .commit();

            if (!saved) {
                throw new Exception("Storage write failed");
            }

            Toast.makeText(this,
                    editIndex >= 0
                            ? "Passenger updated"
                            : "Passenger saved",
                    Toast.LENGTH_SHORT).show();

            finish();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Save error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
