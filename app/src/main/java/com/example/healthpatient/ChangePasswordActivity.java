package com.example.healthpatient;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

/** Change password for any logged-in user. */
public class ChangePasswordActivity extends BaseActivity {
    private DbHelper db;
    private EditText currentField, newField, confirmField;
    private String table, idColumn;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.requireAnyUser(this)) {
            return;
        }
        setContentView(R.layout.change_password);
        db = DbHelper.getInstance(this);
        userId = Session.userId(this);

        String role = Session.role(this);
        if (Session.ROLE_PATIENT.equals(role)) {
            table = "patient";
            idColumn = "patient_id";
        } else if (Session.ROLE_DOCTOR.equals(role)) {
            table = "doctor";
            idColumn = "doctor_id";
        } else {
            table = "admin";
            idColumn = "admin_id";
        }

        currentField = findViewById(R.id.currentPassword);
        newField = findViewById(R.id.newPassword);
        confirmField = findViewById(R.id.confirmNewPassword);

        findViewById(R.id.savePasswordButton).setOnClickListener(v -> save());
        confirmField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                save();
                return true;
            }
            return false;
        });
    }

    private void save() {
        if (FormUtils.anyEmpty(currentField, newField, confirmField)) {
            return;
        }
        // Passwords aren't trimmed.
        String current = currentField.getText().toString();
        String fresh = newField.getText().toString();
        String confirm = confirmField.getText().toString();

        String stored;
        try (Cursor c = db.query("SELECT password FROM " + table + " WHERE " + idColumn + " = ?", userId)) {
            if (!c.moveToFirst()) {
                // Account was deleted, so log out.
                Session.clear(this);
                Session.requireAnyUser(this);
                return;
            }
            stored = c.getString(0);
        }

        if (!PasswordUtils.matches(current, stored)) {
            FormUtils.setError(currentField, "That's not your current password");
            return;
        }
        String problem = PasswordUtils.strengthProblem(fresh);
        if (problem != null) {
            FormUtils.setError(newField, problem);
            return;
        }
        if (fresh.equals(current)) {
            FormUtils.setError(newField, "That's the same as your current one - pick something new");
            return;
        }
        if (!fresh.equals(confirm)) {
            FormUtils.setError(confirmField, "Passwords don't match");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("password", PasswordUtils.hash(fresh));
        db.getWritableDatabase().update(table, cv, idColumn + " = ?",
                new String[]{String.valueOf(userId)});

        FormUtils.toast(this, "Password updated. Use the new one next time you log in.");
        finish();
    }
}
