package com.example.healthpatient;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Doctor's patients for a chosen day (today by default). */
public class DoctorAppointmentsActivity extends BaseActivity {
    private static final String STATE_DAY = "day";

    private DbHelper db;
    private RowAdapter adapter;
    private long doctorId;
    private Button dayButton;
    /** yyyy-MM-dd, or null for all days. */
    @Nullable
    private String day;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_DOCTOR)) {
            return;
        }
        setContentView(R.layout.screen_list);
        db = DbHelper.getInstance(this);
        doctorId = Session.userId(this);
        day = savedInstanceState == null ? FormUtils.today() : savedInstanceState.getString(STATE_DAY);

        setListHint("Tap a patient to open their consultation.");
        dayButton = findViewById(R.id.dayFilterButton);
        dayButton.setVisibility(View.VISIBLE);
        dayButton.setOnClickListener(v -> pickDay());

        adapter = setUpList(row -> {
            Intent intent = new Intent(this, ConsultationActivity.class);
            intent.putExtra(ConsultationActivity.EXTRA_PATIENT_ID,
                    row.getLong("patient_id"));
            startActivity(intent);
        });
        setUpSearch("Search by patient name", search -> load());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DAY, day);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void pickDay() {
        Calendar cal = Calendar.getInstance();
        if (day != null) {
            try {
                cal.setTime(new SimpleDateFormat(FormUtils.DATE_FORMAT, Locale.US).parse(day));
            } catch (ParseException ignored) {
                // keep today
            }
        }
        DatePickerDialog dialog = new DatePickerDialog(this, (picker, y, m, d) -> {
            day = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            load();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.setButton(DialogInterface.BUTTON_NEUTRAL, "All days", (d, w) -> {
            day = null;
            load();
        });
        dialog.show();
    }

    /** Upcoming first, then past. */
    private void load() {
        dayButton.setText(dayLabel());
        String like = "%" + FormUtils.text(findViewById(R.id.searchField)) + "%";
        String today = FormUtils.today();
        int count = adapter.load(db.query(
                "SELECT a.patient_id, p.patient_name AS title, p.email AS line1, "
                        + "a.date || ' at ' || a.time AS line2, "
                        + Queries.APPOINTMENT_BADGE + " AS badge "
                        + "FROM appointment a "
                        + "JOIN patient p ON a.patient_id = p.patient_id "
                        + "WHERE a.doctor_id = ? AND p.patient_name LIKE ? "
                        + "AND (? = '' OR a.date = ?) "
                        + "ORDER BY a.date < ?, "
                        + "CASE WHEN a.date >= ? THEN a.date END ASC, a.date DESC, a.time",
                // "" means all days (rawQuery can't bind null).
                today, today, doctorId, like, day == null ? "" : day, day == null ? "" : day,
                today, today));
        showEmptyState(count, day == null
                ? "No appointments booked with you yet."
                : "No patients booked for " + friendlyDate(day) + ".\nTap the date above to choose another day.");
    }

    private String dayLabel() {
        if (day == null) {
            return "Showing: all days";
        }
        String prefix = day.equals(FormUtils.today()) ? "Today, " : "";
        return "Showing: " + prefix + friendlyDate(day);
    }

    /** 2026-12-01 -> "Tue, 1 Dec 2026". */
    private static String friendlyDate(String isoDate) {
        try {
            return new SimpleDateFormat("EEE, d MMM yyyy", Locale.US).format(
                    new SimpleDateFormat(FormUtils.DATE_FORMAT, Locale.US).parse(isoDate));
        } catch (ParseException e) {
            return isoDate;
        }
    }
}
