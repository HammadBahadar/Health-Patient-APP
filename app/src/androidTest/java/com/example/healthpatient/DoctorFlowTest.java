package com.example.healthpatient;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** A doctor opening today's appointment and writing a prescription. */
@RunWith(AndroidJUnit4.class)
public class DoctorFlowTest {
    private ActivityScenario<LoginActivity> scenario;

    @Before
    public void setUp() {
        TestData.reset();
        TestData.seedBasics();
        TestData.addAppointment(TestData.patientId(), FormUtils.today(), "23:59");
        scenario = ActivityScenario.launch(LoginActivity.class);
        TestData.logIn(TestData.DOCTOR, TestData.PASSWORD);
    }

    @After
    public void tearDown() {
        scenario.close();
        TestData.finishAllActivities();
    }

    @Test
    public void homeShowsTodaysPatient() {
        onView(withId(R.id.stat1Value)).check(matches(withText("1")));
        onView(withId(R.id.statsText))
                .check(matches(withText("You have 1 patient(s) to see today.")));
    }

    @Test
    public void writeAPrescription() {
        onView(withId(R.id.viewBookAppointment)).perform(scrollTo(), click());
        onView(withText("Today")).check(matches(isDisplayed()));
        onView(withText(TestData.PATIENT)).perform(click());

        onView(withId(R.id.medicalHistory)).perform(scrollTo(), replaceText("Asthma since childhood"));
        onView(withId(R.id.currentCondition)).perform(scrollTo(), replaceText("Seasonal flu"));
        onView(withId(R.id.doPrescription)).perform(scrollTo(), replaceText("Paracetamol twice a day"));
        closeSoftKeyboard();
        onView(withId(R.id.enterMedicationButton)).perform(scrollTo(), click());

        assertEquals(1, TestData.db().count(
                "SELECT COUNT(*) FROM medication WHERE patient_id = ? AND doctor_id = ? AND lab_test_id = ? "
                        + "AND medical_history = ? AND current_condition = ?",
                TestData.patientId(), TestData.doctorId(), TestData.labTestId(),
                "Asthma since childhood", "Seasonal flu"));
    }

    @Test
    public void previousRecordsShowEarlierConsultations() {
        TestData.addPrescription();
        onView(withId(R.id.viewBookAppointment)).perform(scrollTo(), click());
        onView(withText(TestData.PATIENT)).perform(click());
        onView(withId(R.id.viewPatientRecords)).perform(scrollTo(), click());

        onView(withText("Medication: Paracetamol twice a day")).check(matches(isDisplayed()));
    }

    @Test
    public void emptyPrescriptionIsNotSaved() {
        onView(withId(R.id.viewBookAppointment)).perform(scrollTo(), click());
        onView(withText(TestData.PATIENT)).perform(click());
        onView(withId(R.id.enterMedicationButton)).perform(scrollTo(), click());

        onView(withText("This field is required")).check(matches(isDisplayed()));
        assertEquals(0, TestData.db().count("SELECT COUNT(*) FROM medication"));
    }
}
