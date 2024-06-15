package com.example.healthpatient;

import android.content.Intent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputLayout;

/** Base for every screen: top bar, log out menu and list helpers. */
public abstract class BaseActivity extends AppCompatActivity {
    private static final int MENU_LOG_OUT = 1;
    private static final int MENU_CHANGE_PASSWORD = 2;

    /** Home screens turn this off. */
    protected boolean showsUpButton() {
        return true;
    }

    /** Login hides the top bar. */
    protected boolean showsActionBar() {
        return true;
    }

    /** Home screens show log out. */
    protected boolean showsLogOut() {
        return false;
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        ActionBar bar = getSupportActionBar();
        if (bar == null) {
            return;
        }
        if (showsActionBar()) {
            bar.setDisplayHomeAsUpEnabled(showsUpButton());
        } else {
            bar.hide();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (showsLogOut()) {
            MenuItem item = menu.add(Menu.NONE, MENU_LOG_OUT, Menu.NONE, "Log out");
            item.setIcon(R.drawable.ic_logout);
            item.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
            menu.add(Menu.NONE, MENU_CHANGE_PASSWORD, Menu.NONE, "Change password")
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        }
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_LOG_OUT) {
            Session.confirmLogOut(this);
            return true;
        }
        if (item.getItemId() == MENU_CHANGE_PASSWORD) {
            startActivity(new Intent(this, ChangePasswordActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // Home screen helpers

    private static final int[] STAT_VALUE_IDS = {R.id.stat1Value, R.id.stat2Value, R.id.stat3Value};
    private static final int[] STAT_LABEL_IDS = {R.id.stat1Label, R.id.stat2Label, R.id.stat3Label};

    /** Fills the home header. */
    protected void setUpHomeHeader(String displayName, String roleLabel) {
        ((TextView) findViewById(R.id.headerAvatar)).setText(FormUtils.initials(displayName));
        ((TextView) findViewById(R.id.headerGreeting)).setText(FormUtils.greeting());
        ((TextView) findViewById(R.id.welcomeText)).setText(displayName);
        ((TextView) findViewById(R.id.headerRole)).setText(roleLabel);
    }

    /** Sets a header stat (slot 0-2). */
    protected void setHeaderStat(int slot, int value, String label) {
        ((TextView) findViewById(STAT_VALUE_IDS[slot])).setText(String.valueOf(value));
        ((TextView) findViewById(STAT_LABEL_IDS[slot])).setText(label);
    }

    /** Makes a home tile open another screen. */
    protected void openOnClick(int tileId, Class<?> screen) {
        findViewById(tileId).setOnClickListener(v -> startActivity(new Intent(this, screen)));
    }

    // List screen helpers

    /** Sets up the list. Pass null for rows that can't be tapped. */
    protected RowAdapter setUpList(@Nullable RowAdapter.OnRowClickListener onRowClick) {
        RowAdapter adapter = new RowAdapter(onRowClick);
        RecyclerView list = findViewById(R.id.recyclerView);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        return adapter;
    }

    /** Shows the search box. */
    protected EditText setUpSearch(String hint, FormUtils.TextListener onSearch) {
        TextInputLayout layout = findViewById(R.id.searchLayout);
        layout.setVisibility(View.VISIBLE);
        layout.setHint(hint);
        EditText field = findViewById(R.id.searchField);
        FormUtils.onTextChanged(field, onSearch);
        return field;
    }

    /** Shows the add button above the list. */
    protected void setUpAddButton(String text, View.OnClickListener onClick) {
        Button button = findViewById(R.id.addNewButton);
        button.setVisibility(View.VISIBLE);
        button.setText(text);
        button.setOnClickListener(onClick);
    }

    /** Help text above the list. */
    protected void setListHint(String text) {
        TextView hint = findViewById(R.id.listHint);
        hint.setText(text);
        hint.setVisibility(View.VISIBLE);
    }

    /** Message shown when the list is empty. */
    protected void showEmptyState(int count, String message) {
        View emptyState = findViewById(R.id.emptyState);
        if (emptyState == null) {
            return;
        }
        ((TextView) findViewById(R.id.emptyView)).setText(message);
        emptyState.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }
}
