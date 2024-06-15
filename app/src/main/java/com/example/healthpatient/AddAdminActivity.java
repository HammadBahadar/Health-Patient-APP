package com.example.healthpatient;

import android.os.Bundle;
import android.widget.Button;

/** Lets a logged-in admin create another admin account */
public class AddAdminActivity extends BaseSignUpActivity {

    @Override
    protected String table() {
        return "admin";
    }

    @Override
    protected String nameColumn() {
        return "admin_name";
    }

    @Override
    protected String heading() {
        return "Add an admin";
    }

    @Override
    protected String subheading() {
        return "They'll be able to manage doctors, departments, lab tests and other admins.";
    }

    @Override
    protected String signUpBlockedReason(DbHelper db) {
        // Only a logged-in admin whose account still exists.
        boolean isAdmin = Session.ROLE_ADMIN.equals(Session.role(this))
                && db.exists("SELECT 1 FROM admin WHERE admin_id = ?", Session.userId(this));
        return isAdmin ? null : "Only a logged-in admin can add other admins.";
    }

    @Override
    protected String successMessage(String username) {
        return username + " is an admin now. They can log in with the password you just set.";
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return; // blocked - the base class already explained why
        }
        ((Button) findViewById(R.id.registerButton)).setText("Add admin");
        ((Button) findViewById(R.id.alreadyRegister)).setText("Cancel");
    }
}
