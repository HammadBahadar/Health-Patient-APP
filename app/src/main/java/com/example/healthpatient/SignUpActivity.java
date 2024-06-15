package com.example.healthpatient;

public class SignUpActivity extends BaseSignUpActivity {
    @Override
    protected String table() {
        return "patient";
    }

    @Override
    protected String nameColumn() {
        return "patient_name";
    }

    @Override
    protected String heading() {
        return "Create your account";
    }

    @Override
    protected String subheading() {
        return "Book appointments and see your prescriptions and lab results in one place.";
    }
}
