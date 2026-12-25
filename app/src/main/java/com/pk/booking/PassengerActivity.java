
package com.pk.booking;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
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
    private EditText coachId, mobileNumber;

    private Button journeyDate, saveJourney;

    private Spinner travelClass, travelQuota, refreshTime;
    private Spinner paymentMethod;

    private RadioGroup availabilityMode;
    private RadioGroup travelInsurance;
    private RadioGroup bookingOption;

    private CheckBox noFood;
    private CheckBox autoUpgrade;
    private CheckBox confirmBerths;
    private CheckBox coachPreferred;

    private TextView status;
    private LinearLayout passengerList, childList;

    private String selectedDate = "";

    private JSONArray passengers = new JSONArray();
    private JSONArray children = new JSONArray();

    private static final String JOURNEY_PREFS = "PKBookingJourneys";
    private static final String PLAN_PREFS = "PKBookingPlanJourney";

    private final String[] classes = {
        "All Classes",
        "Sleeper (SL)",
        "AC 3 Tier (3A)",
        "AC 2 Tier (2A)",
        "AC First Class (1A)",
        "Chair Car (CC)",
        "Second Sitting (2S)"
    };

    private final String[] quotas = {
        "General",
        "Tatkal",
        "Premium Tatkal",
        "Ladies",
        "Senior Citizen"
    };

    private final String[] refreshTimes = {
        "59:56",
        "59:57 (Recommended)",
        "59:58",
        "59:59",
        "00:00"
    };

    private final String[] paymentMethods = {
        "BHIM / UPI",
        "Credit Card",
        "Debit Card",
        "Net Banking"
    };

    private final String[] genders = {
        "Male",
        "Female",
        "Transgender"
    };

    private final String[] berths = {
        "No Preference",
        "LOWER",
        "MIDDLE",
        "UPPER",
        "SIDE LOWER",
        "SIDE UPPER",
        "WINDOW SIDE",
        "CABIN",
        "COUPE"
    };

    private final String[] meals = {
        "No Preference",
        "VEG",
        "NON VEG",
        "JAIN",
        "NO FOOD"
    };

    private final String[] countries = {
        "India",
        "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger);

        fromStation = findViewById(R.id.planFromStation);
        toStation = findViewById(R.id.planToStation);
        trainNumber = findViewById(R.id.planTrainNumber);
        trainName = findViewById(R.id.planTrainName);
        boardingStation = findViewById(R.id.planBoardingStation);

        coachId = findViewById(R.id.coachId);
        mobileNumber = findViewById(R.id.miscMobileNumber);

        journeyDate = findViewById(R.id.planJourneyDate);
        saveJourney = findViewById(R.id.btnSearchTrains);

        travelClass = findViewById(R.id.planTravelClass);
        travelQuota = findViewById(R.id.planTravelQuota);
        refreshTime = findViewById(R.id.autoRefreshTime);
        paymentMethod = findViewById(R.id.paymentMethod);

        availabilityMode = findViewById(R.id.availabilityMode);
        travelInsurance = findViewById(R.id.travelInsurance);
        bookingOption = findViewById(R.id.bookingOption);

        noFood = findViewById(R.id.checkNoFood);
        autoUpgrade = findViewById(R.id.checkAutoUpgrade);
        confirmBerths = findViewById(R.id.checkConfirmBerths);
        coachPreferred = findViewById(R.id.checkCoachPreferred);

        status = findViewById(R.id.trainSearchStatus);

        passengerList = findViewById(R.id.passengerList);
        childList = findViewById(R.id.childList);

        Button swap = findViewById(R.id.btnSwapStations);
        Button addPassenger = findViewById(R.id.addPassengerButton);
        Button addChild = findViewById(R.id.addChildButton);

        if (fromStation == null ||
            toStation == null ||
            journeyDate == null ||
            saveJourney == null ||
            travelClass == null ||
            travelQuota == null ||
            refreshTime == null ||
            availabilityMode == null ||
            passengerList == null ||
            childList == null ||
            addPassenger == null ||
            addChild == null ||
            paymentMethod == null ||
            travelInsurance == null ||
            bookingOption == null ||
            noFood == null ||
            autoUpgrade == null ||
            confirmBerths == null ||
            coachPreferred == null ||
            coachId == null ||
            mobileNumber == null) {

            Toast.makeText(
                this,
                "Layout incomplete. Check XML IDs.",
                Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        setSpinner(travelClass, classes);
        setSpinner(travelQuota, quotas);
        setSpinner(refreshTime, refreshTimes);
        setSpinner(paymentMethod, paymentMethods);

        if (swap != null) {
            swap.setOnClickListener(v -> {
                String oldFrom = value(fromStation);
                fromStation.setText(value(toStation));
                toStation.setText(oldFrom);
            });
        }

        journeyDate.setOnClickListener(
            v -> showDatePicker()
        );

        addPassenger.setOnClickListener(
            v -> showPassengerDialog(-1)
        );

        addChild.setOnClickListener(
            v -> showChildDialog(-1)
        );

        saveJourney.setOnClickListener(
            v -> saveJourney()
        );

        loadLastJourney();
    }

    private void setSpinner(
        Spinner spinner,
        String[] values
    ) {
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
                    TextView tv = (TextView)
                        super.getView(
                            position,
                            convertView,
                            parent
                        );

                    tv.setTextColor(Color.WHITE);
                    tv.setTextSize(16);
                    tv.setPadding(12, 12, 12, 12);

                    return tv;
                }

                @Override
                public View getDropDownView(
                    int position,
                    View convertView,
                    ViewGroup parent
                ) {
                    TextView tv = (TextView)
                        super.getDropDownView(
                            position,
                            convertView,
                            parent
                        );

                    tv.setTextColor(Color.WHITE);
                    tv.setTextSize(16);
                    tv.setPadding(20, 16, 20, 16);
                    tv.setBackgroundColor(
                        Color.rgb(35, 25, 45)
                    );

                    return tv;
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

    private EditText input(String hint) {
        EditText edit = new EditText(this);

        edit.setHint(hint);
        edit.setHintTextColor(Color.GRAY);
        edit.setTextColor(Color.WHITE);
        edit.setSingleLine(true);
        edit.setPadding(18, 10, 18, 10);
        edit.setBackgroundColor(
            Color.rgb(45, 45, 55)
        );

        return edit;
    }

    private Spinner dialogSpinner(String[] options) {
        Spinner spinner = new Spinner(this);

        ArrayAdapter<String> adapter =
            new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                options
            );

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);

        return spinner;
    }

    private CheckBox checkBox(String text) {
        CheckBox cb = new CheckBox(this);

        cb.setText(text);
        cb.setTextColor(Color.WHITE);

        return cb;
    }

    private LinearLayout dialogLayout() {
        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(
            LinearLayout.VERTICAL
        );

        layout.setPadding(24, 12, 24, 12);
        layout.setBackgroundColor(
            Color.rgb(30, 30, 40)
        );

        return layout;
    }

    private void addField(
        LinearLayout layout,
        String label,
        View field
    ) {
        TextView title = new TextView(this);

        title.setText(label);
        title.setTextColor(Color.WHITE);
        title.setTextSize(13);
        title.setPadding(0, 8, 0, 3);

        layout.addView(title);
        layout.addView(field);
    }

    private String selected(Spinner spinner) {
        Object item = spinner.getSelectedItem();

        return item == null
            ? ""
            : item.toString();
    }

    private void selectSpinner(
        Spinner spinner,
        String value
    ) {
        if (spinner == null || value == null) {
            return;
        }

        for (int i = 0; i < spinner.getCount(); i++) {
            Object item =
                spinner.getItemAtPosition(i);

            if (item != null &&
                item.toString().equalsIgnoreCase(value)) {

                spinner.setSelection(i);
                return;
            }
        }
    }

    private String value(EditText editText) {
        return editText == null
            ? ""
            : editText.getText().toString().trim();
    }
    private void showPassengerDialog(int index) {
        boolean editing = index >= 0;
        JSONObject old = editing ? passengers.optJSONObject(index) : null;

        LinearLayout layout = dialogLayout();

        EditText name = input("Passenger Name");
        EditText age = input("Age");
        age.setInputType(2);

        Spinner gender = dialogSpinner(genders);
        Spinner berth = dialogSpinner(berths);
        Spinner meal = dialogSpinner(meals);
        Spinner country = dialogSpinner(countries);

        CheckBox concession = checkBox("Avail Concession");
        CheckBox optBerth = checkBox("Opt Berth");
        CheckBox bedRoll = checkBox("Bed Roll");

        if (old != null) {
            name.setText(old.optString("name"));
            age.setText(old.optString("age"));
            selectSpinner(gender, old.optString("gender"));
            selectSpinner(berth, old.optString("berth"));
            selectSpinner(meal, old.optString("meal"));
            selectSpinner(country, old.optString("country"));
            concession.setChecked(old.optBoolean("concession"));
            optBerth.setChecked(old.optBoolean("optBerth"));
            bedRoll.setChecked(old.optBoolean("bedRoll"));
        }

        addField(layout, "Passenger Name", name);
        addField(layout, "Age", age);
        addField(layout, "Gender", gender);
        addField(layout, "Berth Preference", berth);
        addField(layout, "Meal Preference", meal);
        addField(layout, "Country", country);

        layout.addView(concession);
        layout.addView(optBerth);
        layout.addView(bedRoll);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle(editing ? "Edit Passenger" : "Add Passenger")
            .setView(layout)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create();

        dialog.setOnShowListener(v ->
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {

                    String passengerName = value(name);
                    String passengerAge = value(age);

                    if (passengerName.isEmpty()) {
                        name.setError("Name required");
                        return;
                    }

                    if (passengerAge.isEmpty()) {
                        age.setError("Age required");
                        return;
                    }

                    try {
                        int a = Integer.parseInt(passengerAge);
                        if (a < 1 || a > 125) {
                            age.setError("Enter valid age");
                            return;
                        }
                    } catch (NumberFormatException e) {
                        age.setError("Enter valid age");
                        return;
                    }

                    JSONObject passenger = new JSONObject();

                    try {
                        passenger.put("name", passengerName);
                        passenger.put("age", passengerAge);
                        passenger.put("gender", selected(gender));
                        passenger.put("berth", selected(berth));
                        passenger.put("meal", selected(meal));
                        passenger.put("country", selected(country));
                        passenger.put("concession", concession.isChecked());
                        passenger.put("optBerth", optBerth.isChecked());
                        passenger.put("bedRoll", bedRoll.isChecked());

                        if (editing) {
                            passengers.put(index, passenger);
                        } else {
                            passengers.put(passenger);
                        }

                    } catch (org.json.JSONException e) {
                        Toast.makeText(this, "Passenger save error",
                            Toast.LENGTH_SHORT).show();
                        return;
                    }

                    savePassengerData();
                    renderPassengers();
                    dialog.dismiss();
                })
        );

        dialog.show();
    }

    private void showChildDialog(int index) {
        boolean editing = index >= 0;
        JSONObject old = editing ? children.optJSONObject(index) : null;

        LinearLayout layout = dialogLayout();

        EditText name = input("Child Name");
        EditText age = input("Child Age");
        age.setInputType(2);

        Spinner gender = dialogSpinner(genders);

        if (old != null) {
            name.setText(old.optString("name"));
            age.setText(old.optString("age"));
            selectSpinner(gender, old.optString("gender"));
        }

        addField(layout, "Child Name", name);
        addField(layout, "Child Age", age);
        addField(layout, "Gender", gender);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle(editing ? "Edit Child" : "Add Child")
            .setView(layout)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create();

        dialog.setOnShowListener(v ->
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {

                    String childName = value(name);
                    String childAge = value(age);

                    if (childName.isEmpty()) {
                        name.setError("Name required");
                        return;
                    }

                    if (childAge.isEmpty()) {
                        age.setError("Age required");
                        return;
                    }

                    try {
                        int a = Integer.parseInt(childAge);
                        if (a < 1 || a > 11) {
                            age.setError("Enter valid child age");
                            return;
                        }
                    } catch (NumberFormatException e) {
                        age.setError("Enter valid age");
                        return;
                    }

                    JSONObject child = new JSONObject();

                    try {
                        child.put("name", childName);
                        child.put("age", childAge);
                        child.put("gender", selected(gender));

                        if (editing) {
                            children.put(index, child);
                        } else {
                            children.put(child);
                        }

                    } catch (org.json.JSONException e) {
                        Toast.makeText(this, "Child save error",
                            Toast.LENGTH_SHORT).show();
                        return;
                    }

                    savePassengerData();
                    renderChildren();
                    dialog.dismiss();
                })
        );

        dialog.show();
    }

    private void renderPassengers() {
        passengerList.removeAllViews();

        for (int i = 0; i < passengers.length(); i++) {
            final int index = i;
            JSONObject passenger = passengers.optJSONObject(i);
            if (passenger == null) continue;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(16, 12, 16, 12);
            card.setBackgroundColor(Color.rgb(42, 42, 55));

            TextView details = new TextView(this);
            details.setTextColor(Color.WHITE);
            details.setTextSize(14);
            details.setText(
                passenger.optString("name") +
                "\nAge: " + passenger.optString("age") +
                " | " + passenger.optString("gender") +
                "\nBerth: " + passenger.optString("berth") +
                " | Meal: " + passenger.optString("meal")
            );
            card.addView(details);

            LinearLayout buttons = new LinearLayout(this);

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(v -> showPassengerDialog(index));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(v -> deletePassenger(index));

            buttons.addView(edit);
            buttons.addView(delete);
            card.addView(buttons);

            LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                );

            params.setMargins(0, 8, 0, 8);
            passengerList.addView(card, params);
        }
    }

    private void renderChildren() {
        childList.removeAllViews();

        for (int i = 0; i < children.length(); i++) {
            final int index = i;
            JSONObject child = children.optJSONObject(i);
            if (child == null) continue;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(16, 12, 16, 12);
            card.setBackgroundColor(Color.rgb(42, 42, 55));

            TextView details = new TextView(this);
            details.setTextColor(Color.WHITE);
            details.setTextSize(14);
            details.setText(
                child.optString("name") +
                "\nAge: " + child.optString("age") +
                " | " + child.optString("gender")
            );
            card.addView(details);

            LinearLayout buttons = new LinearLayout(this);

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(v -> showChildDialog(index));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(v -> deleteChild(index));

            buttons.addView(edit);
            buttons.addView(delete);
            card.addView(buttons);

            LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                );

            params.setMargins(0, 8, 0, 8);
            childList.addView(card, params);
        }
    }

    private void deletePassenger(int index) {
        new AlertDialog.Builder(this)
            .setTitle("Delete Passenger?")
            .setMessage("Are you sure you want to delete this passenger?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete", (dialog, which) -> {
                passengers = removeJsonItem(passengers, index);
                savePassengerData();
                renderPassengers();
            })
            .show();
    }

    private void deleteChild(int index) {
        new AlertDialog.Builder(this)
            .setTitle("Delete Child?")
            .setMessage("Are you sure you want to delete this child?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete", (dialog, which) -> {
                children = removeJsonItem(children, index);
                savePassengerData();
                renderChildren();
            })
            .show();
    }

    private JSONArray removeJsonItem(JSONArray array, int index) {
        JSONArray result = new JSONArray();

        for (int i = 0; i < array.length(); i++) {
            if (i != index) {
                result.put(array.opt(i));
            }
        }

        return result;
    }

    private void savePassengerData() {
        SharedPreferences prefs =
            getSharedPreferences(PLAN_PREFS, MODE_PRIVATE);

        prefs.edit()
            .putString("passenger_data", passengers.toString())
            .putString("child_data", children.toString())
            .apply();
    }
        private void saveJourney() {
        String from = value(fromStation);
        String to = value(toStation);

        if (from.isEmpty()) {
            fromStation.setError("From station required");
            return;
        }

        if (to.isEmpty()) {
            toStation.setError("To station required");
            return;
        }

        if (selectedDate.isEmpty()) {
            Toast.makeText(this, "Please select journey date",
                Toast.LENGTH_SHORT).show();
            return;
        }

        if (passengers.length() == 0) {
            Toast.makeText(this, "Add at least one passenger",
                Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject journey = new JSONObject();

            journey.put("from", from);
            journey.put("to", to);
            journey.put("trainNumber", value(trainNumber));
            journey.put("trainName", value(trainName));
            journey.put("boardingStation", value(boardingStation));
            journey.put("journeyDate", selectedDate);
            journey.put("travelClass", selected(travelClass));
            journey.put("quota", selected(travelQuota));
            journey.put("refreshTime", selected(refreshTime));
            journey.put("availabilityMode", getAvailabilityPreference());

            // Passenger and Child Details
            journey.put("passengers", passengers);
            journey.put("children", children);

            // Miscellaneous Settings
            journey.put("noFood", noFood.isChecked());
            journey.put("autoUpgrade", autoUpgrade.isChecked());
            journey.put("confirmBerths", confirmBerths.isChecked());
            journey.put("travelInsurance", getRadioText(travelInsurance));
            journey.put("bookingOption", getRadioText(bookingOption));
            journey.put("coachPreferred", coachPreferred.isChecked());
            journey.put("coachId", value(coachId));
            journey.put("mobileNumber", value(mobileNumber));
            journey.put("paymentMethod", selected(paymentMethod));

            SharedPreferences prefs =
                getSharedPreferences(JOURNEY_PREFS, MODE_PRIVATE);

            JSONArray journeys = new JSONArray(
                prefs.getString("journeys", "[]")
            );

            journeys.put(journey);

            prefs.edit()
                .putString("journeys", journeys.toString())
                .apply();

            SharedPreferences planPrefs =
                getSharedPreferences(PLAN_PREFS, MODE_PRIVATE);

            planPrefs.edit()
                .putString("last_journey", journey.toString())
                .putString("passenger_data", passengers.toString())
                .putString("child_data", children.toString())
                .apply();

            if (status != null) {
                status.setText("Journey saved successfully");
            }

            Toast.makeText(this, "Journey saved successfully",
                Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this, "Save error: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
    }

    private String getAvailabilityPreference() {
        int checkedId = availabilityMode.getCheckedRadioButtonId();

        if (checkedId == -1) return "";

        RadioButton selectedButton = findViewById(checkedId);

        return selectedButton == null ? "" :
            selectedButton.getText().toString();
    }

    private String getRadioText(RadioGroup group) {
        if (group == null) return "";

        int checkedId = group.getCheckedRadioButtonId();

        if (checkedId == -1) return "";

        RadioButton button = findViewById(checkedId);

        return button == null ? "" :
            button.getText().toString();
    }

    private void selectRadioByText(RadioGroup group, String value) {
        if (group == null || value == null || value.isEmpty()) return;

        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);

            if (child instanceof RadioButton) {
                RadioButton radio = (RadioButton) child;

                if (radio.getText().toString().equalsIgnoreCase(value)) {
                    radio.setChecked(true);
                    return;
                }
            }
        }
    }

    private void loadLastJourney() {
        SharedPreferences prefs =
            getSharedPreferences(PLAN_PREFS, MODE_PRIVATE);

        try {
            passengers = new JSONArray(
                prefs.getString("passenger_data", "[]")
            );

            children = new JSONArray(
                prefs.getString("child_data", "[]")
            );

        } catch (Exception e) {
            passengers = new JSONArray();
            children = new JSONArray();
        }

        renderPassengers();
        renderChildren();

        String last = prefs.getString("last_journey", "");

        if (last.isEmpty()) return;

        try {
            JSONObject journey = new JSONObject(last);

            fromStation.setText(journey.optString("from"));
            toStation.setText(journey.optString("to"));
            trainNumber.setText(journey.optString("trainNumber"));
            trainName.setText(journey.optString("trainName"));
            boardingStation.setText(
                journey.optString("boardingStation")
            );

            selectedDate = journey.optString("journeyDate");

            if (!selectedDate.isEmpty()) {
                journeyDate.setText("JOURNEY DATE: " + selectedDate);
            }

            selectSpinner(travelClass,
                journey.optString("travelClass"));

            selectSpinner(travelQuota,
                journey.optString("quota"));

            selectSpinner(refreshTime,
                journey.optString("refreshTime"));

            // Availability
            String mode = journey.optString("availabilityMode");

            for (int i = 0; i < availabilityMode.getChildCount(); i++) {
                View child = availabilityMode.getChildAt(i);

                if (child instanceof RadioButton) {
                    RadioButton radio = (RadioButton) child;

                    if (radio.getText().toString().equals(mode)) {
                        radio.setChecked(true);
                        break;
                    }
                }
            }

            // Miscellaneous Settings
            noFood.setChecked(journey.optBoolean("noFood", false));
            autoUpgrade.setChecked(
                journey.optBoolean("autoUpgrade", false)
            );
            confirmBerths.setChecked(
                journey.optBoolean("confirmBerths", false)
            );

            selectRadioByText(
                travelInsurance,
                journey.optString("travelInsurance")
            );

            selectRadioByText(
                bookingOption,
                journey.optString("bookingOption")
            );

            coachPreferred.setChecked(
                journey.optBoolean("coachPreferred", false)
            );

            coachId.setText(journey.optString("coachId"));
            mobileNumber.setText(journey.optString("mobileNumber"));

            selectSpinner(
                paymentMethod,
                journey.optString("paymentMethod")
            );

        } catch (Exception e) {
            Toast.makeText(this, "Previous journey load error",
                Toast.LENGTH_SHORT).show();
        }
    }
}
