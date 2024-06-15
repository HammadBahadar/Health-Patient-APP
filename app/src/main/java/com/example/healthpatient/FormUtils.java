package com.example.healthpatient;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.database.Cursor;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.ViewParent;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Small form helpers. */
final class FormUtils {
    static final String DATE_FORMAT = "yyyy-MM-dd";
    static final String TIME_FORMAT = "HH:mm";

    private FormUtils() {
    }

    static void toast(Context context, String message) {
        Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    static String text(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    /** Shows an error under a field, or clears it with null. */
    static void setError(EditText field, @Nullable String message) {
        ViewParent parent = field.getParent();
        while (parent != null && !(parent instanceof TextInputLayout)) {
            parent = parent.getParent();
        }
        if (parent != null) {
            ((TextInputLayout) parent).setError(message);
        } else {
            field.setError(message);
        }
        if (message != null) {
            field.requestFocus();
        }
    }

    /** Flags empty fields. True if any were empty. */
    static boolean anyEmpty(EditText... fields) {
        boolean missing = false;
        for (int i = fields.length - 1; i >= 0; i--) {
            EditText field = fields[i];
            if (text(field).isEmpty()) {
                setError(field, "This field is required");
                missing = true;
            } else {
                setError(field, null);
            }
        }
        return missing;
    }

    /** Positive number, or null with an error. */
    @Nullable
    static Integer positiveInt(EditText field) {
        try {
            int value = Integer.parseInt(text(field));
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // falls through to the error below
        }
        setError(field, "Enter a number bigger than 0");
        return null;
    }

    static boolean isValidEmail(String email) {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    static void clear(EditText... fields) {
        for (EditText field : fields) {
            field.setText("");
            setError(field, null);
        }
    }

    /** Makes a field read-only. */
    static void lock(EditText field) {
        field.setFocusable(false);
        field.setFocusableInTouchMode(false);
        field.setCursorVisible(false);
        field.setKeyListener(null);
    }

    /** "Ali Khan" -> "AK". */
    static String initials(String name) {
        String cleaned = name == null ? "" : name.replaceFirst("(?i)^dr\\.?\\s+", "").trim();
        if (cleaned.isEmpty()) {
            return "?";
        }
        String[] parts = cleaned.split("\\s+");
        String result = parts[0].substring(0, 1);
        if (parts.length > 1) {
            result += parts[parts.length - 1].substring(0, 1);
        }
        return result.toUpperCase(Locale.US);
    }

    /** Good morning / afternoon / evening. */
    static String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) {
            return "Good morning";
        }
        return hour < 17 ? "Good afternoon" : "Good evening";
    }

    static String today() {
        return new SimpleDateFormat(DATE_FORMAT, Locale.US).format(new Date());
    }

    /** Date picker field, saved as yyyy-MM-dd. */
    static void useDatePicker(EditText field, boolean allowPastDates) {
        lock(field);
        field.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            Date current = parse(text(field), DATE_FORMAT);
            if (current != null) {
                cal.setTime(current);
            }
            DatePickerDialog dialog = new DatePickerDialog(field.getContext(),
                    (picker, year, month, day) -> {
                        field.setText(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day));
                        setError(field, null);
                    },
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            if (!allowPastDates) {
                dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            }
            dialog.show();
        });
    }

    /** Time picker field, saved as HH:mm. */
    static void useTimePicker(EditText field) {
        lock(field);
        field.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            Date current = parse(text(field), TIME_FORMAT);
            if (current != null) {
                cal.setTime(current);
            }
            new TimePickerDialog(field.getContext(),
                    (picker, hour, minute) -> {
                        field.setText(String.format(Locale.US, "%02d:%02d", hour, minute));
                        setError(field, null);
                    },
                    cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
        });
    }

    /** Calls back on every text change. */
    static void onTextChanged(EditText field, TextListener listener) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                listener.onText(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    interface TextListener {
        void onText(String text);
    }

    // Spinners

    /** Spinner item with its database id. */
    static final class Option {
        final long id;
        final String label;

        Option(long id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Fills a spinner from (id, label) rows. Returns the count. */
    static int fillSpinner(Spinner spinner, Cursor cursor) {
        List<Option> options = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                options.add(new Option(cursor.getLong(0), cursor.getString(1)));
            }
        } finally {
            cursor.close();
        }
        ArrayAdapter<Option> adapter = new ArrayAdapter<>(spinner.getContext(),
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return options.size();
    }

    static long selectedId(Spinner spinner) {
        Object item = spinner.getSelectedItem();
        return item instanceof Option ? ((Option) item).id : -1;
    }

    static void selectId(Spinner spinner, long id) {
        for (int i = 0; i < spinner.getCount(); i++) {
            Object item = spinner.getItemAtPosition(i);
            if (item instanceof Option && ((Option) item).id == id) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    @Nullable
    private static Date parse(String value, String pattern) {
        if (value.isEmpty()) {
            return null;
        }
        try {
            return new SimpleDateFormat(pattern, Locale.US).parse(value);
        } catch (ParseException e) {
            return null;
        }
    }
}
