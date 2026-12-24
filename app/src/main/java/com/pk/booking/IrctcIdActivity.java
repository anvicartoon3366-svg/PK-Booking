
package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

public class IrctcIdActivity extends Activity {

    private LinearLayout accountList;
    private IrctcAccountStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_irctc_id);

        accountList = findViewById(R.id.accountList);
        Button addButton = findViewById(R.id.btnAddAccount);

        store = new IrctcAccountStore(this);

        addButton.setOnClickListener(v -> {
            startActivity(new Intent(
                    this,
                    AddIrctcAccountActivity.class
            ));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAccounts();
    }

    private void loadAccounts() {
        accountList.removeAllViews();

        List<JSONObject> accounts = store.getAccounts();

        if (accounts.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No IRCTC account added yet.");
            empty.setTextSize(16);
            empty.setPadding(20, 25, 20, 25);
            empty.setGravity(View.TEXT_ALIGNMENT_CENTER);
            accountList.addView(empty);
            return;
        }

        for (int i = 0; i < accounts.size(); i++) {
            JSONObject account = accounts.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(18, 18, 18, 18);
            card.setBackgroundColor(0xFFE4EFF8);

            TextView details = new TextView(this);
            details.setText(
                    "Account: " +
                    account.optString("accountName") +
                    "\nIRCTC ID: " +
                    account.optString("userId") +
                    "\nPassword: ••••••••"
            );
            details.setTextSize(16);
            details.setTextColor(0xFF092F4F);

            Button delete = new Button(this);
            delete.setText("DELETE ACCOUNT");

            final int index = i;

            delete.setOnClickListener(v -> {
                store.deleteAccount(index);
                Toast.makeText(
                        this,
                        "Account deleted",
                        Toast.LENGTH_SHORT
                ).show();
                loadAccounts();
            });

            card.addView(details);
            card.addView(delete);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
            params.setMargins(0, 0, 0, 16);

            accountList.addView(card, params);
        }
    }
}
