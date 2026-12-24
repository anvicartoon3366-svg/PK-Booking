
package com.pk.booking;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class SearchActivity extends Activity {

    private AutoCompleteTextView fromStation, toStation;
    private Button dateButton;
    private Spinner travelClass, travelQuota;
    private String journeyDate = "";

    private final ArrayList<String> stationNames =
            new ArrayList<>();

    private static final String PREF_NAME =
            "PKBookingJourneys";

    private static final String JOURNEY_KEY =
            "saved_journeys";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        fromStation = findViewById(R.id.fromStation);
        toStation = findViewById(R.id.toStation);
        dateButton = findViewById(R.id.btnJourneyDate);
        travelClass = findViewById(R.id.travelClass);
        travelQuota = findViewById(R.id.travelQuota);

        Button searchButton =
                findViewById(R.id.btnSearchTrain);

        Button saveJourneyButton =
                findViewById(R.id.btnSaveJourney);

        loadStations();
        setupStationSuggestions();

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
                "Ladies",
                "Senior Citizen"
        });

        dateButton.setOnClickListener(v ->
                showDatePicker());

        saveJourneyButton.setOnClickListener(v ->
                saveJourney());

        searchButton.setOnClickListener(v ->
                searchTrains());
    }

    private void loadStations() {
        try {
            InputStream input =
                    getAssets().open("stations.json");

            byte[] data = new byte[input.available()];
            input.read(data);
            input.close();

            String jsonText =
                    new String(data, StandardCharsets.UTF_8);

            JSONArray array = new JSONArray(jsonText);

            for (int i = 0; i < array.length(); i++) {
                JSONObject station =
                        array.getJSONObject(i);

                String name =
                        station.getString("name");

                String code =
                        station.getString("code");

                stationNames.add(
                        name + " (" + code + ")");
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Station list load nahi hui",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void setupStationSuggestions() {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        stationNames
                );

        fromStation.setAdapter(adapter);
        toStation.setAdapter(adapter);

        fromStation.setThreshold(1);
        toStation.setThreshold(1);
    }

    private void setSpinner(
            Spinner spinner, String[] values) {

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

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog picker =
                new DatePickerDialog(
                        this,
                        (view, year, month, day) -> {

                            journeyDate = String.format(
                                    Locale.getDefault(),
                                    "%02d-%02d-%04d",
                                    day,
                                    month + 1,
                                    year
                            );

                            dateButton.setText(journeyDate);
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                );

        picker.getDatePicker().setMinDate(
                System.currentTimeMillis());

        picker.show();
    }

    private boolean validateJourney() {

        String from =
                fromStation.getText().toString().trim();

        String to =
                toStation.getText().toString().trim();

        if (from.isEmpty() || to.isEmpty()) {
            Toast.makeText(this,
                    "From aur To station select karein",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        if (from.equalsIgnoreCase(to)) {
            Toast.makeText(this,
                    "From aur To station alag hone chahiye",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        if (journeyDate.isEmpty()) {
            Toast.makeText(this,
                    "Journey date select karein",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private void saveJourney() {

        if (!validateJourney()) {
            return;
        }

        try {
            SharedPreferences preferences =
                    getSharedPreferences(
                            PREF_NAME,
                            MODE_PRIVATE
                    );

            String savedData =
                    preferences.getString(
                            JOURNEY_KEY,
                            "[]"
                    );

            JSONArray journeys =
                    new JSONArray(savedData);

            JSONObject journey =
                    new JSONObject();

            journey.put(
                    "from",
                    fromStation.getText().toString().trim()
            );

            journey.put(
                    "to",
                    toStation.getText().toString().trim()
            );

            journey.put("date", journeyDate);

            journey.put(
                    "class",
                    travelClass.getSelectedItem().toString()
            );

            journey.put(
                    "quota",
                    travelQuota.getSelectedItem().toString()
            );

            journeys.put(journey);

            boolean saved = preferences.edit()
                    .putString(
                            JOURNEY_KEY,
                            journeys.toString()
                    )
                    .commit();

            if (saved) {
                Toast.makeText(this,
                        "Journey successfully saved",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                        "Journey save nahi hui",
                        Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Journey save karne mein error",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void searchTrains() {

        if (!validateJourney()) {
            return;
        }

        Intent intent = new Intent(
                this,
                PassengerSelectionActivity.class
        );

        intent.putExtra(
                "from_station",
                fromStation.getText().toString().trim()
        );

        intent.putExtra(
                "to_station",
                toStation.getText().toString().trim()
        );

        intent.putExtra(
                "journey_date",
                journeyDate
        );

        intent.putExtra(
                "travel_class",
                travelClass.getSelectedItem().toString()
        );

        intent.putExtra(
                "travel_quota",
                travelQuota.getSelectedItem().toString()
        );

        startActivity(intent);
    }
}
