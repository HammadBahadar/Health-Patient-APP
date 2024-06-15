package com.example.healthpatient;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

/** Doctor's consultation: history, condition, medication and a lab test. */
public class ConsultationActivity extends BaseActivity {
    static final String EXTRA_PATIENT_ID = "patient_id";

    private DbHelper db;
    private EditText historyField, conditionField, prescriptionField, prescriptionDateField;
    private Spinner labTestSpinner;
    private long patientId, doctorId;
    private String patientName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_DOCTOR)) {
            return;
        }
        setContentView(R.layout.consultation);
        db = DbHelper.getInstance(this);
        doctorId = Session.userId(this);

        historyField = findViewById(R.id.medicalHistory);
        conditionField = findViewById(R.id.currentCondition);
        prescriptionField = findViewById(R.id.doPrescription);
        prescriptionDateField = findViewById(R.id.prescriptionDate);
        labTestSpinner = findViewById(R.id.spinnerSPT);

        patientId = getIntent().getLongExtra(EXTRA_PATIENT_ID, -1);
        try (Cursor c = db.query("SELECT patient_name, email FROM patient WHERE patient_id = ?", patientId)) {
            if (!c.moveToFirst()) {
                FormUtils.toast(this, "Couldn't find that patient.");
                finish();
                return;
            }
            patientName = c.getString(0);
            ((TextView) findViewById(R.id.paName)).setText(patientName);
            ((TextView) findViewById(R.id.paEmail)).setText(c.getString(1));
            ((TextView) findViewById(R.id.patientAvatar)).setText(FormUtils.initials(patientName));
        }

        // Pre-fill the last recorded history.
        try (Cursor c = db.query("SELECT medical_history FROM medication "
                + "WHERE patient_id = ? AND IFNULL(medical_history, '') != '' "
                + "ORDER BY prescription_date DESC, medication_id DESC LIMIT 1", patientId)) {
            if (c.moveToFirst()) {
                historyField.setText(c.getString(0));
            }
        }

        FormUtils.useDatePicker(prescriptionDateField, true);
        prescriptionDateField.setText(FormUtils.today());

        int tests = FormUtils.fillSpinner(labTestSpinner, db.query(
                "SELECT lab_test_id, test_name FROM lab_test ORDER BY test_name COLLATE NOCASE"));
        if (tests == 0) {
            FormUtils.toast(this, "No lab tests are set up yet. Ask an admin to add them first.");
        }

        findViewById(R.id.viewPatientRecords).setOnClickListener(v -> {
            Intent intent = new Intent(this, RecordsActivity.class);
            intent.putExtra(RecordsActivity.EXTRA_PATIENT_ID, patientId);
            startActivity(intent);
        });
        findViewById(R.id.enterMedicationButton).setOnClickListener(v -> savePrescription());
    }

    @Override
    protected void onResume() {
        super.onResume();
        int visits = db.count("SELECT COUNT(*) FROM medication WHERE patient_id = ?", patientId);
        int results = db.count("SELECT COUNT(*) FROM lab_result WHERE patient_id = ?", patientId);
        ((TextView) findViewById(R.id.patientRecordSummary)).setText(visits == 0 && results == 0
                ? "No previous records. This is the patient's first consultation."
                : plural(visits, "previous consultation") + " · " + plural(results, "lab result") + " on file");
    }

    private static String plural(int n, String noun) {
        return n + " " + noun + (n == 1 ? "" : "s");
    }

    private void savePrescription() {
        if (FormUtils.anyEmpty(prescriptionField, prescriptionDateField)) {
            return;
        }
        long labTestId = FormUtils.selectedId(labTestSpinner);
        if (labTestId == -1) {
            FormUtils.toast(this, "Select a lab test first. An admin needs to add them.");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("prescription_date", FormUtils.text(prescriptionDateField));
        cv.put("medical_history", FormUtils.text(historyField));
        cv.put("current_condition", FormUtils.text(conditionField));
        cv.put("medication_detail", FormUtils.text(prescriptionField));
        cv.put("patient_id", patientId);
        cv.put("doctor_id", doctorId);
        cv.put("lab_test_id", labTestId);

        if (db.getWritableDatabase().insert("medication", null, cv) == -1) {
            FormUtils.toast(this, "Couldn't save the consultation. Please try again.");
            return;
        }
        FormUtils.toast(this, "Consultation saved for " + patientName + ".");
        finish();
    }
}
