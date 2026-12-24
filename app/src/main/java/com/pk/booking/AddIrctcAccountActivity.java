
package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

public class AddIrctcAccountActivity extends Activity {

    private EditText accountName;
    private EditText userId;
    private EditText password;

    private Button saveButton;

    private IrctcAccountStore accountStore;

    private int editIndex = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_irctc_account);

        accountName = findViewById(R.id.etAccountName);
        userId = findViewById(R.id.etIrctcUserId);
        password = findViewById(R.id.etIrctcPassword);

        saveButton = findViewById(R.id.btnSaveIrctcAccount);

        accountStore = new IrctcAccountStore(this);

        editIndex = getIntent().getIntExtra("edit_index", -1);

        if (editIndex >= 0) {
            loadAccountForEdit();
            saveButton.setText("SAVE CHANGES");
        } else {
            saveButton.setText("SAVE IRCTC ACCOUNT");
        }

        saveButton.setOnClickListener(v -> saveAccount());
    }

    private void loadAccountForEdit() {
        try {
            List<JSONObject> accounts = accountStore.getAccounts();

            if (editIndex >= accounts.size()) {
                Toast.makeText(
                        this,
                        "Account not found",
                        Toast.LENGTH_SHORT
                ).show();
                finish();
                return;
            }

            JSONObject account = accounts.get(editIndex);

            accountName.setText(
                    account.optString("accountName")
            );

            userId.setText(
                    account.optString("userId")
            );

            password.setHint(
                    "Leave blank to keep current password"
            );

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Could not load account",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
        }
    }

    private void saveAccount() {

        String name = accountName.getText().toString().trim();
        String id = userId.getText().toString().trim();
        String pass = password.getText().toString();

        if (name.isEmpty() || id.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please fill Account Name and IRCTC ID",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (editIndex < 0 && pass.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please enter password",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {

            if (editIndex >= 0) {

                if (pass.isEmpty()) {
                    String oldPassword =
                            accountStore.getPassword(editIndex);

                    accountStore.updateAccount(
                            editIndex,
                            name,
                            id,
                            oldPassword
                    );

                } else {
                    accountStore.updateAccount(
                            editIndex,
                            name,
                            id,
                            pass
                    );
                }

                Toast.makeText(
                        this,
                        "IRCTC Account updated securely",
                        Toast.LENGTH_LONG
                ).show();

            } else {

                accountStore.saveAccount(name, id, pass);

                Toast.makeText(
                        this,
                        "IRCTC Account saved securely",
                        Toast.LENGTH_LONG
                ).show();
            }

            password.setText("");
            finish();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Could not save account. Please try again.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
