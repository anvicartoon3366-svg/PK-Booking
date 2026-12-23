package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button bookTicket = findViewById(R.id.btnBookTicket);
        Button availability = findViewById(R.id.btnAvailability);
        Button passenger = findViewById(R.id.btnPassenger);
        Button payment = findViewById(R.id.btnPayment);

        bookTicket.setOnClickListener(v ->
                startActivity(new Intent(this, SearchActivity.class)));

        availability.setOnClickListener(v ->
                startActivity(new Intent(this, SearchActivity.class)));

        passenger.setOnClickListener(v ->
                startActivity(new Intent(this, PassengerListActivity.class)));

        payment.setOnClickListener(v ->
                startActivity(new Intent(this, PaymentActivity.class)));
    }
}
