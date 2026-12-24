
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

        bookTicket.setOnClickListener(v ->
                startActivity(new Intent(
                        this, SearchActivity.class
                )));

        irctcId.setOnClickListener(v ->
                startActivity(new Intent(
                        this, IrctcIdActivity.class
                )));

        passenger.setOnClickListener(v ->
                startActivity(new Intent(
                        this, PassengerListActivity.class
                )));

        bookedTicket.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Booked Ticket Details coming soon",
                        Toast.LENGTH_SHORT
                ).show());

        profile.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Profile coming soon",
                        Toast.LENGTH_SHORT
                ).show());

        help.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Help & Support coming soon",
                        Toast.LENGTH_SHORT
                ).show());
    }
}
