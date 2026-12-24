
package com.pk.booking;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.text.InputType;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class PassengerActivity extends Activity {

    // Passenger fields
    private EditText nameInput, ageInput;
    private EditText gstNumber, gstName, gstAddress;
    private EditText gstStreet, gstPin, gstArea, gstCity;
    private EditText coachId, mobileNumber;

    private Spinner genderInput, berthInput;
    private Spinner optBerth, selectMeal, bedRoll;
    private Spinner travelInsurance, bookingPreference;
    private Spinner coachPreference;

    private CheckBox seniorCitizen, noFood;
    private CheckBox autoUpgradation, confirmedOnly;

    // Plan Journey fields
    private EditText planFromStation, planToStation;
    private Button planJourneyDate, btnSearchTrains;
    private TextView trainSearchStatus;
    private LinearLayout trainResultsContainer;

    private String selectedJourneyDate = "";

    // Child fields
    private LinearLayout childList;
    private Button addChildButton;

    private final ArrayList<ChildRow> childRows =
            new ArrayList<>();

    private SharedPreferences preferences;
    private int editIndex = -1;

    private static class ChildRow {
        EditText name;
        EditText age;
        Spinner gender;
        LinearLayout container;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger);

        preferences = getSharedPreferences(
                "PKBookingPassengers", MODE_PRIVATE);

        // PLAN JOURNEY
        planFromStation = findViewById(R.id.planFromStation);
        planToStation = findViewById(R.id.planToStation);
        planJourneyDate = findViewById(R.id.planJourneyDate);
        btnSearchTrains = findViewById(R.id.btnSearchTrains);
        trainSearchStatus = findViewById(R.id.trainSearchStatus);
        trainResultsContainer =
                findViewById(R.id.trainResultsContainer);

        planJourneyDate.setOnClickListener(v -> openDatePicker());

        btnSearchTrains.setOnClickListener(v -> searchTrains());

        // PASSENGER DETAILS
        nameInput = findViewById(R.id.passengerName);
        ageInput = findViewById(R.id.passengerAge);

        genderInput = findViewById(R.id.passengerGender);
        berthInput = findViewById(R.id.berthPreference);
        optBerth = findViewById(R.id.optBerth);
        selectMeal = findViewById(R.id.selectMeal);
        bedRoll = findViewById(R.id.bedRoll);

        seniorCitizen = findViewById(R.id.seniorCitizen);

        // CHILD DETAILS
        childList = findViewById(R.id.childList);
        addChildButton = findViewById(R.id.addChildButton);

        addChildButton.setOnClickListener(v -> addChildRow(null));

        // GST DETAILS
        gstNumber = findViewById(R.id.gstNumber);
        gstName = findViewById(R.id.gstName);
        gstAddress = findViewById(R.id.gstAddress);
        gstStreet = findViewById(R.id.gstStreet);
        gstPin = findViewById(R.id.gstPin);
        gstArea = findViewById(R.id.gstArea);
        gstCity = findViewById(R.id.gstCity);

        // BOOKING PREFERENCES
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

    // DATE PICKER
    private void openDatePicker() {

        Calendar calendar = Calendar.getInstance();

        if (!selectedJourneyDate.isEmpty()) {
            try {
                SimpleDateFormat format =
                        new SimpleDateFormat(
                                "dd-MM-yyyy", Locale.getDefault());

                calendar.setTime(format.parse(selectedJourneyDate));
            } catch (Exception ignored) {
            }
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    selectedJourneyDate = String.format(
                            Locale.getDefault(),
                            "%02d-%02d-%04d",
                            day, month + 1, year);

                    planJourneyDate.setText(
                            "JOURNEY DATE: " + selectedJourneyDate);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000);

        dialog.show();
    }

    // PLAN JOURNEY SEARCH
    private void searchTrains() {

        String from = planFromStation.getText()
                .toString().trim();

        String to = planToStation.getText()
                .toString().trim();

        if (from.isEmpty()) {
            planFromStation.setError("Enter From Station");
            planFromStation.requestFocus();
            return;
        }

        if (to.isEmpty()) {
            planToStation.setError("Enter To Station");
            planToStation.requestFocus();
            return;
        }

        if (from.equalsIgnoreCase(to)) {
            planToStation.setError(
                    "From and To stations must be different");
            return;
        }

        if (selectedJourneyDate.isEmpty()) {
            Toast.makeText(this,
                    "Please select journey date",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Save journey details locally
        SharedPreferences journeyPreferences =
                getSharedPreferences(
                        "PKBookingPlanJourney",
                        MODE_PRIVATE);

        boolean saved = journeyPreferences.edit()
                .putString("from_station", from)
                .putString("to_station", to)
                .putString("journey_date", selectedJourneyDate)
                .commit();

        if (!saved) {
            Toast.makeText(this,
                    "Journey could not be saved",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        trainResultsContainer.removeAllViews();

        trainSearchStatus.setText(
                "Journey details saved successfully.\n\n" +
                "From: " + from +
                "\nTo: " + to +
                "\nDate: " + selectedJourneyDate +
                "\n\nTrain search service is not connected yet. " +
                "Real train schedules and availability will appear " +
                "after an authorized train data source is connected."
        );

        Toast.makeText(this,
                "Journey details saved",
                Toast.LENGTH_SHORT).show();
    }

    // CHILD DETAILS
    private void addChildRow(JSONObject data) {

        if (childRows.size() >= 5) {
            Toast.makeText(this,
                    "Maximum 5 children allowed",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        ChildRow row = new ChildRow();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(12, 12, 12, 12);

        LinearLayout.LayoutParams boxParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);

        boxParams.setMargins(0, 8, 0, 8);
        box.setLayoutParams(boxParams);

        row.name = new EditText(this);
        row.name.setHint("Child Name");
        row.name.setSingleLine(true);
        row.name.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        row.age = new EditText(this);
        row.age.setHint("Child Age");
        row.age.setSingleLine(true);
        row.age.setInputType(InputType.TYPE_CLASS_NUMBER);

        row.gender = new Spinner(this);

        ArrayAdapter<CharSequence> adapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.gender_options,
                        android.R.layout.simple_spinner_item);

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        row.gender.setAdapter(adapter);

        if (data != null) {
            row.name.setText(data.optString("name"));
            row.age.setText(data.optString("age"));
            setSpinnerValue(row.gender,
                    data.optString("gender"));
        }

        Button removeButton = new Button(this);
        removeButton.setText("REMOVE CHILD");

        box.addView(row.name);
        box.addView(row.age);
        box.addView(row.gender);
        box.addView(removeButton);

        row.container = box;
        childRows.add(row);
        childList.addView(box);

        removeButton.setOnClickListener(v -> {
            childList.removeView(box);
            childRows.remove(row);
        });
    }

    private void setSpinnerValue(
            Spinner spinner, String value) {

        if (spinner == null || value == null) return;

        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i)
                    .toString().equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private String text(EditText input) {
        return input.getText().toString().trim();
    }

    // LOAD PASSENGER
    private void loadPassenger() {
        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            if (editIndex < 0 || editIndex >= passengers.length()) {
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

            // Load journey details if present
            planFromStation.setText(
                    p.optString("planFromStation"));

            planToStation.setText(
                    p.optString("planToStation"));

            selectedJourneyDate =
                    p.optString("selectedJourneyDate");

            if (!selectedJourneyDate.isEmpty()) {
                planJourneyDate.setText(
                        "JOURNEY DATE: " + selectedJourneyDate);
            }

            JSONArray savedChildren =
                    p.optJSONArray("children");

            if (savedChildren != null) {
                for (int i = 0; i < savedChildren.length(); i++) {
                    addChildRow(savedChildren.getJSONObject(i));
                }
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Load error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    // SAVE PASSENGER
    private void savePassenger() {

        String name = text(nameInput);
        String ageText = text(ageInput);

        if (name.isEmpty() || ageText.isEmpty()) {
            nameInput.setError("Name required");
            ageInput.setError("Age required");
            return;
        }

        if (genderInput.getSelectedItemPosition() == 0) {
            Toast.makeText(this,
                    "Select passenger gender",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int age;

        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            ageInput.setError("Invalid age");
            return;
        }

        if (age < 1 || age > 120) {
            ageInput.setError("Age must be 1 to 120");
            return;
        }

        JSONArray children = new JSONArray();

        for (ChildRow row : childRows) {

            String childName = text(row.name);
            String childAgeText = text(row.age);

            if (childName.isEmpty() || childAgeText.isEmpty()) {
                Toast.makeText(this,
                        "Fill child name and age or remove child",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (row.gender.getSelectedItemPosition() == 0) {
                Toast.makeText(this,
                        "Select child gender",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int childAgeValue =
                        Integer.parseInt(childAgeText);

                if (childAgeValue < 1 || childAgeValue > 17) {
                    Toast.makeText(this,
                            "Child age must be 1 to 17",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                JSONObject child = new JSONObject();
                child.put("name", childName);
                child.put("age", childAgeValue);
                child.put("gender",
                        row.gender.getSelectedItem().toString());

                children.put(child);

            } catch (NumberFormatException e) {
                Toast.makeText(this,
                        "Invalid child age",
                        Toast.LENGTH_SHORT).show();
                return;
            } catch (Exception e) {
                Toast.makeText(this,
                        "Child save error",
                        Toast.LENGTH_SHORT).show();
                return;
            }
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

            p.put("children", children);

            p.put("gstNumber", text(gstNumber));
            p.put("gstName", text(gstName));
            p.put("gstAddress", text(gstAddress));
            p.put("gstStreet", text(gstStreet));
            p.put("gstPin", text(gstPin));
            p.put("gstArea", text(gstArea));
            p.put("gstCity", text(gstCity));

            p.put("travelInsurance",
                    travelInsurance.getSelectedItem().toString());

            p.put("noFood", noFood.isChecked());
            p.put("autoUpgradation", autoUpgradation.isChecked());
            p.put("confirmedOnly", confirmedOnly.isChecked());

            p.put("bookingPreference",
                    bookingPreference.getSelectedItem().toString());

            p.put("coachPreference",
                    coachPreference.getSelectedItem().toString());

            p.put("coachId", text(coachId));
            p.put("mobileNumber", text(mobileNumber));

            // Save journey details with passenger record
            p.put("planFromStation", text(planFromStation));
            p.put("planToStation", text(planToStation));
            p.put("selectedJourneyDate", selectedJourneyDate);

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
                throw new Exception("Storage write failed");
            }

            Toast.makeText(this,
                    editIndex >= 0
                            ? "Passenger updated successfully"
                            : "Passenger saved successfully",
                    Toast.LENGTH_SHORT).show();

            finish();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Save error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
