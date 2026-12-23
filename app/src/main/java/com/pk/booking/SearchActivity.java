
package com.pk.booking;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import java.util.Calendar;

public class SearchActivity extends Activity {

    private EditText fromStation, toStation;
    private Button dateButton;
    private Spinner travelClass, travelQuota;

    private String selectedDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        fromStation = findViewById(R.id.fromStation);
        toStation = findViewById(R.id.toStation);
        dateButton = findViewById(R.id.btnJourneyDate);
        travelClass = findViewById(R.id.travelClass);
        travelQuota = findViewById(R.id.travelQuota);

        Button searchButton = findViewById(R.id.btnSearchTrain);

        String[] classes = {
                "All Classes",
                "Sleeper (SL)",
                "AC 3 Tier (3A)",
                "AC 2 Tier (2A)",
                "AC First Class (1A)",
                "Second Sitting (2S)",
                "Chair Car (CC)"
        };

        String[] quotas = {
                "General",
                "Tatkal",
                "Premium Tatkal",
                "Ladies",
                "Senior Citizen"
        };

        ArrayAdapter<String> classAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        classes
                );

        classAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        travelClass.setAdapter(classAdapter);

        ArrayAdapter<String> quotaAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        quotas
                );

        quotaAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        travelQuota.setAdapter(quotaAdapter);

        dateButton.setOnClickListener(v -> openDatePicker());

        searchButton.setOnClickListener(v -> searchTrain());
    }

    private void openDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    selectedDate = String.format(
                            java.util.Locale.getDefault(),
                            "%02d/%02d/%04d",
                            day,
                            month + 1,
                            year
                    );

                    dateButton.setText(selectedDate);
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

    private void searchTrain() {

        String from = fromStation.getText().toString().trim();
        String to = toStation.getText().toString().trim();

        if (from.isEmpty()) {
            fromStation.setError("Enter source station");
            fromStation.requestFocus();
            return;
        }

        if (to.isEmpty()) {
            toStation.setError("Enter destination station");
            toStation.requestFocus();
            return;
        }

        if (from.equalsIgnoreCase(to)) {
            toStation.setError(
                    "Source and destination must be different"
            );
            return;
        }

        if (selectedDate.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please select journey date",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String selectedClass =
                travelClass.getSelectedItem().toString();

        String selectedQuota =
                travelQuota.getSelectedItem().toString();

        Toast.makeText(
                this,
                "Search details saved. Opening IRCTC.",
                Toast.LENGTH_LONG
        ).show();

        Intent intent = new Intent(
                SearchActivity.this,
                WebViewActivity.class
        );

        intent.putExtra("FROM_STATION", from);
        intent.putExtra("TO_STATION", to);
        intent.putExtra("JOURNEY_DATE", selectedDate);
        intent.putExtra("TRAVEL_CLASS", selectedClass);
        intent.putExtra("TRAVEL_QUOTA", selectedQuota);

        startActivity(intent);
    }
}
