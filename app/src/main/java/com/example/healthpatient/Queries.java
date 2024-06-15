package com.example.healthpatient;

/** Shared SQL snippets. */
final class Queries {
    private Queries() {
    }

    /** Does this prescription have a result? Needs medication as "m". */
    static final String HAS_RESULT =
            "EXISTS (SELECT 1 FROM lab_result r WHERE r.patient_id = m.patient_id "
                    + "AND r.doctor_id = m.doctor_id AND r.lab_test_id = m.lab_test_id)";

    /** Latest result text, or NULL. Needs medication as "m". */
    static final String LATEST_RESULT =
            "(SELECT r.lab_result_details FROM lab_result r WHERE r.patient_id = m.patient_id "
                    + "AND r.doctor_id = m.doctor_id AND r.lab_test_id = m.lab_test_id "
                    + "ORDER BY r.lab_result_id DESC LIMIT 1)";

    /** "Pending" / "Result in" badge. */
    static final String RESULT_BADGE =
            "CASE WHEN " + HAS_RESULT + " THEN 'Result in' ELSE 'Pending' END";

    /** Lab tests still waiting for a result. */
    static final String COUNT_RESULTS_WAITING =
            "SELECT COUNT(*) FROM medication m WHERE NOT " + HAS_RESULT;

    /** "Today" / "Upcoming" / "Past" badge. Binds today twice. */
    static final String APPOINTMENT_BADGE =
            "CASE WHEN a.date = ? THEN 'Today' WHEN a.date > ? THEN 'Upcoming' ELSE 'Past' END";
}
