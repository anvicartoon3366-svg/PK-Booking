
package com.pk.booking;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class PassengerActivity extends Activity {

    private EditText fromStation, toStation, trainNumber;
    private EditText trainName, boardingStation;

    private Button journeyDate, saveJourney;

    private Spinner travelClass, travelQuota, refreshTime;

    private RadioGroup availabilityMode;

    private TextView status;

    private String selectedDate = "";

    private static final String JOURNEY_PREFS = "PKBookingJourneys";
    private static final String PLAN_PREFS = "PKBookingPlanJourney";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger);

        fromStation = findViewById(R.id.planFromStation);
        toStation = findViewById(R.id.planToStation);

        trainNumber = findViewById(R.id.planTrainNumber);
        trainName = findViewById(R.id.planTrainName);
        boardingStation = findViewById(R.id.planBoardingStation);

        journeyDate = findViewById(R.id.planJourneyDate);
        saveJourney = findViewById(R.id.btnSearchTrains);

        travelClass = findViewById(R.id.planTravelClass);
        travelQuota = findViewById(R.id.planTravelQuota);

        availabilityMode = findViewById(R.id.availabilityMode);
        refreshTime = findViewById(R.id.autoRefreshTime);

        status = findViewById(R.id.trainSearchStatus);

        if (fromStation == null || toStation == null ||
            journeyDate == null || saveJourney == null ||
            travelClass == null || travelQuota == null ||
            availabilityMode == null || refreshTime == null) {

            Toast.makeText(this, "Layout incomplete",
                Toast.LENGTH_LONG).show();

            finish();
            return;
        }

        setSpinner(travelClass, new String[]{
            "All Classes",
            "Sleeper (SL)",
            "AC 3 Tier (3A)",
            "AC 2 Tier (2A)",
            "AC First Class (1A)",
            "Chair Car (CC)",
            "Second Sitting (2S)"
        });

        setSpinner(travelQuota, new String[]{
            "General",
            "Tatkal",
            "Premium Tatkal",
            "Ladies",
            "Senior Citizen"
        });

        setSpinner(refreshTime, new String[]{
            "59:56",
            "59:57 (Recommended)",
            "59:58",
            "59:59",
            "00:00"
        });

        Button swap = findViewById(R.id.btnSwapStations);

        if (swap != null) {
            swap.setOnClickListener(v -> {
                String from = value(fromStation);

                fromStation.setText(value(toStation));
                toStation.setText(from);
            });
        }

        journeyDate.setOnClickListener(v -> showDatePicker());

        saveJourney.setOnClickListener(v -> saveJourney());

        loadLastJourney();
    }

    private void setSpinner(Spinner spinner, String[] values) {

        ArrayAdapter<String> adapter =
            new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                values
            ) {

                @Override
                public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent
                ) {

                    TextView view = (TextView)
                        super.getView(position, convertView, parent);

                    view.setTextColor(Color.WHITE);
                    view.setTextSize(16);
                    view.setGravity(Gravity.CENTER_VERTICAL);
                    view.setPadding(12, 12, 12, 12);

                    return view;
                }

                @Override
                public View getDropDownView(
                    int position,
                    View convertView,
                    ViewGroup parent
                ) {

                    TextView view = (TextView)
                        super.getDropDownView(position, convertView, parent);

                    view.setTextColor(Color.WHITE);
                    view.setTextSize(16);
                    view.setGravity(Gravity.CENTER_VERTICAL);
                    view.setPadding(20, 16, 20, 16);

                    view.setBackgroundColor(
                        Color.rgb(40, 40, 40)
                    );

                    return view;
                }
            };

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        if (!selectedDate.isEmpty()) {
            try {
                calendar.setTime(
                    new SimpleDateFormat(
                        "dd-MM-yyyy",
                        Locale.getDefault()
                    ).parse(selectedDate)
                );
            } catch (Exception ignored) {
            }
        }

        DatePickerDialog dialog =
            new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    selectedDate = String.format(
                        Locale.getDefault(),
                        "%02d-%02d-%04d",
                        day,
                        month + 1,
                        year
                    );

                    journeyDate.setText(
                        "JOURNEY DATE: " + selectedDate
                    );
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            );

        dialog.getDatePicker().setMinDate(
            System.currentTimeMillis() - 1000
        );

        dialog.show();
    }

    private void saveJourney() {

        String from = value(fromStation);
        String to = value(toStation);

        if (from.isEmpty()) {
            fromStation.setError("Enter From Station");
            return;
        }

        if (to.isEmpty()) {
            toStation.setError("Enter To Station");
            return;
        }

        if (from.equalsIgnoreCase(to)) {
            toStation.setError("Stations must be different");
            return;
        }

        if (selectedDate.isEmpty()) {
            Toast.makeText(
                this,
                "Select journey date",
                Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String trainNo = value(trainNumber);
        String train = value(trainName);
        String boarding = value(boardingStation);

        String clazz = travelClass.getSelectedItem().toString();
        String quota = travelQuota.getSelectedItem().toString();

        String refresh = refreshTime.getSelectedItem().toString();

        String availability = getAvailabilityPreference();

        try {

            SharedPreferences prefs =
                getSharedPreferences(
                    JOURNEY_PREFS,
                    MODE_PRIVATE
                );

            JSONArray journeys = new JSONArray(
                prefs.getString("saved_journeys", "[]")
            );

            JSONObject item = new JSONObject();

            item.put("from", from);
            item.put("to", to);
            item.put("date", selectedDate);

            item.put("trainNumber", trainNo);
            item.put("trainName", train);
            item.put("boardingStation", boarding);

            item.put("class", clazz);
            item.put("quota", quota);

            item.put("availabilityPreference", availability);
            item.put("refreshTimePreference", refresh);

            boolean replaced = false;

            for (int i = 0; i < journeys.length(); i++) {

                JSONObject old = journeys.optJSONObject(i);

                if (old != null &&
                    old.optString("from").equalsIgnoreCase(from) &&
                    old.optString("to").equalsIgnoreCase(to) &&
                    old.optString("date").equals(selectedDate) &&
                    old.optString("trainNumber").equalsIgnoreCase(trainNo) &&
                    old.optString("class").equals(clazz) &&
                    old.optString("quota").equals(quota)) {

                    journeys.put(i, item);
                    replaced = true;
                    break;
                }
            }

            if (!replaced) {
                journeys.put(item);
            }

            boolean saved = prefs.edit()
                .putString(
                    "saved_journeys",
                    journeys.toString()
                )
                .commit();

            if (!saved) {

                Toast.makeText(
                    this,
                    "Journey save failed",
                    Toast.LENGTH_SHORT
                ).show();

                return;
            }

            getSharedPreferences(
                PLAN_PREFS,
                MODE_PRIVATE
            ).edit()

                .putString("from_station", from)
                .putString("to_station", to)
                .putString("journey_date", selectedDate)

                .putString("train_number", trainNo)
                .putString("train_name", train)
                .putString("boarding_station", boarding)

                .putString("travel_class", clazz)
                .putString("travel_quota", quota)

                .putString("availability_preference", availability)

                .putString(
                    "auto_refresh_time_preference",
                    refresh
                )

                .apply();

            if (status != null) {

                status.setText(
                    "JOURNEY SAVED SUCCESSFULLY\n\n" +
                    "From: " + from + "\n" +
                    "To: " + to + "\n" +
                    "Date: " + selectedDate + "\n" +
                    "Train: " + trainNo + "\n" +
                    "Class: " + clazz + "\n" +
                    "Quota: " + quota + "\n" +
                    "Availability: " + availability + "\n" +
                    "Refresh Preference: " + refresh +
                    "\n\nBooking remains manual on IRCTC."
                );
            }

            Toast.makeText(
                this,
                "Journey saved successfully",
                Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                this,
                "Save error: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private String getAvailabilityPreference() {

        int checked =
            availabilityMode.getCheckedRadioButtonId();

        if (checked == R.id.availabilityAtEight) {
            return "Preference: 8:00 AM";
        }

        if (checked == R.id.availabilityOnPageLoad) {
            return "Preference: page-load";
        }

        return "Manual availability check";
    }

    private void loadLastJourney() {

        SharedPreferences prefs =
            getSharedPreferences(
                PLAN_PREFS,
                MODE_PRIVATE
            );

        fromStation.setText(
            prefs.getString("from_station", "")
        );

        toStation.setText(
            prefs.getString("to_station", "")
        );

        if (trainNumber != null) {
            trainNumber.setText(
                prefs.getString("train_number", "")
            );
        }

        if (trainName != null) {
            trainName.setText(
                prefs.getString("train_name", "")
            );
        }

        if (boardingStation != null) {
            boardingStation.setText(
                prefs.getString("boarding_station", "")
            );
        }

        selectedDate =
            prefs.getString("journey_date", "");

        if (!selectedDate.isEmpty()) {
            journeyDate.setText(
                "JOURNEY DATE: " + selectedDate
            );
        }

        selectSpinner(
            travelClass,
            prefs.getString("travel_class", "All Classes")
        );

        selectSpinner(
            travelQuota,
            prefs.getString("travel_quota", "General")
        );

        selectSpinner(
            refreshTime,
            prefs.getString(
                "auto_refresh_time_preference",
                "59:57 (Recommended)"
            )
        );

        String availability =
            prefs.getString(
                "availability_preference",
                "Manual availability check"
            );

        if (availability.startsWith("Preference: 8")) {

            availabilityMode.check(
                R.id.availabilityAtEight
            );

        } else if (availability.contains("page-load")) {

            availabilityMode.check(
                R.id.availabilityOnPageLoad
            );

        } else {

            availabilityMode.check(
                R.id.availabilityManual
            );
        }
    }

    private void selectSpinner(
        Spinner spinner,
        String value
    ) {

        if (spinner == null || spinner.getAdapter() == null) {
            return;
        }

        for (int i = 0; i < spinner.getCount(); i++) {

            if (spinner.getItemAtPosition(i)
                .toString().equals(value)) {

                spinner.setSelection(i);
                return;
            }
        }
    }

    private String value(EditText field) {

        return field == null || field.getText() == null
            ? ""
            : field.getText().toString().trim();
    }
}
