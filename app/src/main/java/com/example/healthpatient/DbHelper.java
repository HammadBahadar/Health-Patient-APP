package com.example.healthpatient;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Single shared SQLite helper. Use getInstance(). */
public class DbHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "PatientHealth.db";
    /** v2 adds history/condition columns and the default admin. */
    private static final int DATABASE_VERSION = 2;

    /** Default admin created on install. */
    static final String DEFAULT_ADMIN_NAME = "admin";
    static final String DEFAULT_ADMIN_PASSWORD = "Admin@123";
    static final String DEFAULT_ADMIN_EMAIL = "admin@healthpatient.app";

    private static DbHelper instance;

    public static synchronized DbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Needed for ON DELETE CASCADE to work.
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE patient(" +
                "patient_id INTEGER PRIMARY KEY UNIQUE," +
                "patient_name TEXT," +
                "pnumber TEXT," +
                "password TEXT," +
                "email TEXT)");

        db.execSQL("CREATE TABLE doctor(doctor_id INTEGER PRIMARY KEY UNIQUE," +
                "doctor_name TEXT," +
                "email TEXT," +
                "pnumber TEXT," +
                "schedule TEXT," +
                "speciality TEXT," +
                "consult_fee TEXT," +
                "password TEXT," +
                "dep_id INTEGER NOT NULL," +
                "FOREIGN KEY (dep_id) REFERENCES department(dep_id) ON UPDATE CASCADE ON DELETE CASCADE )");

        db.execSQL("CREATE TABLE admin (admin_id INTEGER PRIMARY KEY UNIQUE," +
                "admin_name TEXT," +
                "pnumber TEXT," +
                "password TEXT," +
                "email TEXT)");

        db.execSQL("CREATE TABLE department(dep_id INTEGER PRIMARY KEY UNIQUE," +
                "dep_name TEXT)");

        db.execSQL("CREATE TABLE appointment(appointment_id INTEGER PRIMARY KEY UNIQUE," +
                "time TIME," +
                "date DATE," +
                "patient_id INTEGER NOT NULL," +
                "doctor_id INTEGER NOT NULL," +
                "FOREIGN KEY (doctor_id) REFERENCES doctor(doctor_id) ON UPDATE CASCADE ON DELETE CASCADE," +
                "FOREIGN KEY (patient_id) REFERENCES patient(patient_id) ON UPDATE CASCADE ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE patient_history(patient_history_id INTEGER PRIMARY KEY UNIQUE," +
                "patient_id INTEGER NOT NULL," +
                "doctor_id INTEGER NOT NULL," +
                "medication_id INTEGER NOT NULL," +
                "lab_test_id INTEGER NOT NULL," +
                "FOREIGN KEY (doctor_id) REFERENCES doctor(doctor_id) ON UPDATE CASCADE ON DELETE CASCADE," +
                "FOREIGN KEY (patient_id) REFERENCES patient(patient_id) ON UPDATE CASCADE ON DELETE CASCADE, " +
                "FOREIGN KEY (medication_id) REFERENCES medication(medication_id) ON UPDATE CASCADE ON DELETE CASCADE," +
                "FOREIGN KEY (lab_test_id) REFERENCES lab_test(lab_test_id) ON UPDATE CASCADE ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE medication(medication_id INTEGER PRIMARY KEY UNIQUE, " +
                "medication_detail TEXT," +
                "medical_history TEXT," +
                "current_condition TEXT," +
                " prescription_date DATE," +
                "patient_id INTEGER NOT NULL," +
                "doctor_id INTEGER NOT NULL," +
                "lab_test_id INTEGER NOT NULL," +
                "FOREIGN KEY (doctor_id) REFERENCES doctor(doctor_id) ON UPDATE CASCADE ON DELETE CASCADE," +
                "FOREIGN KEY (patient_id) REFERENCES patient(patient_id) ON UPDATE CASCADE ON DELETE CASCADE," +
                "FOREIGN KEY (lab_test_id) REFERENCES lab_test(lab_test_id) ON UPDATE CASCADE ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE lab_test(lab_test_id INTEGER PRIMARY KEY UNIQUE," +
                "test_name TEXT," +
                "test_description TEXT)");

        db.execSQL("CREATE TABLE lab_result(lab_result_id INTEGER PRIMARY KEY AUTOINCREMENT UNIQUE, " +
                "lab_result_details TEXT," +
                "lab_result_date DATE," +
                "patient_id INTEGER NOT NULL," +
                "doctor_id INTEGER NOT NULL," +
                "lab_test_id INTEGER NOT NULL," +
                "FOREIGN KEY (doctor_id) REFERENCES doctor(doctor_id) ON UPDATE CASCADE ON DELETE CASCADE," +
                "FOREIGN KEY (patient_id) REFERENCES patient(patient_id) ON UPDATE CASCADE ON DELETE CASCADE," +
                "FOREIGN KEY (lab_test_id) REFERENCES lab_test(lab_test_id) ON UPDATE CASCADE ON DELETE CASCADE)");

        ensureDefaultAdmin(db);
    }

    /** Upgrades keep existing data. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE medication ADD COLUMN medical_history TEXT");
            db.execSQL("ALTER TABLE medication ADD COLUMN current_condition TEXT");
            ensureDefaultAdmin(db);
        }
    }

    /** Adds the default admin if there's no admin yet. */
    private static void ensureDefaultAdmin(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("SELECT 1 FROM admin LIMIT 1", null)) {
            if (c.moveToFirst()) {
                return;
            }
        }
        for (String table : new String[]{"patient", "doctor"}) {
            try (Cursor c = db.rawQuery("SELECT 1 FROM " + table + " WHERE " + table
                    + "_name = ? COLLATE NOCASE", new String[]{DEFAULT_ADMIN_NAME})) {
                if (c.moveToFirst()) {
                    return;
                }
            }
        }
        ContentValues cv = new ContentValues();
        cv.put("admin_name", DEFAULT_ADMIN_NAME);
        cv.put("email", DEFAULT_ADMIN_EMAIL);
        cv.put("password", PasswordUtils.hash(DEFAULT_ADMIN_PASSWORD));
        db.insert("admin", null, cv);
    }

    /** True if the admin still has the default password. */
    public boolean usesDefaultAdminPassword(long adminId) {
        try (Cursor c = query("SELECT password FROM admin WHERE admin_id = ?", adminId)) {
            return c.moveToFirst() && PasswordUtils.matches(DEFAULT_ADMIN_PASSWORD, c.getString(0));
        }
    }

    // Query helpers

    /** Read query. Caller closes the cursor. */
    public Cursor query(String sql, Object... args) {
        return getReadableDatabase().rawQuery(sql, toStrings(args));
    }

    /** First column of the first row, or -1. */
    public long findId(String sql, Object... args) {
        try (Cursor cursor = query(sql, args)) {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getLong(0);
            }
            return -1;
        }
    }

    public boolean exists(String sql, Object... args) {
        try (Cursor cursor = query(sql, args)) {
            return cursor.moveToFirst();
        }
    }

    public int count(String sql, Object... args) {
        try (Cursor cursor = query(sql, args)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    /** Usernames must be unique across patients, doctors and admins. */
    public boolean isUsernameTaken(String name, @Nullable String ignoreTable, long ignoreId) {
        String[][] accounts = {
                {"patient", "patient_id", "patient_name"},
                {"doctor", "doctor_id", "doctor_name"},
                {"admin", "admin_id", "admin_name"},
        };
        for (String[] account : accounts) {
            String table = account[0];
            List<Object> args = new ArrayList<>(Arrays.asList((Object) name));
            String sql = "SELECT 1 FROM " + table + " WHERE " + account[2] + " = ? COLLATE NOCASE";
            if (table.equals(ignoreTable)) {
                sql += " AND " + account[1] + " != ?";
                args.add(ignoreId);
            }
            if (exists(sql, args.toArray())) {
                return true;
            }
        }
        return false;
    }

    private static String[] toStrings(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        String[] out = new String[args.length];
        for (int i = 0; i < args.length; i++) {
            out[i] = args[i] == null ? null : String.valueOf(args[i]);
        }
        return out;
    }
}
