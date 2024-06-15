package com.example.healthpatient;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.TextView;

public class PatientHomeActivity extends BaseActivity {
    private DbHelper db;
    private TextView statsText;

    @Override
    protected boolean showsUpButton() {
        return false;
    }

    @Override
    protected boolean showsLogOut() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_PATIENT)) {
            return;
        }
        setContentView(R.layout.patient_home);
        Session.askToLogOutOnBack(this);
        db = DbHelper.getInstance(this);

        setUpHomeHeader(Session.userName(this), "Patient");
        statsText = findViewById(R.id.statsText);

        openOnClick(R.id.appointment, FindDoctorActivity.class);
        openOnClick(R.id.myAppointments, MyAppointmentsActivity.class);
        openOnClick(R.id.medicPrescription, MedicalHistoryActivity.class);
        openOnClick(R.id.labResult1, LabResultsActivity.class);
    }

    @Override
    protected void onResume() {
        super.onResume();
        long me = Session.userId(this);
        String today = FormUtils.today();

        // Next visit, if any.
        try (Cursor c = db.query(
                "SELECT d.doctor_name, a.date, a.time FROM appointment a "
                        + "JOIN doctor d ON a.doctor_id = d.doctor_id "
                        + "WHERE a.patient_id = ? AND a.date >= ? "
                        + "ORDER BY a.date, a.time LIMIT 1",
                me, today)) {
            if (c.moveToFirst()) {
                statsText.setText("Next visit: Dr. " + c.getString(0) + " on "
                        + c.getString(1) + " at " + c.getString(2));
            } else {
                statsText.setText("No upcoming appointments. Need to see someone?");
            }
        }

        setHeaderStat(0, db.count(
                "SELECT COUNT(*) FROM appointment WHERE patient_id = ? AND date >= ?", me, today),
                "Upcoming");
        setHeaderStat(1, db.count(
                "SELECT COUNT(*) FROM medication WHERE patient_id = ?", me),
                "Prescriptions");
        setHeaderStat(2, db.count(
                "SELECT COUNT(*) FROM lab_result WHERE patient_id = ?", me),
                "Results");
    }
}
