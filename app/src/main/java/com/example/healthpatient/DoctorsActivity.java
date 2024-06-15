package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;

public class DoctorsActivity extends BaseActivity {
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

        setUpAddButton("Add doctor", v ->
                startActivity(new Intent(this, AddDoctorActivity.class)));
        adapter = setUpList(row -> {
            Intent intent = new Intent(this, EditDoctorActivity.class);
            intent.putExtra(EditDoctorActivity.EXTRA_ID, row.getLong("doctor_id"));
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
        // LEFT JOIN keeps doctors without a department.
        int count = adapter.load(db.query(
                "SELECT d.doctor_id, 'Dr. ' || d.doctor_name AS title, "
                        + "d.speciality || ' · ' || COALESCE(dep.dep_name, 'No department') AS line1, "
                        + "'Schedule: ' || d.schedule AS line2, "
                        + "'Fee: ' || d.consult_fee AS line3, "
                        + "d.email || ' · ' || d.pnumber AS line4, "
                        + "'ID ' || d.doctor_id AS badge "
                        + "FROM doctor d LEFT JOIN department dep ON d.dep_id = dep.dep_id "
                        + "WHERE d.doctor_name LIKE ? OR d.speciality LIKE ? OR dep.dep_name LIKE ? "
                        + "ORDER BY d.doctor_name COLLATE NOCASE",
                like, like, like));
        showEmptyState(count, search.isEmpty()
                ? "No doctors yet.\nTap \"Add doctor\" to add the first one."
                : "No doctors match \"" + search + "\".");
    }
}
