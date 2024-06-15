package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;

/** Patient's appointments. Tap an upcoming one to cancel. */
public class MyAppointmentsActivity extends BaseActivity {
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

        setListHint("Tap an upcoming appointment if you need to cancel it.");
        setUpAddButton("Book a new appointment", v -> startActivity(
                new Intent(this, FindDoctorActivity.class)));
        adapter = setUpList(this::confirmCancel);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        String today = FormUtils.today();
        int count = adapter.load(db.query(
                "SELECT a.appointment_id, a.date, d.doctor_name, "
                        + "'Dr. ' || d.doctor_name AS title, "
                        + "d.speciality || ' · ' || dep.dep_name AS line1, "
                        + "a.date || ' at ' || a.time AS line2, "
                        + "'Fee: ' || d.consult_fee AS line3, "
                        + Queries.APPOINTMENT_BADGE + " AS badge "
                        + "FROM appointment a "
                        + "JOIN doctor d ON a.doctor_id = d.doctor_id "
                        + "LEFT JOIN department dep ON d.dep_id = dep.dep_id "
                        + "WHERE a.patient_id = ? "
                        + "ORDER BY a.date < ?, "
                        + "CASE WHEN a.date >= ? THEN a.date END ASC, a.date DESC, a.time",
                today, today, Session.userId(this), today, today));
        showEmptyState(count, "You haven't booked anything yet.");
    }

    private void confirmCancel(RowAdapter.Row row) {
        if (row.get("date").compareTo(FormUtils.today()) < 0) {
            FormUtils.toast(this, "That one's already in the past.");
            return;
        }
        long appointmentId = row.getLong("appointment_id");
        new AlertDialog.Builder(this)
                .setTitle("Cancel this appointment?")
                .setMessage("With Dr. " + row.get("doctor_name") + " on " + row.get("line2") + ".")
                .setPositiveButton("Cancel it", (dialog, which) -> {
                    db.getWritableDatabase().delete("appointment", "appointment_id = ? AND patient_id = ?",
                            new String[]{String.valueOf(appointmentId),
                                    String.valueOf(Session.userId(this))});
                    FormUtils.toast(this, "Done - your appointment's cancelled.");
                    load();
                })
                .setNegativeButton("Keep it", null)
                .show();
    }
}
