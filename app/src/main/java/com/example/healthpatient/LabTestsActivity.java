package com.example.healthpatient;

import android.content.Intent;
import android.os.Bundle;

public class LabTestsActivity extends BaseActivity {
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

        setUpAddButton("Add lab test", v ->
                startActivity(new Intent(this, AddLabTestActivity.class)));
        adapter = setUpList(row -> {
            Intent intent = new Intent(this, EditLabTestActivity.class);
            intent.putExtra(EditLabTestActivity.EXTRA_ID, row.getLong("lab_test_id"));
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        int count = adapter.load(db.query(
                "SELECT lab_test_id, test_name AS title, test_description AS line1, "
                        + "'ID ' || lab_test_id AS badge "
                        + "FROM lab_test ORDER BY test_name COLLATE NOCASE"));
        showEmptyState(count, "No lab tests yet.\nAdd some so doctors can order them.");
    }
}
