package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;

/** List of admins. You can't remove yourself. */
public class AdminsActivity extends BaseActivity {
    private DbHelper db;
    private RowAdapter adapter;
    private long myId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.screen_list);
        db = DbHelper.getInstance(this);
        myId = Session.userId(this);

        setListHint("Tap an admin to reset their password or remove them.");
        setUpAddButton("Add admin", v ->
                startActivity(new Intent(this, AddAdminActivity.class)));
        adapter = setUpList(this::showOptions);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        // Your own account first, tagged "You".
        adapter.load(db.query(
                "SELECT admin_id, admin_name, admin_name AS title, email AS line1, "
                        + "CASE WHEN admin_id = ? THEN 'You' END AS badge "
                        + "FROM admin "
                        + "ORDER BY admin_id = ? DESC, admin_name COLLATE NOCASE",
                myId, myId));
    }

    private void showOptions(RowAdapter.Row row) {
        long adminId = row.getLong("admin_id");
        String name = row.get("admin_name");

        if (adminId == myId) {
            FormUtils.toast(this, "This is your own account. Use Change password in the ⋮ menu on the home screen. "
                    + "(And you can't remove yourself - ask another admin.)");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(name)
                .setItems(new CharSequence[]{"Reset password", "Remove admin"}, (dialog, which) -> {
                    if (which == 0) {
                        startActivity(ResetPasswordActivity.intent(
                                this, ResetPasswordActivity.ACCOUNT_ADMIN, adminId));
                    } else {
                        confirmRemove(adminId, name);
                    }
                })
                .show();
    }

    private void confirmRemove(long adminId, String name) {
        new AlertDialog.Builder(this)
                .setTitle("Remove " + name + "?")
                .setMessage(name + " won't be able to log in as an admin anymore. "
                        + "Their account is deleted for good, so you'd have to add them again.")
                .setPositiveButton("Remove", (dialog, which) -> {
                    db.getWritableDatabase().delete("admin", "admin_id = ?",
                            new String[]{String.valueOf(adminId)});
                    FormUtils.toast(this, name + " is no longer an admin.");
                    load();
                })
                .setNegativeButton("Keep", null)
                .show();
    }
}
