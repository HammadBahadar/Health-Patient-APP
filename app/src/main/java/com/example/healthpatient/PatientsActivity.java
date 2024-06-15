package com.example.healthpatient;

import android.os.Bundle;

/** Every registered patient. Tap one to reset their password. */
public class PatientsActivity extends BaseActivity {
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

        setListHint("Tap a patient to reset their password.");
        adapter = setUpList(row -> startActivity(ResetPasswordActivity.intent(
                this, ResetPasswordActivity.ACCOUNT_PATIENT, row.getLong("patient_id"))));
        setUpSearch("Search by name or email", this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load(FormUtils.text(findViewById(R.id.searchField)));
    }

    private void load(String search) {
        String like = "%" + search + "%";
        int count = adapter.load(db.query(
                "SELECT patient_id, patient_name AS title, email AS line1, "
                        + "(SELECT COUNT(*) FROM appointment a WHERE a.patient_id = patient.patient_id) "
                        + "  || ' appointment(s)' AS line2 "
                        + "FROM patient "
                        + "WHERE patient_name LIKE ? OR email LIKE ? "
                        + "ORDER BY patient_name COLLATE NOCASE",
                like, like));
        showEmptyState(count, search.isEmpty()
                ? "No patients have signed up yet."
                : "No patients match \"" + search + "\".");
    }
}
