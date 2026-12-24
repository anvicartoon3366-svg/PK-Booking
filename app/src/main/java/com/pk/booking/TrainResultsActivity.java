
package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

public class TrainResultsActivity extends Activity {

    private String from;
    private String to;
    private String date;
    private String travelClass;
    private String quota;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_train_results);

        TextView route = findViewById(R.id.txtJourneyRoute);
        TextView journeyDate = findViewById(R.id.txtJourneyDate);
        TextView journeyClass = findViewById(R.id.txtJourneyClass);
        TextView dataStatus = findViewById(R.id.txtTrainDataStatus);

        Button officialNtes = findViewById(R.id.btnOfficialNtes);
        Button editJourney = findViewById(R.id.btnEditJourney);

        from = getIntent().getStringExtra("from_station");
        to = getIntent().getStringExtra("to_station");
        date = getIntent().getStringExtra("journey_date");
        travelClass = getIntent().getStringExtra("travel_class");
        quota = getIntent().getStringExtra("travel_quota");

        route.setText(value(from) + " → " + value(to));
        journeyDate.setText("Journey Date: " + value(date));
        journeyClass.setText(
                "Class: " + value(travelClass)
                        + "\nQuota: " + value(quota)
        );

        dataStatus.setText(
                "Train data connection is not configured yet.\n\n"
                + "Actual train number, name, timings, route and "
                + "running days require an authorized railway data source. "
                + "No sample or unverified train results are displayed."
        );

        officialNtes.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://enquiry.indianrail.gov.in/mntes/")
            );
            startActivity(intent);
        });

        editJourney.setOnClickListener(v -> finish());
    }

    private String value(String text) {
        return text == null || text.trim().isEmpty()
                ? "Not provided"
                : text;
    }
}
