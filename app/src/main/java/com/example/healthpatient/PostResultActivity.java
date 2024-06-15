package com.example.healthpatient;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.EditText;

public class PostResultActivity extends BaseActivity {
    static final String EXTRA_PATIENT_ID = "patient_id";
    static final String EXTRA_DOCTOR_ID = "doctor_id";
    static final String EXTRA_LAB_TEST_ID = "lab_test_id";

    private DbHelper db;
    private EditText resultField, resultDateField;
    private long patientId, doctorId, labTestId;
    private String patientName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.post_result);
        db = DbHelper.getInstance(this);

        EditText patientNameField = findViewById(R.id.ptName);
        EditText patientEmailField = findViewById(R.id.ptEmail);
        EditText doctorNameField = findViewById(R.id.drName);
        EditText testNameField = findViewById(R.id.lTestN);
        resultField = findViewById(R.id.labResult);
        resultDateField = findViewById(R.id.labResultD);

        patientId = getIntent().getLongExtra(EXTRA_PATIENT_ID, -1);
        doctorId = getIntent().getLongExtra(EXTRA_DOCTOR_ID, -1);
        labTestId = getIntent().getLongExtra(EXTRA_LAB_TEST_ID, -1);

        try (Cursor c = db.query("SELECT p.patient_name, p.email, d.doctor_name, t.test_name "
                        + "FROM patient p, doctor d, lab_test t "
                        + "WHERE p.patient_id = ? AND d.doctor_id = ? AND t.lab_test_id = ?",
                patientId, doctorId, labTestId)) {
            if (!c.moveToFirst()) {
                FormUtils.toast(this, "Couldn't find that prescription - it may have been removed.");
                finish();
                return;
            }
            patientName = c.getString(0);
            patientNameField.setText(patientName);
            patientEmailField.setText(c.getString(1));
            doctorNameField.setText(c.getString(2));
            testNameField.setText(c.getString(3));
        }

        // These come from the prescription.
        FormUtils.lock(patientNameField);
        FormUtils.lock(patientEmailField);
        FormUtils.lock(doctorNameField);
        FormUtils.lock(testNameField);

        FormUtils.useDatePicker(resultDateField, true);
        resultDateField.setText(FormUtils.today());

        findViewById(R.id.postLRButton).setOnClickListener(v -> postResult());
    }

    private void postResult() {
        if (FormUtils.anyEmpty(resultField, resultDateField)) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("patient_id", patientId);
        cv.put("doctor_id", doctorId);
        cv.put("lab_test_id", labTestId);
        cv.put("lab_result_details", FormUtils.text(resultField));
        cv.put("lab_result_date", FormUtils.text(resultDateField));

        if (db.getWritableDatabase().insert("lab_result", null, cv) == -1) {
            FormUtils.toast(this, "Couldn't post the result. Please try again.");
            return;
        }
        FormUtils.toast(this, "Result posted - " + patientName + " can see it now.");
        finish();
    }
}
