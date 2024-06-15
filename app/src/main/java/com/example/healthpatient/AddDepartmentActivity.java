package com.example.healthpatient;

import android.content.ContentValues;
import android.os.Bundle;
import android.widget.EditText;

public class AddDepartmentActivity extends BaseActivity {
    private DbHelper db;
    private EditText idField, nameField;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.add_department);

        db = DbHelper.getInstance(this);
        idField = findViewById(R.id.depId);
        nameField = findViewById(R.id.depName);

        findViewById(R.id.addDepButton).setOnClickListener(v -> addDepartment());
    }

    private void addDepartment() {
        Integer id = FormUtils.positiveInt(idField);
        if (id == null || FormUtils.anyEmpty(nameField)) {
            return;
        }
        String name = FormUtils.text(nameField);

        if (db.exists("SELECT 1 FROM department WHERE dep_id = ?", id)) {
            FormUtils.setError(idField, "There's already a department with ID " + id);
            return;
        }
        if (db.exists("SELECT 1 FROM department WHERE dep_name = ? COLLATE NOCASE", name)) {
            FormUtils.setError(nameField, "You've already got a department called that");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("dep_id", id);
        cv.put("dep_name", name);
        if (db.getWritableDatabase().insert("department", null, cv) == -1) {
            FormUtils.toast(this, "Couldn't save that department. Please try again.");
            return;
        }
        FormUtils.toast(this, "Added the " + name + " department.");
        finish(); // back to the list, which refreshes itself
    }
}
