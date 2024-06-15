package com.example.healthpatient;

import android.os.Bundle;

/** Patient's medical history, newest first. */
public class MedicalHistoryActivity extends BaseActivity {
    private DbHelper db;
    private RowAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_PATIENT)) {
            return;
        }
        setContentView(R.layout.screen_list);
        db = DbHelper.getInstance(this);
        adapter = setUpList(null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        int count = adapter.load(db.query(
                "SELECT 'Dr. ' || d.doctor_name AS title, "
                        + "'Condition: ' || NULLIF(m.current_condition, '') AS line1, "
                        + "'Medication: ' || m.medication_detail AS line2, "
                        + "'Lab test: ' || t.test_name AS line3, "
                        + "'Visit on ' || m.prescription_date AS line4, "
                        + Queries.RESULT_BADGE + " AS badge "
                        + "FROM medication m "
                        + "JOIN doctor d ON m.doctor_id = d.doctor_id "
                        + "LEFT JOIN lab_test t ON m.lab_test_id = t.lab_test_id "
                        + "WHERE m.patient_id = ? "
                        + "ORDER BY m.prescription_date DESC, m.medication_id DESC",
                Session.userId(this)));
        showEmptyState(count, "No medical records yet.\nThey'll appear here after your first visit.");
    }
}
