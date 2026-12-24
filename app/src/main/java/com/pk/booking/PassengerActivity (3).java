package com.pk.booking;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class PassengerActivity extends Activity {

    private EditText planFromStation;
    private EditText planToStation;
    private EditText planTrainNumber;
    private EditText planTrainName;
    private EditText planBoardingStation;

    private Button planJourneyDate;
    private Button btnSearchTrains;
    private Button btnSwapStations;

    private Spinner planTravelClass;
    private Spinner planTravelQuota;
    private Spinner autoRefreshTime;

    private RadioGroup availabilityMode;
    private TextView trainSearchStatus;

    private String selectedJourneyDate = "";

    private SharedPreferences journeySettings;
    private SharedPreferences planPreferences;

    private static final String SETTINGS_NAME = "PKBookingJourneySettings";
    private static final String PLAN_NAME = "PKBookingPlanJourney";
    private static final String JOURNEYS_NAME = "PKBookingJourneys";
    private static final String DATE_FORMAT = "dd-MM-yyyy";

    private final String[] travelClasses = {
            "All Classes", "Sleeper (SL)", "AC 3 Tier (3A)",
            "AC 2 Tier (2A)", "AC First Class (1A)",
            "Chair Car (CC)", "Second Sitting (2S)"
    };

    private final String[] travelQuotas = {
            "General", "Tatkal", "Ladies", "Senior Citizen"
    };

    private final String[] refreshTimes = {
            "59:56", "59:57 (Recommended)", "59:58", "59:59", "00:00"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger);

        journeySettings = getSharedPreferences(SETTINGS_NAME, MODE_PRIVATE);
        planPreferences = getSharedPreferences(PLAN_NAME, MODE_PRIVATE);

        initializeViews();
        setupSpinners();
        restoreJourney();
        setupDatePicker();
        setupStationSwap();
        setupAvailabilityPreference();
        setupAutoRefreshPreference();

        btnSearchTrains.setOnClickListener(v -> saveJourney());
    }

    private void initializeViews() {
        planFromStation = findViewById(R.id.planFromStation);
        planToStation = findViewById(R.id.planToStation);
        planTrainNumber = findViewById(R.id.planTrainNumber);
        planTrainName = findViewById(R.id.planTrainName);
        planBoardingStation = findViewById(R.id.planBoardingStation);
        planJourneyDate = findViewById(R.id.planJourneyDate);
        btnSearchTrains = findViewById(R.id.btnSearchTrains);
        btnSwapStations = findViewById(R.id.btnSwapStations);
        planTravelClass = findViewById(R.id.planTravelClass);
        planTravelQuota = findViewById(R.id.planTravelQuota);
        autoRefreshTime = findViewById(R.id.autoRefreshTime);
        availabilityMode = findViewById(R.id.availabilityMode);
        trainSearchStatus = findViewById(R.id.trainSearchStatus);
    }

    private void setupSpinners() {
        setSpinner(planTravelClass, travelClasses);
        setSpinner(planTravelQuota, travelQuotas);
        setSpinner(autoRefreshTime, refreshTimes);
    }

    private void setSpinner(Spinner spinner, String[] values) {
        if (spinner == null) return;

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, values) {
            @Override
            public View getView(int position, View convertView,
                                android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(Color.WHITE);
                view.setTextSize(15);
                view.setGravity(Gravity.CENTER_VERTICAL);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView,
                                        android.view.ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(Color.WHITE);
                view.setBackgroundColor(Color.rgb(35, 25, 45));
                view.setPadding(20, 18, 20, 18);
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void restoreJourney() {
        planFromStation.setText(planPreferences.getString("from_station", ""));
        planToStation.setText(planPreferences.getString("to_station", ""));
        planTrainNumber.setText(planPreferences.getString("train_number", ""));
        planTrainName.setText(planPreferences.getString("train_name", ""));
        planBoardingStation.setText(planPreferences.getString("boarding_station", ""));

        selectedJourneyDate = planPreferences.getString("journey_date", "");
        if (!selectedJourneyDate.isEmpty()) {
            planJourneyDate.setText("JOURNEY DATE: " + selectedJourneyDate);
        }

        setSpinnerValue(planTravelClass,
                planPreferences.getString("travel_class", "All Classes"));
        setSpinnerValue(planTravelQuota,
                planPreferences.getString("travel_quota", "General"));
        setSpinnerValue(autoRefreshTime,
                journeySettings.getString("auto_refresh_time", "59:57 (Recommended)"));

        trainSearchStatus.setText("Your saved journey will appear here.");
    }

    private void setSpinnerValue(Spinner spinner, String value) {
        if (spinner == null || value == null || spinner.getAdapter() == null) return;
        for (int i = 0; i < spinner.getCount(); i++) {
            Object item = spinner.getItemAtPosition(i);
            if (item != null && item.toString().equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void setupDatePicker() {
        planJourneyDate.setOnClickListener(v -> openDatePicker());
    }

    private void openDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (!selectedJourneyDate.isEmpty()) {
            try {
                SimpleDateFormat format = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
                format.setLenient(false);
                calendar.setTime(format.parse(selectedJourneyDate));
            } catch (Exception ignored) {
                calendar = Calendar.getInstance();
            }
        }

        final Calendar selectedCalendar = calendar;
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    selectedJourneyDate = String.format(Locale.getDefault(),
                            "%02d-%02d-%04d", day, month + 1, year);
                    planJourneyDate.setText("JOURNEY DATE: " + selectedJourneyDate);
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private void setupStationSwap() {
        btnSwapStations.setOnClickListener(v -> {
            String from = getText(planFromStation);
            String to = getText(planToStation);
            planFromStation.setText(to);
            planToStation.setText(from);
        });
    }

    private void setupAvailabilityPreference() {
        int savedMode = journeySettings.getInt("availability_mode", R.id.availabilityManual);
        if (savedMode == R.id.availabilityAtEight
                || savedMode == R.id.availabilityManual
                || savedMode == R.id.availabilityOnPageLoad) {
            availabilityMode.check(savedMode);
        } else {
            availabilityMode.check(R.id.availabilityManual);
        }

        availabilityMode.setOnCheckedChangeListener((group, checkedId) ->
                journeySettings.edit().putInt("availability_mode", checkedId).apply());
    }

    // Saves a time preference only; it does not trigger automatic refresh or clicks.
    private void setupAutoRefreshPreference() {
        setSpinnerValue(autoRefreshTime,
                journeySettings.getString("auto_refresh_time", "59:57 (Recommended)"));

        autoRefreshTime.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(android.widget.AdapterView<?> parent,
                                               View view, int position, long id) {
                        Object selected = parent.getItemAtPosition(position);
                        if (selected != null) {
                            journeySettings.edit()
                                    .putString("auto_refresh_time", selected.toString())
                                    .apply();
                        }
                    }

                    @Override
                    public void onNothingSelected(android.widget.AdapterView<?> parent) { }
                });
    }

    private String getText(EditText input) {
        return input == null || input.getText() == null
                ? "" : input.getText().toString().trim();
    }

    private boolean saveJourneyToList() {
        try {
            SharedPreferences journeyPreferences =
                    getSharedPreferences(JOURNEYS_NAME, MODE_PRIVATE);
            JSONArray journeys = new JSONArray(
                    journeyPreferences.getString("saved_journeys", "[]"));

            String from = getText(planFromStation);
            String to = getText(planToStation);
            String trainNumber = getText(planTrainNumber);
            String trainName = getText(planTrainName);
            String boarding = getText(planBoardingStation);
            String travelClass = planTravelClass.getSelectedItem().toString();
            String quota = planTravelQuota.getSelectedItem().toString();

            for (int i = 0; i < journeys.length(); i++) {
                JSONObject old = journeys.getJSONObject(i);
                boolean sameJourney = old.optString("from").equalsIgnoreCase(from)
                        && old.optString("to").equalsIgnoreCase(to)
                        && old.optString("date").equals(selectedJourneyDate)
                        && old.optString("class").equals(travelClass)
                        && old.optString("quota").equals(quota)
                        && old.optString("trainNumber").equalsIgnoreCase(trainNumber);

                if (sameJourney) {
                    old.put("trainName", trainName);
                    old.put("boardingStation", boarding);
                    return journeyPreferences.edit()
                            .putString("saved_journeys", journeys.toString()).commit();
                }
            }

            JSONObject journey = new JSONObject();
            journey.put("from", from);
            journey.put("to", to);
            journey.put("date", selectedJourneyDate);
            journey.put("trainNumber", trainNumber);
            journey.put("trainName", trainName);
            journey.put("boardingStation", boarding);
            journey.put("class", travelClass);
            journey.put("quota", quota);
            journeys.put(journey);

            return journeyPreferences.edit()
                    .putString("saved_journeys", journeys.toString()).commit();
        } catch (Exception e) {
            return false;
        }
    }

    // Saves journey details only. No train API search or automatic booking is performed.
    private void saveJourney() {
        String from = getText(planFromStation);
        String to = getText(planToStation);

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
            planToStation.setError("From and To stations must be different");
            return;
        }
        if (selectedJourneyDate.isEmpty()) {
            Toast.makeText(this, "Please select journey date", Toast.LENGTH_SHORT).show();
            return;
        }
        if (planTravelClass.getSelectedItem() == null
                || planTravelQuota.getSelectedItem() == null) {
            Toast.makeText(this, "Please select class and quota", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!saveJourneyToList()) {
            Toast.makeText(this, "Journey could not be saved", Toast.LENGTH_LONG).show();
            return;
        }

        String trainNumber = getText(planTrainNumber);
        String trainName = getText(planTrainName);
        String boarding = getText(planBoardingStation);
        String travelClass = planTravelClass.getSelectedItem().toString();
        String quota = planTravelQuota.getSelectedItem().toString();

        planPreferences.edit()
                .putString("from_station", from)
                .putString("to_station", to)
                .putString("journey_date", selectedJourneyDate)
                .putString("train_number", trainNumber)
                .putString("train_name", trainName)
                .putString("boarding_station", boarding)
                .putString("travel_class", travelClass)
                .putString("travel_quota", quota)
                .apply();

        journeySettings.edit()
                .putInt("availability_mode", availabilityMode.getCheckedRadioButtonId())
                .apply();

        Object selectedRefreshTime = autoRefreshTime.getSelectedItem();
        if (selectedRefreshTime != null) {
            journeySettings.edit()
                    .putString("auto_refresh_time", selectedRefreshTime.toString())
                    .apply();
        }

        String message = "JOURNEY SAVED SUCCESSFULLY\n\n"
                + "From: " + from
                + "\nTo: " + to
                + "\nDate: " + selectedJourneyDate
                + "\nTrain Number: " + trainNumber
                + "\nTrain Name: " + trainName
                + "\nBoarding Station: " + boarding
                + "\nClass: " + travelClass
                + "\nQuota: " + quota
                + "\n\nTrain search and booking remain manual.";

        trainSearchStatus.setText(message);
        Toast.makeText(this, "Journey saved successfully", Toast.LENGTH_SHORT).show();
    }
}
