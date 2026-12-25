
package com.pk.booking;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

public class PassengerActivity extends Activity {

    private EditText fromStation, toStation, trainNumber;
    private EditText trainName, boardingStation;
    private EditText coachId, mobileNumber;

    private Button journeyDate, saveJourney;

    private Spinner travelClass, travelQuota, refreshTime;
    private Spinner paymentSelectionTime;
    private Spinner qrProviderSpinner, upiAppSpinner;

    private RadioGroup availabilityMode;
    private RadioGroup travelInsurance;
    private RadioGroup bookingOption;
    private RadioGroup paymentMethodGroup;
    private RadioGroup upiModeGroup;

    private TextView status, advancedPaymentHeader;

    private LinearLayout passengerList, childList;
    private LinearLayout advancedPaymentContent;
    private LinearLayout qrOptionsLayout, upiAppOptionsLayout;

    private CheckBox noFood, autoUpgrade;
    private CheckBox confirmBerths, coachPreferred;

    private String selectedDate = "";
    private SharedPreferences preferences;

    private JSONArray passengers = new JSONArray();
    private JSONArray children = new JSONArray();

    private final String[] classes = {
        "All Classes", "Sleeper (SL)", "AC 3 Tier (3A)",
        "AC 2 Tier (2A)", "AC First Class (1A)",
        "Chair Car (CC)", "Second Sitting (2S)"
    };

    private final String[] quotas = {
        "General", "Tatkal", "Premium Tatkal",
        "Ladies", "Senior Citizen"
    };

    private final String[] refreshTimes = {
        "59:56", "59:57 (Recommended)",
        "59:58", "59:59", "00:00"
    };

    private final String[] paymentTimes = {
        "No delay",
        "00:40", "00:41", "00:42", "00:43",
        "00:44", "00:45", "00:46", "00:47",
        "00:48", "00:49", "00:50", "00:51",
        "00:52", "00:53", "00:54", "00:55",
        "00:56", "00:57", "00:58", "00:59"
    };

    private final String[] qrProviders = {
        "Phone QR", "Paytm QR"
    };

    private final String[] upiApps = {
        "PhonePe UPI", "Paytm UPI",
        "IRCTC iPay UPI", "PayU UPI"
    };

    private final String[] genders = {
        "Male", "Female", "Transgender"
    };

    private final String[] berths = {
        "No Preference", "LOWER", "MIDDLE", "UPPER",
        "SIDE LOWER", "SIDE UPPER", "WINDOW SIDE",
        "CABIN", "COUPE"
    };

    private final String[] meals = {
        "No Preference", "VEG", "NON VEG",
        "JAIN", "NO FOOD"
    };

    private final String[] concessions = {
        "No Concession", "Avail Concession"
    };

    private final String[] countries = {
        "India", "Afghanistan", "Australia", "Bangladesh",
        "Bhutan", "Canada", "China", "France", "Germany",
        "Japan", "Nepal", "Singapore", "Sri Lanka",
        "United Arab Emirates", "United Kingdom",
        "United States"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passenger);

        preferences = getSharedPreferences(
                "PK_BOOKING", MODE_PRIVATE);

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

        paymentMethodGroup =
                findViewById(R.id.paymentMethodGroup);

        paymentSelectionTime =
                findViewById(R.id.paymentSelectionTime);

        advancedPaymentHeader =
                findViewById(R.id.advancedPaymentHeader);

        advancedPaymentContent =
                findViewById(R.id.advancedPaymentContent);

        availabilityMode =
                findViewById(R.id.availabilityMode);

        travelInsurance =
                findViewById(R.id.travelInsurance);

        bookingOption =
                findViewById(R.id.bookingOption);

        noFood = findViewById(R.id.checkNoFood);
        autoUpgrade = findViewById(R.id.checkAutoUpgrade);
        confirmBerths = findViewById(R.id.checkConfirmBerths);
        coachPreferred = findViewById(R.id.checkCoachPreferred);

        passengerList = findViewById(R.id.passengerList);
        childList = findViewById(R.id.childList);

        status = findViewById(R.id.trainSearchStatus);

