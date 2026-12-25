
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

        // UPI payment views
        upiModeGroup = findViewById(R.id.upiModeGroup);
        qrOptionsLayout = findViewById(R.id.qrOptionsLayout);
        upiAppOptionsLayout = findViewById(R.id.upiAppOptionsLayout);
        qrProviderSpinner = findViewById(R.id.qrProviderSpinner);
        upiAppSpinner = findViewById(R.id.upiAppSpinner);

        Button swap = findViewById(R.id.btnSwapStations);
        Button addPassenger = findViewById(R.id.addPassengerButton);
        Button addChild = findViewById(R.id.addChildButton);

        if (!checkRequiredViews(
                addPassenger, addChild)) {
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

        // Advanced payment settings open/close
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

        // QR / UPI app dropdown visibility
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
                v -> showChildDialog(-1));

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

        int selectedId = upiModeGroup.getCheckedRadioButtonId();

        boolean qrSelected =
                selectedId == R.id.upiModeQr;

        boolean appSelected =
                selectedId == R.id.upiModeApp;

        qrOptionsLayout.setVisibility(
                qrSelected ? View.VISIBLE : View.GONE);

        upiAppOptionsLayout.setVisibility(
                appSelected ? View.VISIBLE : View.GONE);
    }

    private void setSpinner(Spinner spinner, String[] values) {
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
                        tv.setBackgroundColor(
                                Color.rgb(35, 25, 45));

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
                calendar.setTime(new SimpleDateFormat(
                        "dd-MM-yyyy",
                        Locale.getDefault()).parse(selectedDate));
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
        Object item = spinner.getSelectedItem();
        return item == null ? "" : item.toString();
    }

    private void selectSpinner(Spinner spinner, String value) {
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
    private void showPassengerDialog(int index) {

        boolean isEdit = index >= 0;
        JSONObject old = new JSONObject();

        if (isEdit) {
            old = passengers.optJSONObject(index);
            if (old == null) old = new JSONObject();
        }

        LinearLayout layout = dialogLayout();

        EditText name = input("Passenger Name");
        EditText age = input("Age");
        Spinner gender = dialogSpinner(genders);
        Spinner berth = dialogSpinner(berths);
        Spinner meal = dialogSpinner(meals);

        addField(layout, "Passenger Name", name);
        addField(layout, "Age", age);
        addField(layout, "Gender", gender);
        addField(layout, "Berth Preference", berth);
        addField(layout, "Food Preference", meal);

        name.setText(old.optString("name", ""));
        age.setText(old.optString("age", ""));

        selectSpinner(gender, old.optString("gender", "Male"));
        selectSpinner(berth, old.optString("berth", "No Preference"));
        selectSpinner(meal, old.optString("meal", "No Preference"));

        new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Edit Passenger" : "Add Passenger")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {

                    if (value(name).isEmpty() || value(age).isEmpty()) {
                        Toast.makeText(this,
                                "Name aur age zaroor bharein",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        JSONObject item = new JSONObject();

                        item.put("name", value(name));
                        item.put("age", value(age));
                        item.put("gender", selected(gender));
                        item.put("berth", selected(berth));
                        item.put("meal", selected(meal));

                        if (isEdit) {
                            passengers.put(index, item);
                        } else {
                            passengers.put(item);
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

    private void showChildDialog(int index) {

        boolean isEdit = index >= 0;
        JSONObject old = new JSONObject();

        if (isEdit) {
            old = children.optJSONObject(index);
            if (old == null) old = new JSONObject();
        }

        LinearLayout layout = dialogLayout();

        EditText name = input("Child Name");
        EditText age = input("Child Age");

        addField(layout, "Child Name", name);
        addField(layout, "Age", age);

        name.setText(old.optString("name", ""));
        age.setText(old.optString("age", ""));

        new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Edit Child" : "Add Child")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {

                    if (value(name).isEmpty() || value(age).isEmpty()) {
                        Toast.makeText(this,
                                "Child name aur age zaroor bharein",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        JSONObject item = new JSONObject();

                        item.put("name", value(name));
                        item.put("age", value(age));

                        if (isEdit) {
                            children.put(index, item);
                        } else {
                            children.put(item);
                        }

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

            final int index = i;
            JSONObject item = passengers.optJSONObject(i);

            if (item == null) continue;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(8, 12, 8, 12);

            TextView details = new TextView(this);

            details.setText(
                    item.optString("name") +
                    " | Age: " + item.optString("age") +
                    " | " + item.optString("gender") +
                    " | " + item.optString("berth"));

            details.setTextColor(Color.WHITE);

            details.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1));

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(
                    v -> showPassengerDialog(index));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(
                    v -> deletePassenger(index));

            row.addView(details);
            row.addView(edit);
            row.addView(delete);

            passengerList.addView(row);
        }
    }

    private void renderChildren() {

        childList.removeAllViews();

        for (int i = 0; i < children.length(); i++) {

            final int index = i;
            JSONObject item = children.optJSONObject(i);

            if (item == null) continue;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(8, 12, 8, 12);

            TextView details = new TextView(this);

            details.setText(
                    item.optString("name") +
                    " | Age: " + item.optString("age"));

            details.setTextColor(Color.WHITE);

            details.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1));

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(
                    v -> showChildDialog(index));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(
                    v -> deleteChild(index));

            row.addView(details);
            row.addView(edit);
            row.addView(delete);

            childList.addView(row);
        }
    }

    private void deletePassenger(int index) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Passenger?")
                .setMessage("Kya aap is passenger ko delete karna chahte hain?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    removeJsonItem(passengers, index);
                    renderPassengers();
                    savePassengerData();
                })
                .show();
    }

    private void deleteChild(int index) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Child?")
                .setMessage("Kya aap is child ko delete karna chahte hain?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    removeJsonItem(children, index);
                    renderChildren();
                    savePassengerData();
                })
                .show();
    }

    private void removeJsonItem(JSONArray array, int index) {

        JSONArray updated = new JSONArray();

        for (int i = 0; i < array.length(); i++) {
            if (i != index) {
                updated.put(array.opt(i));
            }
        }

        if (array == passengers) {
            passengers = updated;
        } else if (array == children) {
            children = updated;
        }
    }

    private void savePassengerData() {

        getSharedPreferences("PK_BOOKING", MODE_PRIVATE)
                .edit()
                .putString("passengers", passengers.toString())
                .putString("children", children.toString())
                .apply();
    }

    private String getAvailabilityPreference() {
        return availabilityMode == null
                ? ""
                : getRadioText(availabilityMode);
    }

    private String getRadioText(RadioGroup group) {

        if (group == null ||
                group.getCheckedRadioButtonId() == -1) {
            return "";
        }

        RadioButton selectedRadio = findViewById(
                group.getCheckedRadioButtonId());

        return selectedRadio == null
                ? ""
                : selectedRadio.getText().toString();
    }

    private void selectRadioByText(
            RadioGroup group, String text) {

        if (group == null || text == null) return;

        for (int i = 0; i < group.getChildCount(); i++) {

            View child = group.getChildAt(i);

            if (child instanceof RadioButton) {

                RadioButton radio = (RadioButton) child;

                if (radio.getText().toString()
                        .equalsIgnoreCase(text)) {
                    radio.setChecked(true);
                    return;
                }
            }
        }
    }
    private void saveJourney() {

        if (value(fromStation).isEmpty()
                || value(toStation).isEmpty()
                || selectedDate.isEmpty()) {

            Toast.makeText(this,
                    "From, To aur Journey Date bharein",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (passengers.length() == 0) {
            Toast.makeText(this,
                    "Kam se kam ek passenger add karein",
                    Toast.LENGTH_LONG).show();
            return;
        }

        RadioButton payment = null;

        if (paymentMethodGroup.getCheckedRadioButtonId() != -1) {
            payment = findViewById(
                    paymentMethodGroup.getCheckedRadioButtonId());
        }

        String paymentText = payment == null
                ? ""
                : payment.getText().toString();

        try {
            JSONObject journey = new JSONObject();

            journey.put("from", value(fromStation));
            journey.put("to", value(toStation));
            journey.put("trainNumber", value(trainNumber));
            journey.put("trainName", value(trainName));
            journey.put("boardingStation", value(boardingStation));

            journey.put("date", selectedDate);
            journey.put("travelClass", selected(travelClass));
            journey.put("quota", selected(travelQuota));
            journey.put("autoRefreshTime", selected(refreshTime));

            journey.put("availability", getAvailabilityPreference());

            journey.put("noFood", noFood.isChecked());
            journey.put("autoUpgrade", autoUpgrade.isChecked());
            journey.put("confirmedBerths", confirmBerths.isChecked());

            journey.put("insurance", getRadioText(travelInsurance));
            journey.put("bookingOption", getRadioText(bookingOption));

            journey.put("coachPreferred", coachPreferred.isChecked());
            journey.put("coachId", value(coachId));
            journey.put("mobileNumber", value(mobileNumber));

            journey.put("paymentMethod", paymentText);
            journey.put("paymentSelectionTime",
                    selected(paymentSelectionTime));

            // Save selected UPI preference
            int upiId = upiModeGroup.getCheckedRadioButtonId();

            String upiMode = "";

            if (upiId == R.id.upiModeQr) {
                upiMode = "Pay using QR";
            } else if (upiId == R.id.upiModeApp) {
                upiMode = "Pay using UPI app";
            }

            journey.put("upiMode", upiMode);
            journey.put("qrProvider", selected(qrProviderSpinner));
            journey.put("upiApp", selected(upiAppSpinner));

            SharedPreferences.Editor editor =
                    getSharedPreferences("PK_BOOKING", MODE_PRIVATE)
                            .edit();

            editor.putString("last_journey", journey.toString());
            editor.putString("passengers", passengers.toString());
            editor.putString("children", children.toString());

            editor.apply();

            status.setText(
                    "Journey Saved Successfully. Booking IRCTC par manually karein.");

            Toast.makeText(this,
                    "Journey Saved Successfully",
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Save Error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void loadLastJourney() {

        SharedPreferences prefs =
                getSharedPreferences("PK_BOOKING", MODE_PRIVATE);

        try {
            passengers = new JSONArray(
                    prefs.getString("passengers", "[]"));

            children = new JSONArray(
                    prefs.getString("children", "[]"));

            renderPassengers();
            renderChildren();

            String saved =
                    prefs.getString("last_journey", "");

            if (saved.isEmpty()) return;

            JSONObject journey = new JSONObject(saved);

            fromStation.setText(
                    journey.optString("from", ""));

            toStation.setText(
                    journey.optString("to", ""));

            trainNumber.setText(
                    journey.optString("trainNumber", ""));

            trainName.setText(
                    journey.optString("trainName", ""));

            boardingStation.setText(
                    journey.optString("boardingStation", ""));

            selectedDate = journey.optString("date", "");

            journeyDate.setText(
                    selectedDate.isEmpty()
                            ? "SELECT JOURNEY DATE"
                            : "JOURNEY DATE: " + selectedDate);

            selectSpinner(travelClass,
                    journey.optString("travelClass", ""));

            selectSpinner(travelQuota,
                    journey.optString("quota", ""));

            selectSpinner(refreshTime,
                    journey.optString("autoRefreshTime", ""));

            selectRadioByText(availabilityMode,
                    journey.optString("availability", ""));

            noFood.setChecked(
                    journey.optBoolean("noFood"));

            autoUpgrade.setChecked(
                    journey.optBoolean("autoUpgrade"));

            confirmBerths.setChecked(
                    journey.optBoolean("confirmedBerths"));

            selectRadioByText(travelInsurance,
                    journey.optString("insurance", ""));

            selectRadioByText(bookingOption,
                    journey.optString("bookingOption", ""));

            coachPreferred.setChecked(
                    journey.optBoolean("coachPreferred"));

            coachId.setText(
                    journey.optString("coachId", ""));

            mobileNumber.setText(
                    journey.optString("mobileNumber", ""));

            selectRadioByText(paymentMethodGroup,
                    journey.optString("paymentMethod", ""));

            selectSpinner(paymentSelectionTime,
                    journey.optString("paymentSelectionTime", "No delay"));

            // Restore UPI selection and dropdowns
            String savedUpiMode =
                    journey.optString("upiMode", "");

            if ("Pay using QR".equals(savedUpiMode)) {
                upiModeGroup.check(R.id.upiModeQr);
            } else if ("Pay using UPI app".equals(savedUpiMode)) {
                upiModeGroup.check(R.id.upiModeApp);
            } else {
                upiModeGroup.clearCheck();
            }

            selectSpinner(qrProviderSpinner,
                    journey.optString("qrProvider", "Phone QR"));

            selectSpinner(upiAppSpinner,
                    journey.optString("upiApp", "PhonePe UPI"));

            updateUpiVisibility();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Saved journey load nahi hua: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

}
