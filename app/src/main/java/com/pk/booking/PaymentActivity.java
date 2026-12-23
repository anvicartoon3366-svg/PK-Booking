
package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.widget.Button;
import android.widget.Toast;

public class PaymentActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        Button phonePe = findViewById(R.id.btnPhonePe);
        Button paytm = findViewById(R.id.btnPaytm);

        phonePe.setOnClickListener(v ->
                openPaymentApp("com.phonepe.app", "PhonePe"));

        paytm.setOnClickListener(v ->
                openPaymentApp("net.one97.paytm", "Paytm"));
    }

    private void openPaymentApp(String packageName, String appName) {

        PackageManager pm = getPackageManager();
        Intent launchIntent = pm.getLaunchIntentForPackage(packageName);

        if (launchIntent != null) {
            try {
                startActivity(launchIntent);
            } catch (Exception e) {
                Toast.makeText(this,
                        appName + " open nahi ho paya",
                        Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this,
                    appName + " app phone mein install nahi hai",
                    Toast.LENGTH_LONG).show();
        }
    }
}
