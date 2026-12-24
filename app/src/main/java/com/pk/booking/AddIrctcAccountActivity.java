
package com.pk.booking;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class AddIrctcAccountActivity extends Activity {

    private EditText accountName;
    private EditText userId;
    private EditText password;
    private IrctcAccountStore accountStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_irctc_account);

        accountName = findViewById(R.id.etAccountName);
        userId = findViewById(R.id.etIrctcUserId);
        password = findViewById(R.id.etIrctcPassword);

        Button saveButton =
                findViewById(R.id.btnSaveIrctcAccount);

        accountStore = new IrctcAccountStore(this);

        saveButton.setOnClickListener(v -> saveAccount());
    }

    private void saveAccount() {

        String name = accountName.getText().toString().trim();
        String id = userId.getText().toString().trim();
        String pass = password.getText().toString();

        if (name.isEmpty() || id.isEmpty() || pass.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please fill all fields",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {
            accountStore.saveAccount(name, id, pass);

            password.setText("");

            Toast.makeText(
                    this,
                    "IRCTC Account saved securely",
                    Toast.LENGTH_LONG
            ).show();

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
