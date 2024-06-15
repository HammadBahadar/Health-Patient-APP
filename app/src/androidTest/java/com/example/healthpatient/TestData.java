package com.example.healthpatient;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitor;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.EnumSet;
import java.util.Locale;

/** Test helpers: reset data, seed data, log in. */
final class TestData {
    static final String PASSWORD = "Passw0rd!";

    static final String PATIENT = "ali";
    static final String DOCTOR = "sara";
    static final String ADMIN = "admin";
    static final String LAB_TEST = "Blood test";

    private TestData() {
    }

    static Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    static DbHelper db() {
        return DbHelper.getInstance(context());
    }

    /** Empties every table and logs out. */
    static void reset() {
        SQLiteDatabase db = db().getWritableDatabase();
        // Children first.
        String[] tables = {"lab_result", "patient_history", "medication", "appointment",
                "doctor", "lab_test", "department", "patient", "admin"};
        for (String table : tables) {
            db.delete(table, null, null);
        }
        Session.clear(context());
    }

    /** One admin, one department, one lab test, one doctor and one patient. */
    static void seedBasics() {
        insert("admin", "admin_name", ADMIN, "email", "admin@clinic.test", "password", hash());
        long dep = insert("department", "dep_name", "Cardiology");
        insert("lab_test", "test_name", LAB_TEST, "test_description", "Full blood count");
        insert("doctor", "doctor_name", DOCTOR, "email", "sara@clinic.test", "pnumber", "0300",
                "schedule", "Mon-Fri, 9am-5pm", "speciality", "Heart", "consult_fee", "1500",
                "password", hash(), "dep_id", dep);
        insert("patient", "patient_name", PATIENT, "email", "ali@mail.test", "password", hash());
    }

    static long id(String table, String idColumn, String nameColumn, String name) {
        return db().findId("SELECT " + idColumn + " FROM " + table + " WHERE " + nameColumn + " = ?", name);
    }

    static long patientId() {
        return id("patient", "patient_id", "patient_name", PATIENT);
    }

    static long doctorId() {
        return id("doctor", "doctor_id", "doctor_name", DOCTOR);
    }

    static long labTestId() {
        return id("lab_test", "lab_test_id", "test_name", LAB_TEST);
    }

    static void addAppointment(long patientId, String date, String time) {
        insert("appointment", "patient_id", patientId, "doctor_id", doctorId(), "date", date, "time", time);
    }

    static void addPrescription() {
        insert("medication", "medication_detail", "Paracetamol twice a day",
                "prescription_date", FormUtils.today(), "patient_id", patientId(),
                "doctor_id", doctorId(), "lab_test_id", labTestId());
    }

    static String tomorrow() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        return new SimpleDateFormat(FormUtils.DATE_FORMAT, Locale.US).format(cal.getTime());
    }

    /** Closes every open screen between tests. */
    static void finishAllActivities() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ActivityLifecycleMonitor monitor = ActivityLifecycleMonitorRegistry.getInstance();
            for (Stage stage : EnumSet.range(Stage.PRE_ON_CREATE, Stage.RESTARTED)) {
                for (Activity activity : monitor.getActivitiesInStage(stage)) {
                    activity.finish();
                }
            }
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }

    /** Types into the login form and taps "Log in". The login screen must be open. */
    static void logIn(String username, String password) {
        onView(withId(R.id.loginUsername)).perform(scrollTo(), replaceText(username));
        onView(withId(R.id.loginPassword)).perform(scrollTo(), replaceText(password));
        closeSoftKeyboard();
        onView(withId(R.id.loginButton)).perform(scrollTo(), click());
    }

    private static String hash() {
        return PasswordUtils.hash(PASSWORD);
    }

    /** insert("table", "col1", value1, "col2", value2, ...) - returns the new row id. */
    private static long insert(String table, Object... columnsAndValues) {
        ContentValues cv = new ContentValues();
        for (int i = 0; i < columnsAndValues.length; i += 2) {
            cv.put((String) columnsAndValues[i], String.valueOf(columnsAndValues[i + 1]));
        }
        return db().getWritableDatabase().insertOrThrow(table, null, cv);
    }
}
