package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button bookTicket = findViewById(R.id.btnBookTicket);
        Button availability = findViewById(R.id.btnAvailability);
        Button passenger = findViewById(R.id.btnPassenger);
        Button payment = findViewById(R.id.btnPayment);

        bookTicket.setOnClickListener(v -> openIRCTC());

        availability.setOnClickListener(v ->
                openIRCTC());

        passenger.setOnClickListener(v ->
                Toast.makeText(this,
                        "Passenger Details feature coming soon",
                        Toast.LENGTH_SHORT).show());

        payment.setOnClickListener(v ->
                Toast.makeText(this,
                        "PhonePe QR and Paytm QR options coming soon",
                        Toast.LENGTH_SHORT).show());
    }

    private void openIRCTC() {
        Intent intent = new Intent(this, WebViewActivity.class);
        startActivity(intent);
    }
}

