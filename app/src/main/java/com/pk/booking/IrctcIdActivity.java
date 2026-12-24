
package com.pk.booking;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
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
            empty.setTextSize(18);
            empty.setTextColor(0xFF718096);
            empty.setPadding(20, 25, 20, 25);
            empty.setGravity(Gravity.CENTER);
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
            details.setPadding(5, 5, 5, 12);

            final int index = i;

            Button edit = new Button(this);
            edit.setText("EDIT ACCOUNT");

            edit.setOnClickListener(v -> {
                Intent intent = new Intent(
                        this,
                        AddIrctcAccountActivity.class
                );

                intent.putExtra("edit_index", index);
                startActivity(intent);
            });

            Button delete = new Button(this);
            delete.setText("DELETE ACCOUNT");

            delete.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Delete IRCTC Account?")
                        .setMessage(
                                "Are you sure you want to delete this account?"
                        )
                        .setPositiveButton("YES", (dialog, which) -> {
                            try {
                                store.deleteAccount(index);

                                Toast.makeText(
                                        this,
                                        "Account deleted",
                                        Toast.LENGTH_SHORT
                                ).show();

                                loadAccounts();

                            } catch (Exception e) {
                                Toast.makeText(
                                        this,
                                        "Could not delete account",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        })
                        .setNegativeButton("NO", (dialog, which) ->
                                dialog.dismiss()
                        )
                        .show();
            });

            card.addView(details);
            card.addView(edit);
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
