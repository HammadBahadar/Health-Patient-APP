package com.example.healthpatient;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

/** Admin resets a patient's or another admin's password. */
public class ResetPasswordActivity extends BaseActivity {
    static final String ACCOUNT_PATIENT = "patient";
    static final String ACCOUNT_ADMIN = "admin";

    private static final String EXTRA_ACCOUNT = "account";
    private static final String EXTRA_ID = "id";

    private DbHelper db;
    private EditText newField, confirmField;
    private String table, idColumn, accountName;
    private long accountId;

    /** Opens this screen for a patient or admin. */
    static Intent intent(Context context, String account, long id) {
        Intent intent = new Intent(context, ResetPasswordActivity.class);
        intent.putExtra(EXTRA_ACCOUNT, account);
        intent.putExtra(EXTRA_ID, id);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        db = DbHelper.getInstance(this);

        String account = getIntent().getStringExtra(EXTRA_ACCOUNT);
        accountId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (ACCOUNT_PATIENT.equals(account)) {
            table = "patient";
            idColumn = "patient_id";
        } else if (ACCOUNT_ADMIN.equals(account)) {
            table = "admin";
            idColumn = "admin_id";
        } else {
            FormUtils.toast(this, "Something went wrong opening that account.");
            finish();
            return;
        }

        if (ACCOUNT_ADMIN.equals(account) && accountId == Session.userId(this)) {
            FormUtils.toast(this, "For your own password, use Change password in the ⋮ menu.");
            finish();
            return;
        }

        String nameColumn = ACCOUNT_PATIENT.equals(account) ? "patient_name" : "admin_name";
        try (Cursor c = db.query("SELECT " + nameColumn + " FROM " + table
                + " WHERE " + idColumn + " = ?", accountId)) {
            if (!c.moveToFirst()) {
                FormUtils.toast(this, "Couldn't find that account - it may have been removed.");
                finish();
                return;
            }
            accountName = c.getString(0);
        }

        setContentView(R.layout.reset_password);
        ((TextView) findViewById(R.id.resetTitle)).setText("Reset password for " + accountName);
        ((TextView) findViewById(R.id.resetSubtitle)).setText(
                "Pick a new password and let " + accountName + " know what it is. "
                        + "They can change it themselves once they're logged in.");

        newField = findViewById(R.id.resetNewPassword);
        confirmField = findViewById(R.id.resetConfirmPassword);

        findViewById(R.id.resetButton).setOnClickListener(v -> reset());
        confirmField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                reset();
                return true;
            }
            return false;
        });
    }

    private void reset() {
        if (FormUtils.anyEmpty(newField, confirmField)) {
            return;
        }
        String fresh = newField.getText().toString();
        String problem = PasswordUtils.strengthProblem(fresh);
        if (problem != null) {
            FormUtils.setError(newField, problem);
            return;
        }
        if (!fresh.equals(confirmField.getText().toString())) {
            FormUtils.setError(confirmField, "Passwords don't match");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("password", PasswordUtils.hash(fresh));
        int updated = db.getWritableDatabase().update(table, cv, idColumn + " = ?",
                new String[]{String.valueOf(accountId)});
        if (updated == 0) {
            FormUtils.toast(this, "Couldn't find that account - it may have been removed.");
        } else {
            FormUtils.toast(this, "Password updated. " + accountName + " can log in with the new password now.");
        }
        finish();
    }
}
