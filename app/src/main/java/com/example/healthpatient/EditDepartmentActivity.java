package com.example.healthpatient;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

public class EditDepartmentActivity extends BaseActivity {
    static final String EXTRA_ID = "dep_id";

    private DbHelper db;
    private EditText idField, nameField;
    private long departmentId;
    private String departmentName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.edit_department);
        db = DbHelper.getInstance(this);

        idField = findViewById(R.id.eDepId);
        nameField = findViewById(R.id.eDepName);

        departmentId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (!loadDepartment()) {
            FormUtils.toast(this, "Couldn't find that department - it may have been deleted.");
            finish();
            return;
        }

        // The ID is the primary key, so it can't be edited.
        FormUtils.lock(idField);

        findViewById(R.id.updateButtonDep).setOnClickListener(v -> updateDepartment());
        findViewById(R.id.delButtonDep).setOnClickListener(v -> confirmDelete());
    }

    private boolean loadDepartment() {
        try (Cursor c = db.query("SELECT dep_name FROM department WHERE dep_id = ?", departmentId)) {
            if (!c.moveToFirst()) {
                return false;
            }
            departmentName = c.getString(0);
        }
        idField.setText(String.valueOf(departmentId));
        nameField.setText(departmentName);
        return true;
    }

    private void updateDepartment() {
        if (FormUtils.anyEmpty(nameField)) {
            return;
        }
        String newName = FormUtils.text(nameField);
        if (db.exists("SELECT 1 FROM department WHERE dep_name = ? COLLATE NOCASE AND dep_id != ?",
                newName, departmentId)) {
            FormUtils.setError(nameField, "Another department already has that name");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("dep_name", newName);
        db.getWritableDatabase().update("department", cv, "dep_id = ?",
                new String[]{String.valueOf(departmentId)});
        FormUtils.toast(this, "Saved. The department is now called " + newName + ".");
        finish();
    }

    private void confirmDelete() {
        int doctors = db.count("SELECT COUNT(*) FROM doctor WHERE dep_id = ?", departmentId);
        String message = doctors == 0
                ? "This can't be undone."
                : "Heads up: this also removes the " + doctors + " doctor(s) in this department, "
                + "along with their appointments and prescriptions. This can't be undone.";

        new AlertDialog.Builder(this)
                .setTitle("Delete " + departmentName + "?")
                .setMessage(message)
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.getWritableDatabase().delete("department", "dep_id = ?",
                            new String[]{String.valueOf(departmentId)});
                    FormUtils.toast(this, departmentName + " is gone.");
                    finish();
                })
                .setNegativeButton("Keep it", null)
                .show();
    }
}
