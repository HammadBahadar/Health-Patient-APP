package com.example.healthpatient;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

public class LoginActivity extends BaseActivity {
    private DbHelper db;
    private EditText usernameField, passwordField;

    @Override
    protected boolean showsActionBar() {
        return false; // the login screen has its own big banner
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);
        db = DbHelper.getInstance(this);

        usernameField = findViewById(R.id.loginUsername);
        passwordField = findViewById(R.id.loginPassword);

        findViewById(R.id.loginButton).setOnClickListener(v -> attemptLogin());

        // "Done" on the keyboard logs in.
        passwordField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        // Only patients sign up. Doctors and admins are added by an admin.
        findViewById(R.id.signUpPatient).setOnClickListener(v ->
                startActivity(new Intent(this, SignUpActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        passwordField.setText("");
    }

    private void attemptLogin() {
        String username = FormUtils.text(usernameField);
        String password = passwordField.getText().toString();

        if (FormUtils.anyEmpty(usernameField, passwordField)) {
            return;
        }

        boolean loggedIn =
                tryLogin("patient", "patient_id", "patient_name", Session.ROLE_PATIENT,
                        PatientHomeActivity.class, username, password)
                || tryLogin("doctor", "doctor_id", "doctor_name", Session.ROLE_DOCTOR,
                        DoctorHomeActivity.class, username, password)
                || tryLogin("admin", "admin_id", "admin_name", Session.ROLE_ADMIN,
                        AdminHomeActivity.class, username, password);

        if (!loggedIn) {
            passwordField.setText("");
            FormUtils.setError(passwordField, "Incorrect username or password");
        }
    }

    private boolean tryLogin(String table, String idColumn, String nameColumn, String role,
                             Class<?> homeScreen, String username, String password) {
        long matchedId = -1;
        String storedPassword = null;

        try (Cursor cursor = db.query("SELECT " + idColumn + ", password FROM " + table
                + " WHERE " + nameColumn + " = ?", username)) {
            while (cursor.moveToNext()) {
                String stored = cursor.getString(1);
                if (PasswordUtils.matches(password, stored)) {
                    matchedId = cursor.getLong(0);
                    storedPassword = stored;
                    break;
                }
            }
        }
        if (matchedId == -1) {
            return false;
        }

        // Upgrade old plain-text passwords to a hash.
        if (!PasswordUtils.isHashed(storedPassword)) {
            ContentValues cv = new ContentValues();
            cv.put("password", PasswordUtils.hash(password));
            db.getWritableDatabase().update(table, cv, idColumn + " = ?",
                    new String[]{String.valueOf(matchedId)});
        }

        Session.start(this, role, matchedId, username);
        FormUtils.setError(passwordField, null);
        startActivity(new Intent(this, homeScreen));
        return true;
    }
}
