package com.example.healthpatient;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;

import androidx.appcompat.app.ActionBar;

/** Doctor's records: one patient's full history, or all of the doctor's consultations. */
public class RecordsActivity extends BaseActivity {
    static final String EXTRA_PATIENT_ID = "patient_id";

    /** "Lab: test - result" or "(awaiting result)". */
    private static final String LAB_LINE = "'Lab: ' || IFNULL(t.test_name, 'None') || "
            + "IFNULL(' - ' || " + Queries.LATEST_RESULT + ", ' (awaiting result)')";

    private DbHelper db;
    private RowAdapter adapter;
    private long doctorId;
    private long patientId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_DOCTOR)) {
            return;
        }
        setContentView(R.layout.screen_list);
        db = DbHelper.getInstance(this);
        doctorId = Session.userId(this);
        patientId = getIntent().getLongExtra(EXTRA_PATIENT_ID, -1);

        if (patientId != -1) {
            String name = "";
            try (Cursor c = db.query("SELECT patient_name FROM patient WHERE patient_id = ?", patientId)) {
                if (c.moveToFirst()) {
                    name = c.getString(0);
                }
            }
            ActionBar bar = getSupportActionBar();
            if (bar != null) {
                bar.setTitle(name + "'s records");
            }
            setListHint("All consultations and lab results for " + name + ", newest first.");
            adapter = setUpList(null);
        } else {
            setListHint("Consultations you've recorded. Tap one to see the patient's full record.");
            adapter = setUpList(row -> {
                Intent intent = new Intent(this, RecordsActivity.class);
                intent.putExtra(EXTRA_PATIENT_ID, row.getLong("patient_id"));
                startActivity(intent);
            });
        }
        setUpSearch(patientId != -1 ? "Search by condition, medication or date"
                : "Search by patient name or date", this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load(FormUtils.text(findViewById(R.id.searchField)));
    }

    private void load(String search) {
        String like = "%" + search + "%";
        int count;
        if (patientId != -1) {
            count = adapter.load(db.query(
                    "SELECT m.prescription_date || ' · Dr. ' || d.doctor_name AS title, "
                            + "d.doctor_name AS avatar, "
                            + "'Condition: ' || NULLIF(m.current_condition, '') AS line1, "
                            + "'History: ' || NULLIF(m.medical_history, '') AS line2, "
                            + "'Medication: ' || m.medication_detail AS line3, "
                            + LAB_LINE + " AS line4, "
                            + Queries.RESULT_BADGE + " AS badge "
                            + "FROM medication m "
                            + "JOIN doctor d ON m.doctor_id = d.doctor_id "
                            + "LEFT JOIN lab_test t ON m.lab_test_id = t.lab_test_id "
                            + "WHERE m.patient_id = ? "
                            + "AND (IFNULL(m.current_condition, '') LIKE ? OR m.medication_detail LIKE ? "
                            + "OR m.prescription_date LIKE ?) "
                            + "ORDER BY m.prescription_date DESC, m.medication_id DESC",
                    patientId, like, like, like));
            showEmptyState(count, search.isEmpty()
                    ? "No records yet for this patient."
                    : "No records match \"" + search + "\".");
        } else {
            count = adapter.load(db.query(
                    "SELECT m.patient_id, p.patient_name AS title, "
                            + "'Condition: ' || NULLIF(m.current_condition, '') AS line1, "
                            + "'Medication: ' || m.medication_detail AS line2, "
                            + LAB_LINE + " AS line3, "
                            + "'Seen on ' || m.prescription_date AS line4, "
                            + Queries.RESULT_BADGE + " AS badge "
                            + "FROM medication m "
                            + "JOIN patient p ON m.patient_id = p.patient_id "
                            + "LEFT JOIN lab_test t ON m.lab_test_id = t.lab_test_id "
                            + "WHERE m.doctor_id = ? "
                            + "AND (p.patient_name LIKE ? OR m.prescription_date LIKE ?) "
                            + "ORDER BY m.prescription_date DESC, m.medication_id DESC",
                    doctorId, like, like));
            showEmptyState(count, search.isEmpty()
                    ? "You haven't recorded any consultations yet.\nOpen an appointment to start one."
                    : "Nothing matches \"" + search + "\".");
        }
    }
}
