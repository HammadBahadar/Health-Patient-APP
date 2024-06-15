package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;

/** Every lab test a doctor has ordered. Tap one to post its result. */
public class PendingResultsActivity extends BaseActivity {
    private DbHelper db;
    private RowAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.screen_list);
        db = DbHelper.getInstance(this);

        setListHint("Pending tests are at the top. Tap one to post its result.");
        adapter = setUpList(row -> {
            Intent intent = new Intent(this, PostResultActivity.class);
            intent.putExtra(PostResultActivity.EXTRA_PATIENT_ID, row.getLong("patient_id"));
            intent.putExtra(PostResultActivity.EXTRA_DOCTOR_ID, row.getLong("doctor_id"));
            intent.putExtra(PostResultActivity.EXTRA_LAB_TEST_ID, row.getLong("lab_test_id"));
            startActivity(intent);
        });
        setUpSearch("Search by patient or test", this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load(FormUtils.text(findViewById(R.id.searchField)));
    }

    private void load(String search) {
        String like = "%" + search + "%";
        int count = adapter.load(db.query(
                "SELECT m.patient_id, m.doctor_id, m.lab_test_id, "
                        + "t.test_name AS title, "
                        + "'Patient: ' || p.patient_name || ' (' || p.email || ')' AS line1, "
                        + "'Ordered by Dr. ' || d.doctor_name AS line2, "
                        + "'On ' || m.prescription_date AS line3, "
                        + Queries.RESULT_BADGE + " AS badge "
                        + "FROM medication m "
                        + "JOIN patient p ON m.patient_id = p.patient_id "
                        + "JOIN doctor d ON m.doctor_id = d.doctor_id "
                        + "JOIN lab_test t ON m.lab_test_id = t.lab_test_id "
                        + "WHERE p.patient_name LIKE ? OR t.test_name LIKE ? "
                        + "ORDER BY " + Queries.HAS_RESULT + ", m.prescription_date DESC, m.medication_id DESC",
                like, like));
        showEmptyState(count, search.isEmpty()
                ? "No lab tests have been ordered yet.\nThey'll show up here when a doctor orders one."
                : "Nothing matches \"" + search + "\".");
    }
}
