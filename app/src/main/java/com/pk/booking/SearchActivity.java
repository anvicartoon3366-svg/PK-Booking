
package com.pk.booking;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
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

    private static final String PREF_NAME = "PK_BOOKING";
    private static final String JOURNEY_KEY = "last_journey";
    private static final String PASSENGERS_KEY = "passengers";
    private static final String CHILDREN_KEY = "children";

    private Spinner savedJourneySpinner;
    private Spinner savedAccountSpinner;
    private TextView journeyDetails;
    private Button bookNowButton;

    private JSONObject savedJourney;

    private final ArrayList<Integer> accountIndexes =
            new ArrayList<>();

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

        loadSavedJourneyAndPassengerData();
        loadSavedAccounts();

        bookNowButton.setText("BOOK NOW");

        bookNowButton.setOnClickListener(v ->
                openBookingBrowser()
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        loadSavedJourneyAndPassengerData();
        loadSavedAccounts();
    }

    private void loadSavedJourneyAndPassengerData() {

        SharedPreferences prefs =
                getSharedPreferences(
                        PREF_NAME,
                        MODE_PRIVATE
                );

        String journeyJson =
                prefs.getString(JOURNEY_KEY, "");

        ArrayList<String> labels =
                new ArrayList<>();

        savedJourney = null;

        if (journeyJson != null &&
                !journeyJson.trim().isEmpty()) {

            try {

                savedJourney =
                        new JSONObject(journeyJson);

                String from =
                        savedJourney.optString("from", "");

                String to =
                        savedJourney.optString("to", "");

                String date =
                        savedJourney.optString("date", "");

                labels.add(
                        (from.isEmpty() ? "From?" : from)
                                + " → "
                                + (to.isEmpty() ? "To?" : to)
                                + " | " + date
                );

            } catch (Exception e) {

                savedJourney = null;
            }
        }

        if (labels.isEmpty()) {
            labels.add("No saved journey found");
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        labels
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        savedJourneySpinner.setAdapter(adapter);

        savedJourneySpinner.setEnabled(
                savedJourney != null
        );

        showSavedData();
    }

    private void showSavedData() {

        if (savedJourney == null) {

            journeyDetails.setText(
                    "Pehle Journey Details aur Passenger Details save karein."
            );

            return;
        }

        SharedPreferences prefs =
                getSharedPreferences(
                        PREF_NAME,
                        MODE_PRIVATE
                );

        StringBuilder details =
                new StringBuilder();

        details.append("JOURNEY DETAILS\n");

        details.append("From: ")
                .append(savedJourney.optString("from", "-"));

        details.append("\nTo: ")
                .append(savedJourney.optString("to", "-"));

        details.append("\nDate: ")
                .append(savedJourney.optString("date", "-"));

        details.append("\nClass: ")
                .append(savedJourney.optString(
                        "travelClass",
                        savedJourney.optString("class", "-")
                ));

        details.append("\nQuota: ")
                .append(savedJourney.optString("quota", "-"));

        JSONArray passengers =
                readArray(
                        prefs.getString(
                                PASSENGERS_KEY,
                                "[]"
                        )
                );

        JSONArray children =
                readArray(
                        prefs.getString(
                                CHILDREN_KEY,
                                "[]"
                        )
                );

        details.append("\n\nPASSENGER DETAILS (")
                .append(passengers.length())
                .append(")");

        if (passengers.length() == 0) {

            details.append(
                    "\nNo passenger saved. Passenger Details mein passenger add karein."
            );

        } else {

            for (int i = 0;
                    i < passengers.length();
                    i++) {

                JSONObject passenger =
                        passengers.optJSONObject(i);

                if (passenger == null) {
                    continue;
                }

                details.append("\n")
                        .append(i + 1)
                        .append(". ")
                        .append(passenger.optString("name", ""));

                details.append(" | Age: ")
                        .append(passenger.optString("age", ""));

                details.append(" | Gender: ")
                        .append(passenger.optString("gender", ""));

                details.append(" | Berth: ")
                        .append(passenger.optString("berth", ""));

                details.append(" | Meal: ")
                        .append(passenger.optString("meal", ""));
            }
        }

        details.append("\n\nCHILD DETAILS (")
                .append(children.length())
                .append(")");

        if (children.length() == 0) {

            details.append(
                    "\nNo child details saved."
            );

        } else {

            for (int i = 0;
                    i < children.length();
                    i++) {

                JSONObject child =
                        children.optJSONObject(i);

                if (child == null) {
                    continue;
                }

                details.append("\n")
                        .append(i + 1)
                        .append(". ")
                        .append(child.optString("name", ""));

                details.append(" | Age: ")
                        .append(child.optString("age", ""));
            }
        }

        journeyDetails.setText(
                details.toString()
        );
    }

    private JSONArray readArray(String json) {

        try {

            return new JSONArray(
                    json == null || json.trim().isEmpty()
                            ? "[]"
                            : json
            );

        } catch (Exception e) {

            return new JSONArray();
        }
    }

    private void loadSavedAccounts() {

        accountIndexes.clear();

        ArrayList<String> labels =
                new ArrayList<>();

        try {

            IrctcAccountStore store =
                    new IrctcAccountStore(this);

            ArrayList<JSONObject> accounts =
                    store.getAccounts();

            for (int i = 0;
                    i < accounts.size();
                    i++) {

                JSONObject account =
                        accounts.get(i);

                accountIndexes.add(i);

                String accountName =
                        account.optString(
                                "accountName",
                                account.optString(
                                        "userId",
                                        "IRCTC Account"
                                )
                        );

                labels.add(accountName);
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "IRCTC ID load nahi hui",
                    Toast.LENGTH_SHORT
            ).show();
        }

        if (labels.isEmpty()) {

            labels.add("No saved IRCTC ID");
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        labels
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        savedAccountSpinner.setAdapter(adapter);

        savedAccountSpinner.setEnabled(
                !accountIndexes.isEmpty()
        );
    }

    private void openBookingBrowser() {

        if (savedJourney == null) {

            Toast.makeText(
                    this,
                    "Pehle Journey Details aur Passenger Details save karein.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        int accountPosition =
                savedAccountSpinner.getSelectedItemPosition();

        if (accountPosition < 0 ||
                accountPosition >= accountIndexes.size()) {

            Toast.makeText(
                    this,
                    "Pehle IRCTC ID save karein",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        int accountIndex =
                accountIndexes.get(accountPosition);

        ProgressDialog progress =
                new ProgressDialog(this);

        progress.setMessage(
                "PK BOOKING preparing..."
        );

        progress.setCancelable(false);
        progress.show();

        new Handler().postDelayed(() -> {

            if (isFinishing()) {
                return;
            }

            progress.dismiss();

            Intent intent =
                    new Intent(
                            SearchActivity.this,
                            WebViewActivity.class
                    );

            intent.putExtra(
                    "journey",
                    savedJourney.toString()
            );

            intent.putExtra(
                    "account_index",
                    accountIndex
            );

            intent.putExtra(
                    "from_station",
                    savedJourney.optString("from", "")
            );

            intent.putExtra(
                    "to_station",
                    savedJourney.optString("to", "")
            );

            intent.putExtra(
                    "journey_date",
                    savedJourney.optString("date", "")
            );

            intent.putExtra(
                    "travel_class",
                    savedJourney.optString(
                            "travelClass",
                            savedJourney.optString("class", "")
                    )
            );

            intent.putExtra(
                    "travel_quota",
                    savedJourney.optString("quota", "")
            );

            startActivity(intent);

        }, 700);
    }
}