        upiModeGroup = findViewById(R.id.upiModeGroup);
        qrOptionsLayout = findViewById(R.id.qrOptionsLayout);
        upiAppOptionsLayout = findViewById(R.id.upiAppOptionsLayout);

        qrProviderSpinner =
                findViewById(R.id.qrProviderSpinner);

        upiAppSpinner =
                findViewById(R.id.upiAppSpinner);

        Button swap = findViewById(R.id.btnSwapStations);
        Button addPassenger =
                findViewById(R.id.addPassengerButton);
        Button addChild =
                findViewById(R.id.addChildButton);

        if (!checkRequiredViews(addPassenger, addChild)) {
            Toast.makeText(this,
                    "Layout incomplete. Check XML IDs.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setSpinner(travelClass, classes);
        setSpinner(travelQuota, quotas);
        setSpinner(refreshTime, refreshTimes);
        setSpinner(paymentSelectionTime, paymentTimes);
        setSpinner(qrProviderSpinner, qrProviders);
        setSpinner(upiAppSpinner, upiApps);

        advancedPaymentHeader.setOnClickListener(v -> {
            boolean visible =
                    advancedPaymentContent.getVisibility()
                    == View.VISIBLE;

            advancedPaymentContent.setVisibility(
                    visible ? View.GONE : View.VISIBLE);

            advancedPaymentHeader.setText(
                    visible
                    ? "▼ Advanced Payment Settings"
                    : "▲ Advanced Payment Settings");
        });

        upiModeGroup.setOnCheckedChangeListener(
                (group, checkedId) -> updateUpiVisibility());

        updateUpiVisibility();

        if (swap != null) {
            swap.setOnClickListener(v -> {
                String oldFrom = value(fromStation);
                fromStation.setText(value(toStation));
                toStation.setText(oldFrom);
            });
        }

        journeyDate.setOnClickListener(v -> showDatePicker());

        addPassenger.setOnClickListener(
                v -> showPassengerDialog(-1));

        addChild.setOnClickListener(
                v -> showChildDialog());

        saveJourney.setOnClickListener(v -> saveJourney());

        loadLastJourney();
    }

    private boolean checkRequiredViews(
            Button addPassenger, Button addChild) {

        return fromStation != null
                && toStation != null
                && trainNumber != null
                && trainName != null
                && boardingStation != null
                && coachId != null
                && mobileNumber != null
                && journeyDate != null
                && saveJourney != null
                && travelClass != null
                && travelQuota != null
                && refreshTime != null
                && paymentMethodGroup != null
                && paymentSelectionTime != null
                && advancedPaymentHeader != null
                && advancedPaymentContent != null
                && availabilityMode != null
                && travelInsurance != null
                && bookingOption != null
                && noFood != null
                && autoUpgrade != null
                && confirmBerths != null
                && coachPreferred != null
                && passengerList != null
                && childList != null
                && upiModeGroup != null
                && qrOptionsLayout != null
                && upiAppOptionsLayout != null
                && qrProviderSpinner != null
                && upiAppSpinner != null
                && status != null
                && addPassenger != null
                && addChild != null;
    }

    private void updateUpiVisibility() {
        if (upiModeGroup == null) return;

        int selectedId =
                upiModeGroup.getCheckedRadioButtonId();

        boolean qrSelected = selectedId == R.id.upiModeQr;
        boolean appSelected = selectedId == R.id.upiModeApp;

        qrOptionsLayout.setVisibility(
                qrSelected ? View.VISIBLE : View.GONE);

        upiAppOptionsLayout.setVisibility(
                appSelected ? View.VISIBLE : View.GONE);
    }

    private void setSpinner(
            Spinner spinner, String[] values) {

        if (spinner == null) return;

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        values) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent) {

                TextView tv = (TextView) super.getView(
                        position, convertView, parent);

                tv.setTextColor(Color.WHITE);
                tv.setTextSize(16);
                tv.setPadding(12, 12, 12, 12);
                return tv;
            }

