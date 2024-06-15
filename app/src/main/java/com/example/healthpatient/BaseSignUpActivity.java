package com.example.healthpatient;

import android.content.ContentValues;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

/** Shared sign-up form for patients and new admins. */
public abstract class BaseSignUpActivity extends BaseActivity {
    private DbHelper db;
    private EditText usernameField, emailField, passwordField, confirmField;

    /** Table to insert into, e.g. "patient". */
    protected abstract String table();

    /** Column that holds the username, e.g. "patient_name". */
    protected abstract String nameColumn();

    protected abstract String heading();

    protected abstract String subheading();

    /** Null if allowed, otherwise the reason it isn't. */
    protected String signUpBlockedReason(DbHelper db) {
        return null;
    }

    /** Message after the account is created. */
    protected String successMessage(String username) {
        return "Account created. Sign in as " + username + " to continue.";
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = DbHelper.getInstance(this);

        String blocked = signUpBlockedReason(db);
        if (blocked != null) {
            FormUtils.toast(this, blocked);
            finish();
            return;
        }
        setContentView(R.layout.sign_up);

        ((TextView) findViewById(R.id.registrationName)).setText(heading());
        ((TextView) findViewById(R.id.registrationSubtitle)).setText(subheading());

        usernameField = findViewById(R.id.registerUsername);
        emailField = findViewById(R.id.registerEmail);
        passwordField = findViewById(R.id.registerPassword);
        confirmField = findViewById(R.id.registerConfirmationPassword);

        findViewById(R.id.registerButton).setOnClickListener(v -> register());
        // Login is underneath, so just close.
        findViewById(R.id.alreadyRegister).setOnClickListener(v -> finish());
    }

    private void register() {
        if (FormUtils.anyEmpty(usernameField, emailField, passwordField, confirmField)) {
            return;
        }

        String username = FormUtils.text(usernameField);
        String email = FormUtils.text(emailField);
        String password = passwordField.getText().toString();
        String confirm = confirmField.getText().toString();

        if (!FormUtils.isValidEmail(email)) {
            FormUtils.setError(emailField, "Enter a valid email address");
            return;
        }
        String problem = PasswordUtils.strengthProblem(password);
        if (problem != null) {
            FormUtils.setError(passwordField, problem);
            return;
        }
        if (!password.equals(confirm)) {
            FormUtils.setError(confirmField, "Passwords don't match");
            return;
        }
        // Check again right before saving.
        String blocked = signUpBlockedReason(db);
        if (blocked != null) {
            FormUtils.toast(this, blocked);
            finish();
            return;
        }
        if (db.isUsernameTaken(username, null, -1)) {
            FormUtils.setError(usernameField, "This username is already taken");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put(nameColumn(), username);
        cv.put("email", email);
        cv.put("password", PasswordUtils.hash(password));

        if (db.getWritableDatabase().insert(table(), null, cv) == -1) {
            FormUtils.toast(this, "Couldn't create the account. Please try again.");
            return;
        }
        FormUtils.toast(this, successMessage(username));
        finish();
    }
}
