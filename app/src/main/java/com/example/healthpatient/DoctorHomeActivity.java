package com.example.healthpatient;

import android.os.Bundle;
import android.widget.TextView;

public class DoctorHomeActivity extends BaseActivity {
    private DbHelper db;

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
        if (!Session.require(this, Session.ROLE_DOCTOR)) {
            return;
        }
        setContentView(R.layout.doctor_home);
        Session.askToLogOutOnBack(this);
        db = DbHelper.getInstance(this);

        setUpHomeHeader("Dr. " + Session.userName(this), "Doctor");

        openOnClick(R.id.viewBookAppointment, DoctorAppointmentsActivity.class);
        openOnClick(R.id.viewPatientHistory, RecordsActivity.class);
        openOnClick(R.id.changePassword, ChangePasswordActivity.class);
        findViewById(R.id.logOut).setOnClickListener(v -> Session.confirmLogOut(this));
    }

    @Override
    protected void onResume() {
        super.onResume();
        long me = Session.userId(this);
        String today = FormUtils.today();
        int todayCount = db.count(
                "SELECT COUNT(*) FROM appointment WHERE doctor_id = ? AND date = ?", me, today);
        int upcoming = db.count(
                "SELECT COUNT(*) FROM appointment WHERE doctor_id = ? AND date > ?", me, today);
        int waiting = db.count(Queries.COUNT_RESULTS_WAITING + " AND m.doctor_id = ?", me);

        ((TextView) findViewById(R.id.statsText)).setText(todayCount == 0
                ? "No patients booked for today."
                : "You have " + todayCount + " patient(s) to see today.");
        setHeaderStat(0, todayCount, "Today");
        setHeaderStat(1, upcoming, "Coming up");
        setHeaderStat(2, waiting, "Results due");
    }
}
