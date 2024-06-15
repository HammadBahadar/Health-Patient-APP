package com.example.healthpatient;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BookAppointmentActivity extends BaseActivity {
    static final String EXTRA_DOCTOR_ID = "doctor_id";

    private DbHelper db;
    private EditText dateField, timeField;
    private long doctorId, patientId;
    private String doctorName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_PATIENT)) {
            return;
        }
        setContentView(R.layout.book_appointment);
        db = DbHelper.getInstance(this);
        patientId = Session.userId(this);

        EditText patientNameField = findViewById(R.id.patientName);
        EditText doctorNameField = findViewById(R.id.docNam);
        dateField = findViewById(R.id.appointDate);
        timeField = findViewById(R.id.appointTime);

        doctorId = getIntent().getLongExtra(EXTRA_DOCTOR_ID, -1);
        try (Cursor c = db.query(
                "SELECT doctor_name, schedule, consult_fee FROM doctor WHERE doctor_id = ?", doctorId)) {
            if (!c.moveToFirst()) {
                FormUtils.toast(this, "Couldn't find that doctor.");
                finish();
                return;
            }
            doctorName = c.getString(0);

            // Show schedule and fee.
            TextView info = findViewById(R.id.doctorScheduleInfo);
            info.setText("Available: " + c.getString(1) + "\nConsultation fee: " + c.getString(2));
            info.setVisibility(View.VISIBLE);
        }

        // Patients can only book for themselves.
        patientNameField.setText(Session.userName(this));
        doctorNameField.setText(doctorName);
        FormUtils.lock(patientNameField);
        FormUtils.lock(doctorNameField);

        FormUtils.useDatePicker(dateField, false);
        FormUtils.useTimePicker(timeField);

        findViewById(R.id.bookAppointButton).setOnClickListener(v -> book());
    }

    private void book() {
        if (FormUtils.anyEmpty(dateField, timeField)) {
            FormUtils.toast(this, "Pick a date and a time first.");
            return;
        }
        String date = FormUtils.text(dateField);
        String time = FormUtils.text(timeField);

        if (date.equals(FormUtils.today()) && time.compareTo(currentTime()) <= 0) {
            FormUtils.setError(timeField, "That time's already passed today");
            return;
        }
        if (db.exists("SELECT 1 FROM appointment WHERE doctor_id = ? AND date = ? AND time = ?",
                doctorId, date, time)) {
            FormUtils.setError(timeField, "Dr. " + doctorName + " is already booked then - try another time");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("date", date);
        cv.put("time", time);
        cv.put("patient_id", patientId);
        cv.put("doctor_id", doctorId);

        if (db.getWritableDatabase().insert("appointment", null, cv) == -1) {
            FormUtils.toast(this, "Couldn't book that. Please try again.");
            return;
        }
        FormUtils.toast(this, "You're booked with Dr. " + doctorName + " on " + date + " at " + time + ".");
        finish();
    }

    private static String currentTime() {
        return new SimpleDateFormat(FormUtils.TIME_FORMAT, Locale.US)
                .format(new Date());
    }
}
