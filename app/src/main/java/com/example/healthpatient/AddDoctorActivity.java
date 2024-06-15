package com.example.healthpatient;

import android.content.ContentValues;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

public class AddDoctorActivity extends BaseActivity {
    private DbHelper db;
    private EditText idField, nameField, emailField, phoneField, scheduleField,
            specialityField, feeField, passwordField;
    private Spinner departmentSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.add_doctor);
        db = DbHelper.getInstance(this);

        idField = findViewById(R.id.doctoId);
        nameField = findViewById(R.id.doctorName);
        emailField = findViewById(R.id.doctorEmail);
        phoneField = findViewById(R.id.doctorPhoneNumber);
        scheduleField = findViewById(R.id.doctorSchedule);
        specialityField = findViewById(R.id.doctorSpeciality);
        feeField = findViewById(R.id.doctorConsultationFee);
        passwordField = findViewById(R.id.doctorPassword);
        departmentSpinner = findViewById(R.id.spinnerDep);

        findViewById(R.id.addButton).setOnClickListener(v -> addDoctor());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh so newly added departments show up.
        long previouslySelected = FormUtils.selectedId(departmentSpinner);
        int departments = FormUtils.fillSpinner(departmentSpinner, db.query(
                "SELECT dep_id, dep_name FROM department ORDER BY dep_name COLLATE NOCASE"));
        FormUtils.selectId(departmentSpinner, previouslySelected);

        // A doctor needs a department.
        if (departments == 0) {
            ((TextView) findViewById(R.id.formSubtitle)).setText(
                    "Heads up: there are no departments yet. Add one first from the Departments screen.");
        }
    }

    private void addDoctor() {
        Integer id = FormUtils.positiveInt(idField);
        if (id == null || FormUtils.anyEmpty(nameField, emailField, phoneField, scheduleField,
                specialityField, feeField, passwordField)) {
            return;
        }
        long departmentId = FormUtils.selectedId(departmentSpinner);
        if (departmentId == -1) {
            FormUtils.toast(this, "Add a department first - every doctor needs one.");
            return;
        }

        String name = FormUtils.text(nameField);
        String email = FormUtils.text(emailField);
        String password = passwordField.getText().toString();

        if (!FormUtils.isValidEmail(email)) {
            FormUtils.setError(emailField, "Enter a valid email address");
            return;
        }
        String problem = PasswordUtils.strengthProblem(password);
        if (problem != null) {
            FormUtils.setError(passwordField, problem);
            return;
        }
        if (db.exists("SELECT 1 FROM doctor WHERE doctor_id = ?", id)) {
            FormUtils.setError(idField, "There's already a doctor with ID " + id);
            return;
        }
        if (db.isUsernameTaken(name, null, -1)) {
            FormUtils.setError(nameField, "That name's already used as a login - try adding a middle initial");
            return;
        }

        ContentValues cv = new ContentValues();
        cv.put("doctor_id", id);
        cv.put("doctor_name", name);
        cv.put("email", email);
        cv.put("pnumber", FormUtils.text(phoneField));
        cv.put("schedule", FormUtils.text(scheduleField));
        cv.put("speciality", FormUtils.text(specialityField));
        cv.put("consult_fee", FormUtils.text(feeField));
        cv.put("password", PasswordUtils.hash(password));
        cv.put("dep_id", departmentId);

        if (db.getWritableDatabase().insert("doctor", null, cv) == -1) {
            FormUtils.toast(this, "Couldn't save the doctor. Please try again.");
            return;
        }
        FormUtils.toast(this, "Dr. " + name + " is on the team now. They can log in with that name.");
        finish(); // back to the list, which refreshes itself
    }
}
