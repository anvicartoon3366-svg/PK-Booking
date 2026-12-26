package com.pk.booking;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private boolean isProcessing = false;

    private ProgressDialog processingDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        Button bookTicket =
                findViewById(R.id.btnBookTicket);

        Button irctcId =
                findViewById(R.id.btnAvailability);

        Button passenger =
                findViewById(R.id.btnPassenger);

        Button bookedTicket =
                findViewById(R.id.btnPayment);

        TextView profile =
                findViewById(R.id.btnProfile);

        TextView help =
                findViewById(R.id.btnHelp);

        bookTicket.setOnClickListener(v ->
                openWithProcessing(SearchActivity.class));

        irctcId.setOnClickListener(v ->
                openWithProcessing(IrctcIdActivity.class));

        passenger.setOnClickListener(v ->
                openWithProcessing(PassengerListActivity.class));

        bookedTicket.setOnClickListener(v ->
                openWithProcessing(BookedTicketActivity.class));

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

    private void openWithProcessing(Class<?> targetActivity) {

        if (isProcessing) {
            return;
        }

        isProcessing = true;

        processingDialog = new ProgressDialog(this);

        processingDialog.setMessage(
                "Please wait... Processing"
        );

        processingDialog.setCancelable(false);
        processingDialog.setIndeterminate(true);
        processingDialog.show();

        handler.postDelayed(() -> {

            if (isFinishing() || isDestroyed()) {

                dismissProcessing();
                isProcessing = false;
                return;
            }

            dismissProcessing();

            isProcessing = false;

            Intent intent = new Intent(
                    MainActivity.this,
                    targetActivity
            );

            startActivity(intent);

        }, 2500);
    }

    private void dismissProcessing() {

        if (processingDialog != null &&
                processingDialog.isShowing()) {

            processingDialog.dismiss();
        }
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        dismissProcessing();

        super.onDestroy();
    }
}

