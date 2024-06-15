package com.example.healthpatient;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

public class EditLabTestActivity extends BaseActivity {
    static final String EXTRA_ID = "lab_test_id";

    private DbHelper db;
    private EditText idField, nameField, descriptionField;
    private long labTestId;
    private String testName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.edit_lab_test);
        db = DbHelper.getInstance(this);

        idField = findViewById(R.id.labTestId);
        nameField = findViewById(R.id.labTestName);
        descriptionField = findViewById(R.id.labTestDescription);

        labTestId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (!loadLabTest()) {
            FormUtils.toast(this, "Couldn't find that lab test - it may have been deleted.");
            finish();
            return;
        }
        FormUtils.lock(idField);

        findViewById(R.id.updateButton).setOnClickListener(v -> updateLabTest());
        findViewById(R.id.delButton).setOnClickListener(v -> confirmDelete());
    }

    private boolean loadLabTest() {
        try (Cursor c = db.query("SELECT test_name, test_description FROM lab_test WHERE lab_test_id = ?",
                labTestId)) {
            if (!c.moveToFirst()) {
                return false;
            }
            testName = c.getString(0);
            descriptionField.setText(c.getString(1));
        }
        idField.setText(String.valueOf(labTestId));
        nameField.setText(testName);
        return true;
    }

    private void updateLabTest() {
        if (FormUtils.anyEmpty(nameField, descriptionField)) {
            return;
        }
        String newName = FormUtils.text(nameField);
        if (db.exists("SELECT 1 FROM lab_test WHERE test_name = ? COLLATE NOCASE AND lab_test_id != ?",
                newName, labTestId)) {
            FormUtils.setError(nameField, "Another lab test already has that name");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("test_name", newName);
        cv.put("test_description", FormUtils.text(descriptionField));
        db.getWritableDatabase().update("lab_test", cv, "lab_test_id = ?",
                new String[]{String.valueOf(labTestId)});
        FormUtils.toast(this, "Changes to " + newName + " saved.");
        finish();
    }

    private void confirmDelete() {
        int prescriptions = db.count("SELECT COUNT(*) FROM medication WHERE lab_test_id = ?", labTestId);
        String message = prescriptions == 0
                ? "This can't be undone."
                : "Heads up: " + prescriptions + " prescription(s) use this test, and they'll be "
                + "removed too (along with any results). This can't be undone.";

        new AlertDialog.Builder(this)
                .setTitle("Delete " + testName + "?")
                .setMessage(message)
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.getWritableDatabase().delete("lab_test", "lab_test_id = ?",
                            new String[]{String.valueOf(labTestId)});
                    FormUtils.toast(this, testName + " is gone.");
                    finish();
                })
                .setNegativeButton("Keep it", null)
                .show();
    }
}
