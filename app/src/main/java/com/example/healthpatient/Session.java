package com.example.healthpatient;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Who's logged in. */
final class Session {
    static final String ROLE_PATIENT = "patient";
    static final String ROLE_DOCTOR = "doctor";
    static final String ROLE_ADMIN = "admin";

    private static final String PREFS = "shared_prefs";
    private static final String KEY_ROLE = "session_role";
    private static final String KEY_ID = "session_user_id";
    private static final String KEY_NAME = "session_user_name";

    private Session() {
    }

    static void start(Context context, String role, long userId, String userName) {
        prefs(context).edit()
                .putString(KEY_ROLE, role)
                .putLong(KEY_ID, userId)
                .putString(KEY_NAME, userName)
                .apply();
    }

    static void clear(Context context) {
        prefs(context).edit().remove(KEY_ROLE).remove(KEY_ID).remove(KEY_NAME).apply();
    }

    static String role(Context context) {
        return prefs(context).getString(KEY_ROLE, "");
    }

    static long userId(Context context) {
        return prefs(context).getLong(KEY_ID, -1);
    }

    static String userName(Context context) {
        return prefs(context).getString(KEY_NAME, "");
    }

    /** Sends the user to login if the role doesn't match. */
    static boolean require(AppCompatActivity activity, String role) {
        if (role.equals(role(activity)) && userId(activity) != -1) {
            return true;
        }
        return bounceToLogin(activity);
    }

    /** Like require(), for any logged-in user. */
    static boolean requireAnyUser(AppCompatActivity activity) {
        String role = role(activity);
        boolean knownRole = ROLE_PATIENT.equals(role) || ROLE_DOCTOR.equals(role)
                || ROLE_ADMIN.equals(role);
        if (knownRole && userId(activity) != -1) {
            return true;
        }
        return bounceToLogin(activity);
    }

    private static boolean bounceToLogin(AppCompatActivity activity) {
        FormUtils.toast(activity, "Your session ended - please log in again.");
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        activity.finish();
        return false;
    }

    /** Back on a home screen asks to log out. */
    static void askToLogOutOnBack(AppCompatActivity activity) {
        activity.getOnBackPressedDispatcher().addCallback(activity, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmLogOut(activity);
            }
        });
    }

    /** Confirms, then logs out. */
    static void confirmLogOut(AppCompatActivity activity) {
        new AlertDialog.Builder(activity)
                .setTitle("Log out?")
                .setMessage("You'll need to log in again to get back here.")
                .setPositiveButton("Log out", (dialog, which) -> {
                    clear(activity);
                    Intent intent = new Intent(activity, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    activity.startActivity(intent);
                    activity.finish();
                })
                .setNegativeButton("Stay", null)
                .show();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
