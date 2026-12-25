
package com.pk.booking;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class IrctcAccountStore {

    private static final String PREFS =
            "PK_IRCTC_ACCOUNTS";

    private static final String KEY_ALIAS =
            "PK_BOOKING_IRCTC_KEY";

    private static final String DATA_KEY =
            "accounts";

    private static final String TRANSFORMATION =
            "AES/GCM/NoPadding";

    private final SharedPreferences prefs;

    public IrctcAccountStore(Context context) {

        prefs = context.getApplicationContext()
                .getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                );
    }

    // Android Keystore AES key
    private SecretKey getSecretKey() throws Exception {

        KeyStore keyStore =
                KeyStore.getInstance("AndroidKeyStore");

        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {

            KeyStore.Entry entry =
                    keyStore.getEntry(KEY_ALIAS, null);

            if (!(entry instanceof KeyStore.SecretKeyEntry)) {
                throw new IllegalStateException(
                        "Invalid secure key entry."
                );
            }

            return ((KeyStore.SecretKeyEntry) entry)
                    .getSecretKey();
        }

        KeyGenerator generator =
                KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES,
                        "AndroidKeyStore"
                );

        generator.init(
                new KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT |
                                KeyProperties.PURPOSE_DECRYPT
                )
                        .setBlockModes(
                                KeyProperties.BLOCK_MODE_GCM
                        )
                        .setEncryptionPaddings(
                                KeyProperties.ENCRYPTION_PADDING_NONE
                        )
                        .setRandomizedEncryptionRequired(true)
                        .build()
        );

        return generator.generateKey();
    }

    // Encrypt password
    private JSONObject encryptPassword(
            String password
    ) throws Exception {

        Cipher cipher =
                Cipher.getInstance(TRANSFORMATION);

        cipher.init(
                Cipher.ENCRYPT_MODE,
                getSecretKey()
        );

        byte[] encrypted =
                cipher.doFinal(
                        password.getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        JSONObject result = new JSONObject();

        result.put(
                "iv",
                Base64.encodeToString(
                        cipher.getIV(),
                        Base64.NO_WRAP
                )
        );

        result.put(
                "data",
                Base64.encodeToString(
                        encrypted,
                        Base64.NO_WRAP
                )
        );

        return result;
    }

    // Decrypt password only when required
    private String decryptPassword(
            JSONObject encrypted
    ) throws Exception {

        byte[] iv =
                Base64.decode(
                        encrypted.getString("iv"),
                        Base64.NO_WRAP
                );

        byte[] data =
                Base64.decode(
                        encrypted.getString("data"),
                        Base64.NO_WRAP
                );

        if (iv.length != 12) {
            throw new IllegalArgumentException(
                    "Invalid encryption data."
            );
        }

        Cipher cipher =
                Cipher.getInstance(TRANSFORMATION);

        cipher.init(
                Cipher.DECRYPT_MODE,
                getSecretKey(),
                new GCMParameterSpec(128, iv)
        );

        byte[] decrypted =
                cipher.doFinal(data);

        return new String(
                decrypted,
                StandardCharsets.UTF_8
        );
    }

    // Read saved account list
    private JSONArray readAccounts() {

        try {

            String json =
                    prefs.getString(DATA_KEY, "[]");

            return new JSONArray(
                    json == null ? "[]" : json
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Saved account data could not be read.",
                    e
            );
        }
    }

    // Save account list
    private void writeAccounts(
            JSONArray accounts
    ) {

        boolean saved =
                prefs.edit()
                        .putString(
                                DATA_KEY,
                                accounts.toString()
                        )
                        .commit();

        if (!saved) {

            throw new IllegalStateException(
                    "Account data could not be saved."
            );
        }
    }

    // Validate account fields
    private void validateFields(
            String accountName,
            String userId,
            String password
    ) {

        if (accountName == null ||
                accountName.trim().isEmpty() ||
                userId == null ||
                userId.trim().isEmpty() ||
                password == null ||
                password.isEmpty()) {

            throw new IllegalArgumentException(
                    "All account fields are required."
            );
        }
    }

    // Save new IRCTC account
    public synchronized void saveAccount(
            String accountName,
            String userId,
            String password
    ) throws Exception {

        validateFields(
                accountName,
                userId,
                password
        );

        JSONArray accounts = readAccounts();

        JSONObject account = new JSONObject();

        account.put(
                "accountName",
                accountName.trim()
        );

        account.put(
                "userId",
                userId.trim()
        );

        account.put(
                "encryptedPassword",
                encryptPassword(password)
        );

        accounts.put(account);

        writeAccounts(accounts);
    }

    // Update existing IRCTC account
    public synchronized void updateAccount(
            int index,
            String accountName,
            String userId,
            String password
    ) throws Exception {

        validateFields(
                accountName,
                userId,
                password
        );

        JSONArray accounts = readAccounts();

        if (index < 0 ||
                index >= accounts.length()) {

            throw new IndexOutOfBoundsException(
                    "Account not found."
            );
        }

        JSONObject account =
                accounts.getJSONObject(index);

        account.put(
                "accountName",
                accountName.trim()
        );

        account.put(
                "userId",
                userId.trim()
        );

        account.put(
                "encryptedPassword",
                encryptPassword(password)
        );

        accounts.put(index, account);

        writeAccounts(accounts);
    }

    // Get all saved accounts
    public synchronized List<JSONObject> getAccounts() {

        List<JSONObject> result =
                new ArrayList<>();

        JSONArray accounts = readAccounts();

        for (int i = 0; i < accounts.length(); i++) {

            JSONObject account =
                    accounts.optJSONObject(i);

            if (account != null) {
                result.add(account);
            }
        }

        return result;
    }

    // Get decrypted password for authorized app use
    public synchronized String getPassword(
            int index
    ) throws Exception {

        JSONArray accounts = readAccounts();

        if (index < 0 ||
                index >= accounts.length()) {

            throw new IndexOutOfBoundsException(
                    "Account not found."
            );
        }

        JSONObject account =
                accounts.getJSONObject(index);

        JSONObject encrypted =
                account.optJSONObject(
                        "encryptedPassword"
                );

        if (encrypted == null) {

            throw new IllegalStateException(
                    "Encrypted password not found."
            );
        }

        return decryptPassword(encrypted);
    }

    // Delete account
    public synchronized void deleteAccount(
            int index
    ) {

        JSONArray oldAccounts = readAccounts();

        if (index < 0 ||
                index >= oldAccounts.length()) {

            throw new IndexOutOfBoundsException(
                    "Account not found."
            );
        }

        JSONArray newAccounts =
                new JSONArray();

        for (int i = 0;
             i < oldAccounts.length();
             i++) {

            if (i != index) {

                JSONObject account =
                        oldAccounts.optJSONObject(i);

                if (account != null) {
                    newAccounts.put(account);
                }
            }
        }

        writeAccounts(newAccounts);
    }
}
