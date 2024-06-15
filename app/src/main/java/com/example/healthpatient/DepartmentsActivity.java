package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;

public class DepartmentsActivity extends BaseActivity {
    private DbHelper db;
    private RowAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this, Session.ROLE_ADMIN)) {
            return;
        }
        setContentView(R.layout.screen_list);
        db = DbHelper.getInstance(this);

        setUpAddButton("Add department", v ->
                startActivity(new Intent(this, AddDepartmentActivity.class)));
        adapter = setUpList(row -> {
            Intent intent = new Intent(this, EditDepartmentActivity.class);
            intent.putExtra(EditDepartmentActivity.EXTRA_ID, row.getLong("dep_id"));
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload so changes show up.
        int count = adapter.load(db.query(
                "SELECT dep_id, dep_name AS title, "
                        + "(SELECT COUNT(*) FROM doctor d WHERE d.dep_id = department.dep_id) "
                        + "  || ' doctor(s)' AS line1, "
                        + "'ID ' || dep_id AS badge "
                        + "FROM department ORDER BY dep_name COLLATE NOCASE"));
        showEmptyState(count, "No departments yet.\nTap \"Add department\" to create the first one.");
    }
}
