package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class AdminHomeActivity extends BaseActivity {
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
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.admin_home);
        Session.askToLogOutOnBack(this);
        db = DbHelper.getInstance(this);

        setUpHomeHeader(Session.userName(this), "Admin");

        openOnClick(R.id.adminDoctor, DoctorsActivity.class);
        openOnClick(R.id.adminDepartment, DepartmentsActivity.class);
        openOnClick(R.id.adminLabTest, LabTestsActivity.class);
        openOnClick(R.id.adminPost, PendingResultsActivity.class);
        openOnClick(R.id.adminPatients, PatientsActivity.class);
        openOnClick(R.id.adminAddAdmin, AdminsActivity.class);

        if (savedInstanceState == null && db.usesDefaultAdminPassword(Session.userId(this))) {
            askToReplaceDefaultPassword();
        }
    }

    /** Ask the admin to replace the default password. */
    private void askToReplaceDefaultPassword() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Secure your account")
                .setMessage("You're signed in with the default admin password. "
                        + "Please set a new password before managing the system.")
                .setPositiveButton("Change password", (d, w) ->
                        startActivity(new Intent(this, ChangePasswordActivity.class)))
                .setNegativeButton("Later", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        int waiting = db.count(Queries.COUNT_RESULTS_WAITING);
        ((TextView) findViewById(R.id.statsText)).setText(waiting == 0
                ? "All lab results are up to date."
                : waiting + " lab result(s) are waiting to be posted.");
        setHeaderStat(0, db.count("SELECT COUNT(*) FROM doctor"), "Doctors");
        setHeaderStat(1, db.count("SELECT COUNT(*) FROM patient"), "Patients");
        setHeaderStat(2, waiting, "Results due");
    }
}
