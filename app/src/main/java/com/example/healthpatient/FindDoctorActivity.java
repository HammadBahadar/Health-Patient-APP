package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;

/** Browse/search doctors, then tap one to book. */
public class FindDoctorActivity extends BaseActivity {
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

        adapter = setUpList(row -> {
            Intent intent = new Intent(this, BookAppointmentActivity.class);
            intent.putExtra(BookAppointmentActivity.EXTRA_DOCTOR_ID, row.getLong("doctor_id"));
            startActivity(intent);
        });
        setUpSearch("Search by name, speciality or department", this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load(FormUtils.text(findViewById(R.id.searchField)));
    }

    private void load(String search) {
        String like = "%" + search + "%";
        int count = adapter.load(db.query(
                "SELECT d.doctor_id, 'Dr. ' || d.doctor_name AS title, "
                        + "d.speciality || ' · ' || dep.dep_name AS line1, "
                        + "'Available: ' || d.schedule AS line2, "
                        + "'Consultation fee: ' || d.consult_fee AS line3, "
                        + "'Book' AS badge "
                        + "FROM doctor d JOIN department dep ON d.dep_id = dep.dep_id "
                        + "WHERE d.doctor_name LIKE ? OR d.speciality LIKE ? OR dep.dep_name LIKE ? "
                        + "ORDER BY d.doctor_name COLLATE NOCASE",
                like, like, like));
        showEmptyState(count, search.isEmpty()
                ? "No doctors are available at the moment."
                : "No doctors match \"" + search + "\".\nTry a speciality like \"heart\" or \"skin\".");
    }
}
