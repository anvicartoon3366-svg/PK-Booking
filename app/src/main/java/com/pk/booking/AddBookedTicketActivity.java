
package com.pk.booking;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.content.Intent;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class AddBookedTicketActivity extends Activity {

    private EditText pnrInput;
    private EditText trainNumberInput;
    private EditText trainNameInput;
    private EditText dateInput;
    private EditText fromInput;
    private EditText toInput;
    private EditText passengerInput;
    private CheckBox confirmation;
    private String pdfUri;

    private BookedTicketStore ticketStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ticketStore = new BookedTicketStore(this);

        pdfUri = getIntent().getStringExtra("pdf_uri");

        if (pdfUri == null || pdfUri.trim().isEmpty()) {
            Toast.makeText(this,
                    "Ticket PDF not selected",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        createScreen();
    }

    private void createScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        root.setBackgroundColor(0xFF101522);

        TextView heading = new TextView(this);
        heading.setText("SAVE BOOKED TICKET");
        heading.setTextSize(22);
        heading.setTextColor(0xFFFFFFFF);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(5, 15, 5, 20);
        root.addView(heading);

        pnrInput = addField(root, "PNR Number", "10 digit PNR");
        pnrInput.setInputType(2);

        trainNumberInput =
                addField(root, "Train Number", "Train number");

        trainNameInput =
                addField(root, "Train Name", "Train name");

        dateInput =
                addField(root, "Journey Date", "DD-MM-YYYY");

        fromInput =
                addField(root, "From Station", "From");

        toInput =
                addField(root, "To Station", "To");

        passengerInput =
                addField(root, "Passenger / Seat Details",
                        "Name, age, coach and berth details");

        confirmation = new CheckBox(this);
        confirmation.setText(
                "I confirm this is my official IRCTC PDF " +
                "for a successfully booked ticket."
        );
        confirmation.setTextColor(0xFFFFFFFF);
        confirmation.setPadding(0, 15, 0, 15);
        root.addView(confirmation);

        TextView note = new TextView(this);
        note.setText(
                "Only confirmed successful bookings should be saved. " +
                "Please verify all details from the original IRCTC PDF."
        );
        note.setTextColor(0xFFB9C6DC);
        note.setTextSize(13);
        note.setPadding(0, 8, 0, 15);
        root.addView(note);

        Button saveButton = new Button(this);
        saveButton.setText("SAVE TICKET DETAILS");
        saveButton.setOnClickListener(v -> saveTicket());
        root.addView(saveButton);

        setContentView(root);
    }

    private EditText addField(
            LinearLayout root,
            String label,
            String hint) {

        TextView title = new TextView(this);
        title.setText(label);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(14);
        title.setPadding(0, 10, 0, 5);
        root.addView(title);

        EditText input = new EditText(this);
        input.setHint(hint);
        input.setSingleLine(false);
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFF9AA8BD);
        input.setPadding(12, 8, 12, 8);
        input.setBackgroundColor(0xFF263449);
        root.addView(input);

        return input;
    }

    private void saveTicket() {

        String pnr = pnrInput.getText().toString().trim();

        if (pnr.length() != 10) {
            pnrInput.setError("Enter valid 10 digit PNR");
            return;
        }

        if (!pnr.matches("[0-9]{10}")) {
            pnrInput.setError("PNR must contain 10 digits");
            return;
        }

        if (!confirmation.isChecked()) {
            Toast.makeText(this,
                    "Please confirm successful IRCTC booking",
                    Toast.LENGTH_LONG).show();
            return;
        }

        boolean saved = ticketStore.saveTicket(
                pnr,
                trainNumberInput.getText().toString(),
                trainNameInput.getText().toString(),
                dateInput.getText().toString(),
                fromInput.getText().toString(),
                toInput.getText().toString(),
                passengerInput.getText().toString(),
                pdfUri
        );

        if (saved) {
            Toast.makeText(this,
                    "Ticket details saved successfully",
                    Toast.LENGTH_LONG).show();

            finish();
        } else {
            Toast.makeText(this,
                    "Ticket could not be saved",
                    Toast.LENGTH_LONG).show();
        }
    }
}
