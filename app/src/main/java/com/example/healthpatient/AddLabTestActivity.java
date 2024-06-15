package com.example.healthpatient;

import android.content.ContentValues;
import android.os.Bundle;
import android.widget.EditText;

public class AddLabTestActivity extends BaseActivity {
    private DbHelper db;
    private EditText idField, nameField, descriptionField;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.add_lab_test);
        db = DbHelper.getInstance(this);

        idField = findViewById(R.id.labTestId);
        nameField = findViewById(R.id.labTestName);
        descriptionField = findViewById(R.id.labTestDescription);

        findViewById(R.id.addButton).setOnClickListener(v -> addLabTest());
    }

    private void addLabTest() {
        Integer id = FormUtils.positiveInt(idField);
        if (id == null || FormUtils.anyEmpty(nameField, descriptionField)) {
            return;
        }
        String name = FormUtils.text(nameField);

        if (db.exists("SELECT 1 FROM lab_test WHERE lab_test_id = ?", id)) {
            FormUtils.setError(idField, "There's already a lab test with ID " + id);
            return;
        }
        if (db.exists("SELECT 1 FROM lab_test WHERE test_name = ? COLLATE NOCASE", name)) {
            FormUtils.setError(nameField, "That test is already on the list");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("lab_test_id", id);
        cv.put("test_name", name);
        cv.put("test_description", FormUtils.text(descriptionField));
        if (db.getWritableDatabase().insert("lab_test", null, cv) == -1) {
            FormUtils.toast(this, "Couldn't save that lab test. Please try again.");
            return;
        }
        FormUtils.toast(this, name + " added to the lab tests.");
        finish(); // back to the list, which refreshes itself
    }
}