            @Override
            public View getDropDownView(
                    int position,
                    View convertView,
                    ViewGroup parent) {

                TextView tv = (TextView) super.getDropDownView(
                        position, convertView, parent);

                tv.setTextColor(Color.WHITE);
                tv.setTextSize(16);
                tv.setPadding(20, 16, 20, 16);
                tv.setBackgroundColor(Color.rgb(35, 25, 45));

                return tv;
            }
        };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spinner.setAdapter(adapter);
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();

        if (!selectedDate.isEmpty()) {
            try {
                calendar.setTime(
                        new java.text.SimpleDateFormat(
                                "dd-MM-yyyy",
                                Locale.getDefault())
                                .parse(selectedDate));
            } catch (Exception ignored) { }
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    selectedDate = String.format(
                            Locale.getDefault(),
                            "%02d-%02d-%04d",
                            day, month + 1, year);

                    journeyDate.setText(
                            "JOURNEY DATE: " + selectedDate);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));

        dialog.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000);

        dialog.show();
    }

    private EditText input(String hint) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setHintTextColor(Color.GRAY);
        edit.setTextColor(Color.WHITE);
        edit.setSingleLine(true);
        edit.setPadding(18, 10, 18, 10);
        edit.setBackgroundColor(Color.rgb(45, 45, 55));
        return edit;
    }

    private Spinner dialogSpinner(String[] options) {
        Spinner spinner = new Spinner(this);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                options);

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spinner.setAdapter(adapter);
        return spinner;
    }

    private LinearLayout dialogLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 12, 24, 12);
        layout.setBackgroundColor(Color.rgb(30, 30, 40));
        return layout;
    }

    private void addField(
            LinearLayout layout, String label, View field) {

        TextView title = new TextView(this);
        title.setText(label);
        title.setTextColor(Color.WHITE);
        title.setTextSize(13);
        title.setPadding(0, 8, 0, 3);

        layout.addView(title);
        layout.addView(field);
    }

    private String value(EditText editText) {
        return editText == null
                ? ""
                : editText.getText().toString().trim();
    }

    private String selected(Spinner spinner) {
        if (spinner == null) return "";

        Object item = spinner.getSelectedItem();
        return item == null ? "" : item.toString();
    }

    private void selectSpinner(
            Spinner spinner, String value) {

        if (spinner == null || value == null) return;

        for (int i = 0; i < spinner.getCount(); i++) {
            Object item = spinner.getItemAtPosition(i);

            if (item != null &&
                    item.toString().equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }
    private void showPassengerDialog(int editPosition) {
        JSONObject existing = null;

        if (editPosition >= 0 &&
                editPosition < passengers.length()) {
            existing = passengers.optJSONObject(editPosition);
        }

        EditText nameField = input("Passenger Name");
        EditText ageField = input("Age");
        ageField.setInputType(InputType.TYPE_CLASS_NUMBER);

        Spinner genderSpinner = dialogSpinner(genders);
        Spinner berthSpinner = dialogSpinner(berths);
        Spinner mealSpinner = dialogSpinner(meals);
        Spinner concessionSpinner = dialogSpinner(concessions);
        Spinner countrySpinner = dialogSpinner(countries);

        CheckBox optBerthCheck = new CheckBox(this);
        optBerthCheck.setText("Opt Berth");

        CheckBox bedRollCheck = new CheckBox(this);
        bedRollCheck.setText("Bed Roll");

        if (existing != null) {
            nameField.setText(existing.optString("name", ""));
            ageField.setText(existing.optString("age", ""));

            selectSpinner(genderSpinner,
                    existing.optString("gender", "Male"));

            selectSpinner(berthSpinner,
                    existing.optString("berth", ""));

            selectSpinner(mealSpinner,
                    existing.optString("meal", ""));

            selectSpinner(concessionSpinner,
                    existing.optString("concession", ""));

            selectSpinner(countrySpinner,
                    existing.optString("country", "India"));

            optBerthCheck.setChecked(
                    existing.optBoolean("optBerth", false));

            bedRollCheck.setChecked(
                    existing.optBoolean("bedRoll", false));

        } else {
            selectSpinner(genderSpinner, "Male");
            selectSpinner(countrySpinner, "India");
        }

        LinearLayout layout = dialogLayout();

        addField(layout, "Name", nameField);
        addField(layout, "Age", ageField);
        addField(layout, "Gender", genderSpinner);
        addField(layout, "Berth Preference", berthSpinner);
        addField(layout, "Select Meal", mealSpinner);
        addField(layout, "Avail Concession", concessionSpinner);
        addField(layout, "Country", countrySpinner);

        layout.addView(optBerthCheck);
        layout.addView(bedRollCheck);

        new AlertDialog.Builder(this)
                .setTitle(editPosition >= 0
                        ? "Edit Passenger" : "Add Passenger")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name =
                            nameField.getText().toString().trim();

                    String age =
                            ageField.getText().toString().trim();

                    if (name.isEmpty() || age.isEmpty()) {
                        Toast.makeText(this,
                                "Name aur Age bhariye",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        JSONObject passenger = new JSONObject();

                        passenger.put("name", name);
                        passenger.put("age", age);
                        passenger.put("gender", selected(genderSpinner));
                        passenger.put("berth", selected(berthSpinner));
                        passenger.put("meal", selected(mealSpinner));
                        passenger.put("concession",
                                selected(concessionSpinner));
                        passenger.put("country",
                                selected(countrySpinner));
                        passenger.put("optBerth",
                                optBerthCheck.isChecked());
                        passenger.put("bedRoll",
                                bedRollCheck.isChecked());

                        if (editPosition >= 0 &&
                                editPosition < passengers.length()) {
                            passengers.put(editPosition, passenger);
                        } else {
                            passengers.put(passenger);
                        }

                        renderPassengers();
                        savePassengerData();

                    } catch (Exception e) {
                        Toast.makeText(this,
                                "Passenger save nahi hua",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void showChildDialog() {
        EditText childName = input("Child Name");
        EditText childAge = input("Child Age");

        childAge.setInputType(InputType.TYPE_CLASS_NUMBER);

        LinearLayout layout = dialogLayout();
        addField(layout, "Name", childName);
        addField(layout, "Age", childAge);

        new AlertDialog.Builder(this)
                .setTitle("Add Child")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name =
                            childName.getText().toString().trim();

                    String age =
                            childAge.getText().toString().trim();

                    if (name.isEmpty() || age.isEmpty()) {
                        Toast.makeText(this,
                                "Child ka Name aur Age bhariye",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        JSONObject child = new JSONObject();
                        child.put("name", name);
                        child.put("age", age);

                        children.put(child);

                        renderChildren();
                        savePassengerData();

                    } catch (Exception e) {
                        Toast.makeText(this,
                                "Child save nahi hua",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void renderPassengers() {
        passengerList.removeAllViews();

        for (int i = 0; i < passengers.length(); i++) {
            final int position = i;

            JSONObject passenger =
                    passengers.optJSONObject(i);

            if (passenger == null) continue;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(16, 12, 16, 12);

            TextView details = new TextView(this);

            details.setText(
                    passenger.optString("name", "") +
                    " | Age: " + passenger.optString("age", "") +
                    " | " + passenger.optString("gender", "Male") +
                    "\nBerth: " + passenger.optString("berth", "") +
                    " | Meal: " + passenger.optString("meal", "") +
                    "\nConcession: " +
                    passenger.optString("concession", "") +
                    " | Country: " +
                    passenger.optString("country", "India")
            );

            card.addView(details);

            CheckBox optBerthView = new CheckBox(this);
            optBerthView.setText("Opt Berth");
            optBerthView.setChecked(
                    passenger.optBoolean("optBerth", false));
            optBerthView.setEnabled(false);
            card.addView(optBerthView);

            CheckBox bedRollView = new CheckBox(this);
            bedRollView.setText("Bed Roll");
            bedRollView.setChecked(
                    passenger.optBoolean("bedRoll", false));
            bedRollView.setEnabled(false);
            card.addView(bedRollView);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(
                    v -> showPassengerDialog(position));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(
                    v -> deletePassenger(position));

            actions.addView(edit);
            actions.addView(delete);
            card.addView(actions);

            passengerList.addView(card);
        }
    }

    private void renderChildren() {
        childList.removeAllViews();

        for (int i = 0; i < children.length(); i++) {
            final int position = i;

            JSONObject child = children.optJSONObject(i);
            if (child == null) continue;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setPadding(12, 8, 12, 8);

            TextView details = new TextView(this);
            details.setText(
                    child.optString("name", "") +
                    " | Age: " + child.optString("age", "")
            );

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(
                    v -> editChild(position));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(
                    v -> deleteChild(position));

            card.addView(details);
            card.addView(edit);
            card.addView(delete);

            childList.addView(card);
        }
    }

    private void editChild(int position) {
        JSONObject child = children.optJSONObject(position);
        if (child == null) return;

        EditText childName = input("Child Name");
        EditText childAge = input("Child Age");

        childAge.setInputType(InputType.TYPE_CLASS_NUMBER);

        childName.setText(child.optString("name", ""));
        childAge.setText(child.optString("age", ""));

        LinearLayout layout = dialogLayout();
        addField(layout, "Name", childName);
        addField(layout, "Age", childAge);

        new AlertDialog.Builder(this)
                .setTitle("Edit Child")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name =
                            childName.getText().toString().trim();

                    String age =
                            childAge.getText().toString().trim();

                    if (name.isEmpty() || age.isEmpty()) return;

                    try {
                        JSONObject updated = new JSONObject();
                        updated.put("name", name);
                        updated.put("age", age);

                        children.put(position, updated);

                        renderChildren();
                        savePassengerData();

                    } catch (Exception e) {
                        Toast.makeText(this,
                                "Child update nahi hua",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void deletePassenger(int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Passenger")
                .setMessage(
                        "Kya aap is passenger ko delete karna chahte hain?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    passengers =
                            removeJsonItem(passengers, position);

                    renderPassengers();
                    savePassengerData();
                })
                .show();
    }

    private void deleteChild(int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Child")
                .setMessage(
                        "Kya aap is child ko delete karna chahte hain?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    children =
                            removeJsonItem(children, position);

                    renderChildren();
                    savePassengerData();
                })
                .show();
    }

    private JSONArray removeJsonItem(
            JSONArray source, int position) {

        JSONArray result = new JSONArray();

        for (int i = 0; i < source.length(); i++) {
            if (i != position) {
                result.put(source.opt(i));
            }
        }

        return result;
    }

    private void savePassengerData() {
        try {
            SharedPreferences.Editor editor =
                    preferences.edit();

            editor.putString(
                    "passengers", passengers.toString());

            editor.putString(
                    "children", children.toString());

            editor.apply();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Passenger data save nahi hua",
                    Toast.LENGTH_SHORT).show();
        }
    }
    private String getAvailabilityPreference() {
        return getRadioText(availabilityMode);
    }

    private String getRadioText(RadioGroup group) {
        if (group == null ||
                group.getCheckedRadioButtonId() == -1) {
            return "";
        }

        RadioButton selectedButton =
                findViewById(group.getCheckedRadioButtonId());

        return selectedButton == null
                ? ""
                : selectedButton.getText().toString();
    }

    private void selectRadioByText(
            RadioGroup group, String value) {

        if (group == null || value == null ||
                value.isEmpty()) return;

        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);

            if (child instanceof RadioButton) {
                RadioButton radio = (RadioButton) child;

                if (radio.getText().toString()
                        .equalsIgnoreCase(value)) {
                    radio.setChecked(true);
                    return;
                }
            }
        }
    }

    private void saveJourney() {
        String from = value(fromStation);
        String to = value(toStation);

        if (from.isEmpty() || to.isEmpty()) {
            Toast.makeText(this,
                    "From aur To station bhariye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDate.isEmpty()) {
            Toast.makeText(this,
                    "Journey date select kijiye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (passengers.length() == 0) {
            Toast.makeText(this,
                    "Kam se kam ek passenger add kijiye",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject journey = new JSONObject();

            journey.put("from", from);
            journey.put("to", to);
            journey.put("date", selectedDate);
            journey.put("trainNumber", value(trainNumber));
            journey.put("trainName", value(trainName));
            journey.put("boardingStation", value(boardingStation));

            journey.put("travelClass", selected(travelClass));
            journey.put("quota", selected(travelQuota));

            journey.put("availability",
                    getAvailabilityPreference());

            journey.put("autoRefreshTime",
                    selected(refreshTime));

            journey.put("noFood", noFood.isChecked());
            journey.put("autoUpgrade", autoUpgrade.isChecked());
            journey.put("confirmBerths", confirmBerths.isChecked());
            journey.put("coachPreferred", coachPreferred.isChecked());

            journey.put("coachId", value(coachId));
            journey.put("mobileNumber", value(mobileNumber));

            journey.put("travelInsurance",
                    getRadioText(travelInsurance));

            journey.put("bookingOption",
                    getRadioText(bookingOption));

            journey.put("paymentMethod",
                    getRadioText(paymentMethodGroup));

            journey.put("paymentSelectionTime",
                    selected(paymentSelectionTime));

            journey.put("upiMode",
                    getRadioText(upiModeGroup));

            journey.put("qrProvider",
                    selected(qrProviderSpinner));

            journey.put("upiApp",
                    selected(upiAppSpinner));

            SharedPreferences.Editor editor =
                    preferences.edit();

            editor.putString(
                    "last_journey", journey.toString());

            editor.putString(
                    "passengers", passengers.toString());

            editor.putString(
                    "children", children.toString());

            editor.apply();

            Toast.makeText(this,
                    "Journey aur Passenger Details save ho gaye",
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Data save karte samay error aaya",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void loadLastJourney() {
        try {
            String savedJourney =
                    preferences.getString("last_journey", "");

            passengers = new JSONArray(
                    preferences.getString("passengers", "[]"));

            children = new JSONArray(
                    preferences.getString("children", "[]"));

            renderPassengers();
            renderChildren();

            if (savedJourney == null ||
                    savedJourney.isEmpty()) {
                return;
            }

            JSONObject journey =
                    new JSONObject(savedJourney);

            fromStation.setText(
                    journey.optString("from", ""));

            toStation.setText(
                    journey.optString("to", ""));

            selectedDate =
                    journey.optString("date", "");

            journeyDate.setText(
                    selectedDate.isEmpty()
                    ? "SELECT JOURNEY DATE"
                    : "JOURNEY DATE: " + selectedDate);

            trainNumber.setText(
                    journey.optString("trainNumber", ""));

            trainName.setText(
                    journey.optString("trainName", ""));

            boardingStation.setText(
                    journey.optString("boardingStation", ""));

            selectSpinner(travelClass,
                    journey.optString("travelClass", ""));

            selectSpinner(travelQuota,
                    journey.optString("quota", ""));

            selectSpinner(refreshTime,
                    journey.optString("autoRefreshTime", ""));

            noFood.setChecked(
                    journey.optBoolean("noFood", false));

            autoUpgrade.setChecked(
                    journey.optBoolean("autoUpgrade", false));

            confirmBerths.setChecked(
                    journey.optBoolean("confirmBerths", false));

            coachPreferred.setChecked(
                    journey.optBoolean("coachPreferred", false));

            coachId.setText(
                    journey.optString("coachId", ""));

            mobileNumber.setText(
                    journey.optString("mobileNumber", ""));

            selectRadioByText(availabilityMode,
                    journey.optString("availability", ""));

            selectRadioByText(travelInsurance,
                    journey.optString("travelInsurance", ""));

            selectRadioByText(bookingOption,
                    journey.optString("bookingOption", ""));

            selectRadioByText(paymentMethodGroup,
                    journey.optString("paymentMethod", ""));

            selectSpinner(paymentSelectionTime,
                    journey.optString("paymentSelectionTime", ""));

            selectRadioByText(upiModeGroup,
                    journey.optString("upiMode", ""));

            selectSpinner(qrProviderSpinner,
                    journey.optString("qrProvider", ""));

            selectSpinner(upiAppSpinner,
                    journey.optString("upiApp", ""));

            updateUpiVisibility();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Saved data load nahi ho paya",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
