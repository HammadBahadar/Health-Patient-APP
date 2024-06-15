package com.example.healthpatient;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

public class EditDoctorActivity extends BaseActivity {
    static final String EXTRA_ID = "doctor_id";

    private DbHelper db;
    private EditText idField, nameField, emailField, phoneField, scheduleField,
            specialityField, feeField, passwordField;
    private Spinner departmentSpinner;
    private long doctorId;
    private String doctorName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.edit_doctor);
        db = DbHelper.getInstance(this);

        idField = findViewById(R.id.doctorUpdateId);
        nameField = findViewById(R.id.doctorName);
        emailField = findViewById(R.id.doctorEmail);
        phoneField = findViewById(R.id.doctorPhoneNumber);
        scheduleField = findViewById(R.id.doctorSchedule);
        specialityField = findViewById(R.id.doctorSpeciality);
        feeField = findViewById(R.id.doctorConsultationFee);
        passwordField = findViewById(R.id.doctorPassword);
        departmentSpinner = findViewById(R.id.updateSpinnerDep);

        FormUtils.fillSpinner(departmentSpinner, db.query(
                "SELECT dep_id, dep_name FROM department ORDER BY dep_name COLLATE NOCASE"));

        doctorId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (!loadDoctor()) {
            FormUtils.toast(this, "Couldn't find that doctor - they may have been removed.");
            finish();
            return;
        }
        FormUtils.lock(idField);
        // Leave blank to keep the current password.
        passwordField.setText("");

        findViewById(R.id.updateButton).setOnClickListener(v -> updateDoctor());
        findViewById(R.id.delButton).setOnClickListener(v -> confirmDelete());
    }

    private boolean loadDoctor() {
        try (Cursor c = db.query("SELECT doctor_name, email, pnumber, schedule, speciality, "
                + "consult_fee, dep_id FROM doctor WHERE doctor_id = ?", doctorId)) {
            if (!c.moveToFirst()) {
                return false;
            }
            doctorName = c.getString(0);
            nameField.setText(doctorName);
            emailField.setText(c.getString(1));
            phoneField.setText(c.getString(2));
            scheduleField.setText(c.getString(3));
            specialityField.setText(c.getString(4));
            feeField.setText(c.getString(5));
            FormUtils.selectId(departmentSpinner, c.getLong(6));
        }
        idField.setText(String.valueOf(doctorId));
        return true;
    }

    private void updateDoctor() {
        if (FormUtils.anyEmpty(nameField, emailField, phoneField, scheduleField,
                specialityField, feeField)) {
            return;
        }
        long departmentId = FormUtils.selectedId(departmentSpinner);
        if (departmentId == -1) {
            FormUtils.toast(this, "Pick a department for this doctor.");
            return;
        }
        String name = FormUtils.text(nameField);
        String email = FormUtils.text(emailField);
        String newPassword = passwordField.getText().toString();

        if (!FormUtils.isValidEmail(email)) {
            FormUtils.setError(emailField, "Enter a valid email address");
            return;
        }
        if (!newPassword.isEmpty()) {
            String problem = PasswordUtils.strengthProblem(newPassword);
            if (problem != null) {
                FormUtils.setError(passwordField, problem);
                return;
            }
        }
        if (db.isUsernameTaken(name, "doctor", doctorId)) {
            FormUtils.setError(nameField, "That name's already used as a login");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("doctor_name", name);
        cv.put("email", email);
        cv.put("pnumber", FormUtils.text(phoneField));
        cv.put("schedule", FormUtils.text(scheduleField));
        cv.put("speciality", FormUtils.text(specialityField));
        cv.put("consult_fee", FormUtils.text(feeField));
        cv.put("dep_id", departmentId);
        if (!newPassword.isEmpty()) {
            cv.put("password", PasswordUtils.hash(newPassword));
        }

        db.getWritableDatabase().update("doctor", cv, "doctor_id = ?",
                new String[]{String.valueOf(doctorId)});
        FormUtils.toast(this, "Dr. " + name + "'s details are updated.");
        finish();
    }

    private void confirmDelete() {
        int appointments = db.count("SELECT COUNT(*) FROM appointment WHERE doctor_id = ?", doctorId);
        String message = appointments == 0
                ? "This can't be undone."
                : "Heads up: they have " + appointments + " appointment(s), which will be removed "
                + "along with their prescriptions. This can't be undone.";

        new AlertDialog.Builder(this)
                .setTitle("Remove Dr. " + doctorName + "?")
                .setMessage(message)
                .setPositiveButton("Remove", (dialog, which) -> {
                    db.getWritableDatabase().delete("doctor", "doctor_id = ?",
                            new String[]{String.valueOf(doctorId)});
                    FormUtils.toast(this, "Dr. " + doctorName + " has been removed.");
                    finish();
                })
                .setNegativeButton("Keep", null)
                .show();
    }
}
