package com.example.healthpatient;

import android.os.Bundle;

/** The patient's own lab results, newest first. */
public class LabResultsActivity extends BaseActivity {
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
                "SELECT t.test_name AS title, "
                        + "r.lab_result_details AS line1, "
                        + "'Ordered by Dr. ' || d.doctor_name AS line2, "
                        + "'Reported on ' || r.lab_result_date AS line3 "
                        + "FROM lab_result r "
                        + "JOIN doctor d ON r.doctor_id = d.doctor_id "
                        + "JOIN lab_test t ON r.lab_test_id = t.lab_test_id "
                        + "WHERE r.patient_id = ? "
                        + "ORDER BY r.lab_result_date DESC, r.lab_result_id DESC",
                Session.userId(this)));
        showEmptyState(count, "No lab results yet.\nWe'll show them here as soon as they're in.");
    }
}
