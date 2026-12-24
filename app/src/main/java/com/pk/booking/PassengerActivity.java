
package com.pk.booking;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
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

    private EditText nameInput, ageInput;

    private EditText gstNumber, gstName, gstAddress;
    private EditText gstStreet, gstPin, gstArea, gstCity;

    private EditText coachId, mobileNumber;

    private Spinner genderInput, berthInput;
    private Spinner optBerth, selectMeal, bedRoll;

    private Spinner travelInsurance, bookingPreference;
    private Spinner coachPreference;

    private Spinner planTravelClass, planTravelQuota;

    private CheckBox seniorCitizen, noFood;
    private CheckBox autoUpgradation, confirmedOnly;

    private EditText planFromStation, planToStation;
    private EditText planTrainNumber, planTrainName;

    private Button planJourneyDate, btnSearchTrains;

    private TextView trainSearchStatus;
    private LinearLayout trainResultsContainer;

    private String selectedJourneyDate = "";

    // AUTO REFRESH SETTINGS
    private CheckBox enableAutoRefresh;
    private Spinner autoRefreshTatkalType;
    private Spinner autoRefreshTime;
    private Spinner autoRefreshInterval;
    private TextView autoRefreshStatus;

    private SharedPreferences autoRefreshPreferences;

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
                "PKBookingPassengers",
                MODE_PRIVATE
        );

        autoRefreshPreferences = getSharedPreferences(
                "PKBookingAutoRefresh",
                MODE_PRIVATE
        );

        // PLAN JOURNEY
        planFromStation =
                findViewById(R.id.planFromStation);

        planToStation =
                findViewById(R.id.planToStation);

        planTrainNumber =
                findViewById(R.id.planTrainNumber);

        planTrainName =
                findViewById(R.id.planTrainName);

        planJourneyDate =
                findViewById(R.id.planJourneyDate);

        btnSearchTrains =
                findViewById(R.id.btnSearchTrains);

        trainSearchStatus =
                findViewById(R.id.trainSearchStatus);

        trainResultsContainer =
                findViewById(R.id.trainResultsContainer);

        planTravelClass =
                findViewById(R.id.planTravelClass);

        planTravelQuota =
                findViewById(R.id.planTravelQuota);

        setSpinner(planTravelClass, new String[]{
                "All Classes",
                "Sleeper (SL)",
                "AC 3 Tier (3A)",
                "AC 2 Tier (2A)",
                "AC First Class (1A)",
                "Chair Car (CC)",
                "Second Sitting (2S)"
        });

        setSpinner(planTravelQuota, new String[]{
                "General",
                "Tatkal",
                "Ladies",
                "Senior Citizen"
        });

        planJourneyDate.setOnClickListener(
                v -> openDatePicker()
        );

        btnSearchTrains.setOnClickListener(
                v -> searchTrains()
        );

        // PASSENGER DETAILS
        nameInput =
                findViewById(R.id.passengerName);

        ageInput =
                findViewById(R.id.passengerAge);

        genderInput =
                findViewById(R.id.passengerGender);

        berthInput =
                findViewById(R.id.berthPreference);

        optBerth =
                findViewById(R.id.optBerth);

        selectMeal =
                findViewById(R.id.selectMeal);

        bedRoll =
                findViewById(R.id.bedRoll);

        seniorCitizen =
                findViewById(R.id.seniorCitizen);

        // CHILD DETAILS
        childList =
                findViewById(R.id.childList);

        addChildButton =
                findViewById(R.id.addChildButton);

        addChildButton.setOnClickListener(
                v -> addChildRow(null)
        );

        // GST DETAILS
        gstNumber =
                findViewById(R.id.gstNumber);

        gstName =
                findViewById(R.id.gstName);

        gstAddress =
                findViewById(R.id.gstAddress);

        gstStreet =
                findViewById(R.id.gstStreet);

        gstPin =
                findViewById(R.id.gstPin);

        gstArea =
                findViewById(R.id.gstArea);

        gstCity =
                findViewById(R.id.gstCity);

        // BOOKING PREFERENCES
        travelInsurance =
                findViewById(R.id.travelInsurance);

        noFood =
                findViewById(R.id.noFood);

        autoUpgradation =
                findViewById(R.id.autoUpgradation);

        confirmedOnly =
                findViewById(R.id.confirmedOnly);

        bookingPreference =
                findViewById(R.id.bookingPreference);

        coachPreference =
                findViewById(R.id.coachPreference);

        coachId =
                findViewById(R.id.coachId);

        mobileNumber =
                findViewById(R.id.mobileNumber);

        Button saveButton =
                findViewById(R.id.addPassenger);

        editIndex = getIntent().getIntExtra(
                "passenger_index",
                -1
        );

        if (editIndex >= 0) {
            loadPassenger();
            saveButton.setText("UPDATE ALL DATA");
        }

        saveButton.setOnClickListener(
                v -> savePassenger()
        );

        setupAutoRefreshSettings();
    }

    // SPINNER SETUP
    private void setSpinner(
            Spinner spinner,
            String[] values) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        values
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }

    // DATE PICKER
    private void openDatePicker() {

        Calendar calendar =
                Calendar.getInstance();

        if (!selectedJourneyDate.isEmpty()) {
            try {
                SimpleDateFormat format =
                        new SimpleDateFormat(
                                "dd-MM-yyyy",
                                Locale.getDefault()
                        );

                calendar.setTime(
                        format.parse(selectedJourneyDate)
                );

            } catch (Exception ignored) {
            }
        }

        DatePickerDialog dialog =
                new DatePickerDialog(
                        this,
                        (view, year, month, day) -> {

                            selectedJourneyDate =
                                    String.format(
                                            Locale.getDefault(),
                                            "%02d-%02d-%04d",
                                            day,
                                            month + 1,
                                            year
                                    );

                            planJourneyDate.setText(
                                    "JOURNEY DATE: "
                                            + selectedJourneyDate
                            );
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                );

        dialog.getDatePicker().setMinDate(
                System.currentTimeMillis()
        );

        dialog.show();
    }
    // SAVE JOURNEY TO COMMON JOURNEY LIST
    private boolean saveJourneyToList() {

        try {
            SharedPreferences journeyPreferences =
                    getSharedPreferences(
                            "PKBookingJourneys",
                            MODE_PRIVATE
                    );

            JSONArray journeys = new JSONArray(
                    journeyPreferences.getString(
                            "saved_journeys",
                            "[]"
                    )
            );

            String from = text(planFromStation);
            String to = text(planToStation);
            String trainNumber = text(planTrainNumber);
            String trainName = text(planTrainName);

            String travelClass =
                    planTravelClass.getSelectedItem().toString();

            String quota =
                    planTravelQuota.getSelectedItem().toString();

            for (int i = 0; i < journeys.length(); i++) {

                JSONObject old =
                        journeys.getJSONObject(i);

                if (old.optString("from").equalsIgnoreCase(from)
                        && old.optString("to").equalsIgnoreCase(to)
                        && old.optString("date").equals(selectedJourneyDate)
                        && old.optString("class").equals(travelClass)
                        && old.optString("quota").equals(quota)
                        && old.optString("trainNumber").equalsIgnoreCase(trainNumber)) {

                    old.put("trainName", trainName);

                    journeyPreferences.edit()
                            .putString("saved_journeys", journeys.toString())
                            .apply();

                    return true;
                }
            }

            JSONObject journey = new JSONObject();

            journey.put("from", from);
            journey.put("to", to);
            journey.put("date", selectedJourneyDate);
            journey.put("trainNumber", trainNumber);
            journey.put("trainName", trainName);
            journey.put("class", travelClass);
            journey.put("quota", quota);

            journeys.put(journey);

            return journeyPreferences.edit()
                    .putString(
                            "saved_journeys",
                            journeys.toString()
                    )
                    .commit();

        } catch (Exception e) {
            return false;
        }
    }

    // PLAN JOURNEY SEARCH - MANUAL SEARCH ONLY
    private void searchTrains() {

        String from = text(planFromStation);
        String to = text(planToStation);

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
                    "From and To stations must be different"
            );
            return;
        }

        if (selectedJourneyDate.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please select journey date",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (!saveJourneyToList()) {
            Toast.makeText(
                    this,
                    "Journey could not be saved",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String trainNumber = text(planTrainNumber);
        String trainName = text(planTrainName);

        getSharedPreferences(
                "PKBookingPlanJourney",
                MODE_PRIVATE
        ).edit()
                .putString("from_station", from)
                .putString("to_station", to)
                .putString("journey_date", selectedJourneyDate)
                .putString("train_number", trainNumber)
                .putString("train_name", trainName)
                .putString(
                        "travel_class",
                        planTravelClass.getSelectedItem().toString()
                )
                .putString(
                        "travel_quota",
                        planTravelQuota.getSelectedItem().toString()
                )
                .apply();

        if (trainResultsContainer != null) {
            trainResultsContainer.removeAllViews();
        }

        trainSearchStatus.setText(
                "JOURNEY SAVED SUCCESSFULLY\n\n"
                        + "From: " + from
                        + "\nTo: " + to
                        + "\nDate: " + selectedJourneyDate
                        + "\nTrain Number: " + trainNumber
                        + "\nTrain Name: " + trainName
                        + "\nClass: "
                        + planTravelClass.getSelectedItem().toString()
                        + "\nQuota: "
                        + planTravelQuota.getSelectedItem().toString()
                        + "\n\nTrain details will be entered manually."
        );

        Toast.makeText(
                this,
                "Journey saved successfully",
                Toast.LENGTH_SHORT
        ).show();
    }

    // CHILD DETAILS
    private void addChildRow(JSONObject data) {

        if (childRows.size() >= 5) {
            Toast.makeText(
                    this,
                    "Maximum 5 children allowed",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        ChildRow row = new ChildRow();

        row.container = new LinearLayout(this);
        row.container.setOrientation(LinearLayout.VERTICAL);
        row.container.setPadding(8, 12, 8, 12);

        row.name = new EditText(this);
        row.name.setHint("Child Name");

        row.age = new EditText(this);
        row.age.setHint("Child Age");
        row.age.setInputType(InputType.TYPE_CLASS_NUMBER);

        row.gender = new Spinner(this);

        setSpinner(row.gender, new String[]{
                "Select Gender",
                "Male",
                "Female",
                "Other"
        });

        Button removeButton = new Button(this);
        removeButton.setText("REMOVE CHILD");

        row.container.addView(row.name);
        row.container.addView(row.age);
        row.container.addView(row.gender);
        row.container.addView(removeButton);

        childList.addView(row.container);
        childRows.add(row);

        removeButton.setOnClickListener(v -> {
            childList.removeView(row.container);
            childRows.remove(row);
        });

        if (data != null) {
            row.name.setText(data.optString("name"));
            row.age.setText(data.optString("age"));

            setSpinnerValue(
                    row.gender,
                    data.optString("gender")
            );
        }
    }
    // SET SPINNER VALUE
    private void setSpinnerValue(
            Spinner spinner,
            String value) {

        if (spinner == null || value == null) {
            return;
        }

        if (spinner.getAdapter() == null) {
            return;
        }

        for (int i = 0; i < spinner.getCount(); i++) {

            if (spinner.getItemAtPosition(i)
                    .toString()
                    .equalsIgnoreCase(value)) {

                spinner.setSelection(i);
                return;
            }
        }
    }

    // GET EDIT TEXT VALUE
    private String text(EditText input) {

        if (input == null || input.getText() == null) {
            return "";
        }

        return input.getText().toString().trim();
    }

    // LOAD SAVED PASSENGER
    private void loadPassenger() {

        try {
            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]")
            );

            if (editIndex < 0 ||
                    editIndex >= passengers.length()) {
                return;
            }

            JSONObject passenger =
                    passengers.getJSONObject(editIndex);

            nameInput.setText(passenger.optString("name"));
            ageInput.setText(passenger.optString("age"));

            setSpinnerValue(
                    genderInput,
                    passenger.optString("gender")
            );

            setSpinnerValue(
                    berthInput,
                    passenger.optString("berth")
            );

            setSpinnerValue(
                    optBerth,
                    passenger.optString("optBerth")
            );

            setSpinnerValue(
                    selectMeal,
                    passenger.optString("meal")
            );

            setSpinnerValue(
                    bedRoll,
                    passenger.optString("bedRoll")
            );

            seniorCitizen.setChecked(
                    passenger.optBoolean("seniorCitizen")
            );

            // GST DETAILS
            gstNumber.setText(passenger.optString("gstNumber"));
            gstName.setText(passenger.optString("gstName"));
            gstAddress.setText(passenger.optString("gstAddress"));
            gstStreet.setText(passenger.optString("gstStreet"));
            gstPin.setText(passenger.optString("gstPin"));
            gstArea.setText(passenger.optString("gstArea"));
            gstCity.setText(passenger.optString("gstCity"));

            // BOOKING PREFERENCES
            coachId.setText(passenger.optString("coachId"));
            mobileNumber.setText(passenger.optString("mobileNumber"));

            setSpinnerValue(
                    travelInsurance,
                    passenger.optString("travelInsurance")
            );

            noFood.setChecked(passenger.optBoolean("noFood"));

            autoUpgradation.setChecked(
                    passenger.optBoolean("autoUpgradation")
            );

            confirmedOnly.setChecked(
                    passenger.optBoolean("confirmedOnly")
            );

            setSpinnerValue(
                    bookingPreference,
                    passenger.optString("bookingPreference")
            );

            setSpinnerValue(
                    coachPreference,
                    passenger.optString("coachPreference")
            );

            // LOAD CHILDREN
            JSONArray children =
                    passenger.optJSONArray("children");

            if (children != null) {

                for (int i = 0; i < children.length(); i++) {
                    addChildRow(children.getJSONObject(i));
                }
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Passenger data could not be loaded",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // SAVE ALL PASSENGER DATA
    private void savePassenger() {

        String name = text(nameInput);
        String ageText = text(ageInput);

        if (name.isEmpty()) {
            nameInput.setError("Enter passenger name");
            nameInput.requestFocus();
            return;
        }

        if (ageText.isEmpty()) {
            ageInput.setError("Enter passenger age");
            ageInput.requestFocus();
            return;
        }

        int age;

        try {
            age = Integer.parseInt(ageText);
        } catch (Exception e) {
            ageInput.setError("Enter valid age");
            return;
        }

        if (age < 1 || age > 120) {
            ageInput.setError("Age must be between 1 and 120");
            return;
        }

        String gender =
                genderInput.getSelectedItem().toString();

        if (gender.equalsIgnoreCase("Select Gender")) {
            Toast.makeText(
                    this,
                    "Please select gender",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {

            JSONArray passengers = new JSONArray(
                    preferences.getString("passengers", "[]")
            );

            JSONObject passenger = new JSONObject();

            passenger.put("name", name);
            passenger.put("age", age);
            passenger.put("gender", gender);

            passenger.put(
                    "berth",
                    berthInput.getSelectedItem().toString()
            );

            passenger.put(
                    "optBerth",
                    optBerth.getSelectedItem().toString()
            );

            passenger.put(
                    "meal",
                    selectMeal.getSelectedItem().toString()
            );

            passenger.put(
                    "bedRoll",
                    bedRoll.getSelectedItem().toString()
            );

            passenger.put(
                    "seniorCitizen",
                    seniorCitizen.isChecked()
            );

            // GST DETAILS
            passenger.put("gstNumber", text(gstNumber));
            passenger.put("gstName", text(gstName));
            passenger.put("gstAddress", text(gstAddress));
            passenger.put("gstStreet", text(gstStreet));
            passenger.put("gstPin", text(gstPin));
            passenger.put("gstArea", text(gstArea));
            passenger.put("gstCity", text(gstCity));

            // BOOKING PREFERENCES
            passenger.put("coachId", text(coachId));
            passenger.put("mobileNumber", text(mobileNumber));

            passenger.put(
                    "travelInsurance",
                    travelInsurance.getSelectedItem().toString()
            );

            passenger.put("noFood", noFood.isChecked());

            passenger.put(
                    "autoUpgradation",
                    autoUpgradation.isChecked()
            );

            passenger.put(
                    "confirmedOnly",
                    confirmedOnly.isChecked()
            );

            passenger.put(
                    "bookingPreference",
                    bookingPreference.getSelectedItem().toString()
            );

            passenger.put(
                    "coachPreference",
                    coachPreference.getSelectedItem().toString()
            );

            // SAVE CHILD DETAILS
            JSONArray children = new JSONArray();

            for (ChildRow row : childRows) {

                String childName = text(row.name);
                String childAgeText = text(row.age);

                if (childName.isEmpty()
                        && childAgeText.isEmpty()) {
                    continue;
                }

                if (childName.isEmpty()
                        || childAgeText.isEmpty()) {

                    Toast.makeText(
                            this,
                            "Complete child name and age",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                int childAge;

                try {
                    childAge = Integer.parseInt(childAgeText);
                } catch (Exception e) {
                    Toast.makeText(
                            this,
                            "Enter valid child age",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                if (childAge < 0 || childAge > 17) {
                    Toast.makeText(
                            this,
                            "Child age must be 0 to 17",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                String childGender =
                        row.gender.getSelectedItem().toString();

                if (childGender.equalsIgnoreCase("Select Gender")) {
                    Toast.makeText(
                            this,
                            "Please select child gender",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                JSONObject child = new JSONObject();

                child.put("name", childName);
                child.put("age", childAge);
                child.put("gender", childGender);

                children.put(child);
            }

            passenger.put("children", children);
            // SAVE OR UPDATE
            if (editIndex >= 0
                    && editIndex < passengers.length()) {

                passengers.put(editIndex, passenger);

            } else {

                passengers.put(passenger);
            }

            boolean saved = preferences.edit()
                    .putString("passengers", passengers.toString())
                    .commit();

            if (saved) {

                Toast.makeText(
                        this,
                        editIndex >= 0
                                ? "Passenger updated successfully"
                                : "All passenger data saved successfully",
                        Toast.LENGTH_LONG
                ).show();

                finish();

            } else {

                Toast.makeText(
                        this,
                        "Could not save passenger",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Error: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // AUTO REFRESH SETTINGS
    private void setupAutoRefreshSettings() {

        enableAutoRefresh =
                findViewById(R.id.enableAutoRefresh);

        autoRefreshTatkalType =
                findViewById(R.id.autoRefreshTatkalType);

        autoRefreshTime =
                findViewById(R.id.autoRefreshTime);

        autoRefreshInterval =
                findViewById(R.id.autoRefreshInterval);

        autoRefreshStatus =
                findViewById(R.id.autoRefreshStatus);

        if (enableAutoRefresh == null
                || autoRefreshTatkalType == null
                || autoRefreshTime == null
                || autoRefreshInterval == null) {
            return;
        }

        setSpinner(
                autoRefreshTatkalType,
                new String[]{"Sleeper", "AC"}
        );

        setSpinner(
                autoRefreshInterval,
                new String[]{
                        "15 Seconds",
                        "30 Seconds",
                        "60 Seconds"
                }
        );

        setSpinner(
                autoRefreshTime,
                new String[]{"09:58"}
        );

        boolean enabled = autoRefreshPreferences.getBoolean(
                "enabled", false
        );

        enableAutoRefresh.setChecked(enabled);

        String savedType = autoRefreshPreferences.getString(
                "tatkal_type", "Sleeper"
        );

        String savedInterval = autoRefreshPreferences.getString(
                "interval", "30 Seconds"
        );

        setSpinnerValue(autoRefreshTatkalType, savedType);
        setSpinnerValue(autoRefreshInterval, savedInterval);

        updateAutoRefreshTime(savedType);

        String savedTime = autoRefreshPreferences.getString(
                "opening_time",
                savedType.equals("AC") ? "10:58" : "09:58"
        );

        setSpinnerValue(autoRefreshTime, savedTime);

        autoRefreshTatkalType.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            android.view.View view,
                            int position,
                            long id) {

                        String type =
                                autoRefreshTatkalType
                                        .getSelectedItem().toString();

                        updateAutoRefreshTime(type);
                        saveAutoRefreshSettings();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        enableAutoRefresh.setOnCheckedChangeListener(
                (button, checked) -> {
                    saveAutoRefreshSettings();
                    updateAutoRefreshStatus();
                }
        );

        autoRefreshInterval.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            android.view.View view,
                            int position,
                            long id) {

                        saveAutoRefreshSettings();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        updateAutoRefreshStatus();
    }

    private void updateAutoRefreshTime(String type) {

        String time = type.equalsIgnoreCase("AC")
                ? "10:58"
                : "09:58";

        setSpinner(
                autoRefreshTime,
                new String[]{time}
        );
    }

    private void saveAutoRefreshSettings() {

        if (autoRefreshPreferences == null
                || enableAutoRefresh == null
                || autoRefreshTatkalType == null
                || autoRefreshTime == null
                || autoRefreshInterval == null) {
            return;
        }

        String type =
                autoRefreshTatkalType.getSelectedItem().toString();

        String time =
                autoRefreshTime.getSelectedItem().toString();

        String interval =
                autoRefreshInterval.getSelectedItem().toString();

        autoRefreshPreferences.edit()
                .putBoolean(
                        "enabled",
                        enableAutoRefresh.isChecked()
                )
                .putString("tatkal_type", type)
                .putString("opening_time", time)
                .putString("interval", interval)
                .apply();
    }

    private void updateAutoRefreshStatus() {

        if (autoRefreshStatus == null
                || enableAutoRefresh == null) {
            return;
        }

        if (enableAutoRefresh.isChecked()) {
            autoRefreshStatus.setText(
                    "Settings enabled. Refresh remains manual."
            );
        } else {
            autoRefreshStatus.setText(
                    "Auto Refresh is OFF."
            );
        }
    }
}
