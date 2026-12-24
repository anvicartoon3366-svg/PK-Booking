package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button bookTicket = findViewById(R.id.btnBookTicket);
        Button irctcId = findViewById(R.id.btnAvailability);
        Button passenger = findViewById(R.id.btnPassenger);
        Button bookedTicket = findViewById(R.id.btnPayment);

        TextView profile = findViewById(R.id.btnProfile);
        TextView help = findViewById(R.id.btnHelp);

        // Book Train Ticket
        bookTicket.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    SearchActivity.class
            ));
        });

        // IRCTC ID
        irctcId.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "IRCTC ID section will be added next",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // Passenger Details
        passenger.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    PassengerListActivity.class
            ));
        });

        // Booked Ticket Details
        bookedTicket.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "Booked Ticket Details section will be added next",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // Profile
        profile.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "Profile section will be added next",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // Help & Support
        help.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "Help & Support section will be added next",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }
}

