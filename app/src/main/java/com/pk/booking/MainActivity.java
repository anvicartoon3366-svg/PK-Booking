
package com.pk.booking;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private final Handler handler = new Handler();
    private boolean isProcessing = false;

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
                openWithProcessing(SearchActivity.class));

        irctcId.setOnClickListener(v ->
                openWithProcessing(IrctcIdActivity.class));

        passenger.setOnClickListener(v ->
                openWithProcessing(PassengerListActivity.class));

        bookedTicket.setOnClickListener(v ->
                Toast.makeText(this,
                        "Booked Ticket Details coming soon",
                        Toast.LENGTH_SHORT).show());

        profile.setOnClickListener(v ->
                Toast.makeText(this,
                        "Profile coming soon",
                        Toast.LENGTH_SHORT).show());

        help.setOnClickListener(v ->
                Toast.makeText(this,
                        "Help & Support coming soon",
                        Toast.LENGTH_SHORT).show());
    }

    private void openWithProcessing(Class<?> targetActivity) {

        if (isProcessing) return;

        isProcessing = true;

        ProgressDialog dialog = new ProgressDialog(this);
        dialog.setMessage("Please wait... Processing");
        dialog.setCancelable(false);
        dialog.setIndeterminate(true);
        dialog.show();

        handler.postDelayed(() -> {

            if (isFinishing() || isDestroyed()) {
                dialog.dismiss();
                isProcessing = false;
                return;
            }

            dialog.dismiss();
            isProcessing = false;

            startActivity(new Intent(
                    MainActivity.this,
                    targetActivity
            ));

        }, 700);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
