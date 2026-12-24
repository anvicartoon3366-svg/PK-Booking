
package com.pk.booking;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

public class SearchActivity extends Activity {

    private Spinner savedJourneySpinner;
    private Spinner savedAccountSpinner;
    private TextView journeyDetails;
    private Button bookNowButton;

    private final ArrayList<JSONObject> journeys =
            new ArrayList<>();

    private static final String PREF_NAME =
            "PKBookingJourneys";

    private static final String JOURNEY_KEY =
            "saved_journeys";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(
                R.layout.activity_passenger_selection
        );

        savedJourneySpinner =
                findViewById(R.id.savedJourneySpinner);

        savedAccountSpinner =
                findViewById(R.id.savedAccountSpinner);

        journeyDetails =
                findViewById(R.id.journeyDetails);

        bookNowButton =
                findViewById(R.id.btnContinueBooking);

        loadSavedJourneys();
        loadSavedAccounts();

        savedJourneySpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            android.view.View view,
                            int position,
                            long id) {

                        showJourneyDetails(position);
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {

                        journeyDetails.setText(
                                "Saved Journey select karein"
                        );
                    }
                }
        );

        bookNowButton.setText("BOOK NOW");

        bookNowButton.setOnClickListener(v ->
                openBookingBrowser()
        );
    }

    private void loadSavedJourneys() {

        try {
            String data = getSharedPreferences(
                    PREF_NAME,
                    MODE_PRIVATE
            ).getString(JOURNEY_KEY, "[]");

            JSONArray array = new JSONArray(data);

            ArrayList<String> names =
                    new ArrayList<>();

            journeys.clear();

            for (int i = 0; i < array.length(); i++) {

                JSONObject item =
                        array.getJSONObject(i);

                journeys.add(item);

                names.add(
                        item.optString("from") +
                        " → " +
                        item.optString("to")
                );
            }

            if (names.isEmpty()) {
                names.add("No saved journey found");
            }

            ArrayAdapter<String> adapter =
                    new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_item,
                            names
                    );

            adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );

            savedJourneySpinner.setAdapter(adapter);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Journey load nahi hui",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void loadSavedAccounts() {

        try {
            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            ArrayList<String> accounts =
                    new ArrayList<>();

            for (JSONObject account :
                    store.getAccounts()) {

                String accountName =
                        account.optString(
                                "accountName",
                                account.optString("userId")
                        );

                accounts.add(accountName);
            }

            if (accounts.isEmpty()) {
                accounts.add("No saved IRCTC ID");
            }

            ArrayAdapter<String> adapter =
                    new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_item,
                            accounts
                    );

            adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );

            savedAccountSpinner.setAdapter(adapter);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "IRCTC ID load nahi hui",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void showJourneyDetails(int position) {

        if (position < 0 ||
                position >= journeys.size()) {

            journeyDetails.setText(
                    "Pehle Journey Details save karein"
            );

            return;
        }

        JSONObject item = journeys.get(position);

        String details =
                "From: " + item.optString("from") +
                "\nTo: " + item.optString("to") +
                "\nDate: " + item.optString("date") +
                "\nClass: " + item.optString("class") +
                "\nQuota: " + item.optString("quota");

        journeyDetails.setText(details);
    }

    private void openBookingBrowser() {

        int journeyPosition =
                savedJourneySpinner.getSelectedItemPosition();

        int accountPosition =
                savedAccountSpinner.getSelectedItemPosition();

        if (journeyPosition < 0 ||
                journeyPosition >= journeys.size()) {

            Toast.makeText(
                    this,
                    "Pehle saved journey select karein",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (savedAccountSpinner.getSelectedItem() == null ||
                savedAccountSpinner.getSelectedItem()
                        .toString()
                        .equals("No saved IRCTC ID")) {

            Toast.makeText(
                    this,
                    "Pehle IRCTC ID save karein",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        JSONObject journey =
                journeys.get(journeyPosition);

        ProgressDialog progress =
                new ProgressDialog(this);

        progress.setMessage(
                "PK BOOKING preparing..."
        );

        progress.setCancelable(false);
        progress.show();

        new Handler().postDelayed(() -> {

            progress.dismiss();

            Intent intent = new Intent(
                    SearchActivity.this,
                    WebViewActivity.class
            );

            intent.putExtra(
                    "journey",
                    journey.toString()
            );

            intent.putExtra(
                    "account_index",
                    accountPosition
            );

            startActivity(intent);

        }, 700);
    }
}
