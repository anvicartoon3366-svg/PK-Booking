
package com.pk.booking;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class PassengerActivity extends Activity {

    private EditText nameInput, ageInput;
    private EditText gstNumber, gstName, gstAddress;
    private EditText gstStreet, gstPin, gstArea, gstCity;
    private EditText coachId, mobileNumber;

    private EditText childName, childAge;
    private Spinner childGender;
    private LinearLayout childList;
    private JSONArray children = new JSONArray();

    private Spinner genderInput, berthInput;
    private Spinner optBerth, selectMeal, bedRoll;
    private Spinner travelInsurance, bookingPreference;
    private Spinner coachPreference;

    private CheckBox seniorCitizen, noFood;
    private CheckBox autoUpgradation, confirmedOnly;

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

        optBerth = findViewById(R.id.optBerth);
        selectMeal = findViewById(R.id.selectMeal);
        bedRoll = findViewById(R.id.bedRoll);

        seniorCitizen = findViewById(R.id.seniorCitizen);

        childName = findViewById(R.id.childName);
        childAge = findViewById(R.id.childAge);
        childGender = findViewById(R.id.childGender);

        gstNumber = findViewById(R.id.gstNumber);
        gstName = findViewById(R.id.gstName);
        gstAddress = findViewById(R.id.gstAddress);
        gstStreet = findViewById(R.id.gstStreet);
        gstPin = findViewById(R.id.gstPin);
        gstArea = findViewById(R.id.gstArea);
        gstCity = findViewById(R.id.gstCity);

        travelInsurance = findViewById(R.id.travelInsurance);
        noFood = findViewById(R.id.noFood);
        autoUpgradation = findViewById(R.id.autoUpgradation);
        confirmedOnly = findViewById(R.id.confirmedOnly);

        bookingPreference = findViewById(R.id.bookingPreference);
        coachPreference = findViewById(R.id.coachPreference);

        coachId = findViewById(R.id.coachId);
        mobileNumber = findViewById(R.id.mobileNumber);

        Button saveButton = findViewById(R.id.addPassenger);

        editIndex = getIntent().getIntExtra(
                "passenger_index", -1);

        if (editIndex >= 0) {
            loadPassenger();
            saveButton.setText("UPDATE ALL DATA");
        }

        saveButton.setOnClickListener(v -> savePassenger());
    }

    private void setSpinnerValue(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i)
                    .toString().equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void loadPassenger() {
        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            if (editIndex >= passengers.length()) {
                Toast.makeText(this,
                        "Passenger not found",
                        Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            JSONObject p = passengers.getJSONObject(editIndex);

            nameInput.setText(p.optString("name"));
            ageInput.setText(String.valueOf(p.optInt("age")));

            setSpinnerValue(genderInput, p.optString("gender"));
            setSpinnerValue(berthInput, p.optString("berth"));
            setSpinnerValue(optBerth, p.optString("optBerth"));
            setSpinnerValue(selectMeal, p.optString("meal"));
            setSpinnerValue(bedRoll, p.optString("bedRoll"));

            seniorCitizen.setChecked(
                    p.optBoolean("seniorCitizen"));

            gstNumber.setText(p.optString("gstNumber"));
            gstName.setText(p.optString("gstName"));
            gstAddress.setText(p.optString("gstAddress"));
            gstStreet.setText(p.optString("gstStreet"));
            gstPin.setText(p.optString("gstPin"));
            gstArea.setText(p.optString("gstArea"));
            gstCity.setText(p.optString("gstCity"));

            setSpinnerValue(travelInsurance,
                    p.optString("travelInsurance"));

            noFood.setChecked(p.optBoolean("noFood"));
            autoUpgradation.setChecked(
                    p.optBoolean("autoUpgradation"));
            confirmedOnly.setChecked(
                    p.optBoolean("confirmedOnly"));

            setSpinnerValue(bookingPreference,
                    p.optString("bookingPreference"));

            setSpinnerValue(coachPreference,
                    p.optString("coachPreference"));

            coachId.setText(p.optString("coachId"));
            mobileNumber.setText(p.optString("mobileNumber"));

            children = p.optJSONArray("children");
            if (children == null) {
                children = new JSONArray();
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Could not load passenger",
                    Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void savePassenger() {

        String name = nameInput.getText().toString().trim();
        String ageText = ageInput.getText().toString().trim();

        if (name.isEmpty() || ageText.isEmpty()) {
            Toast.makeText(this,
                    "Name and age are required",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (genderInput.getSelectedItemPosition() == 0) {
            Toast.makeText(this,
                    "Please select gender",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int age;

        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            Toast.makeText(this,
                    "Enter valid age",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (age < 1 || age > 120) {
            Toast.makeText(this,
                    "Age must be between 1 and 120",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String mobile = mobileNumber.getText().toString().trim();

        if (!mobile.isEmpty()
                && !mobile.matches("[0-9+ -]{7,15}")) {
            Toast.makeText(this,
                    "Enter valid mobile number",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            JSONObject p = new JSONObject();

            p.put("name", name);
            p.put("age", age);
            p.put("gender",
                    genderInput.getSelectedItem().toString());
            p.put("berth",
                    berthInput.getSelectedItem().toString());
            p.put("optBerth",
                    optBerth.getSelectedItem().toString());
            p.put("meal",
                    selectMeal.getSelectedItem().toString());
            p.put("bedRoll",
                    bedRoll.getSelectedItem().toString());

            p.put("seniorCitizen", seniorCitizen.isChecked());

            p.put("gstNumber", gstNumber.getText().toString().trim());
            p.put("gstName", gstName.getText().toString().trim());
            p.put("gstAddress", gstAddress.getText().toString().trim());
            p.put("gstStreet", gstStreet.getText().toString().trim());
            p.put("gstPin", gstPin.getText().toString().trim());
            p.put("gstArea", gstArea.getText().toString().trim());
            p.put("gstCity", gstCity.getText().toString().trim());

            p.put("travelInsurance",
                    travelInsurance.getSelectedItem().toString());
            p.put("noFood", noFood.isChecked());
            p.put("autoUpgradation", autoUpgradation.isChecked());
            p.put("confirmedOnly", confirmedOnly.isChecked());

            p.put("bookingPreference",
                    bookingPreference.getSelectedItem().toString());
            p.put("coachPreference",
                    coachPreference.getSelectedItem().toString());

            p.put("coachId", coachId.getText().toString().trim());
            p.put("mobileNumber", mobile);

            p.put("children", children);

            if (editIndex >= 0) {
                if (editIndex >= passengers.length()) {
                    Toast.makeText(this,
                            "Passenger not found",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                passengers.put(editIndex, p);
            } else {
                passengers.put(p);
            }

            boolean saved = preferences.edit()
                    .putString("passengers", passengers.toString())
                    .commit();

            if (!saved) {
                throw new Exception("Storage error");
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
