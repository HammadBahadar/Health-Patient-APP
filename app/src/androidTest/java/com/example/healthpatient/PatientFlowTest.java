package com.example.healthpatient;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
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

/** A patient finding a doctor, booking, and seeing it under "My appointments". */
@RunWith(AndroidJUnit4.class)
public class PatientFlowTest {
    private ActivityScenario<LoginActivity> scenario;

    @Before
    public void setUp() {
        TestData.reset();
        TestData.seedBasics();
        scenario = ActivityScenario.launch(LoginActivity.class);
        TestData.logIn(TestData.PATIENT, TestData.PASSWORD);
    }

    @After
    public void tearDown() {
        scenario.close();
        TestData.finishAllActivities();
    }

    @Test
    public void bookAnAppointment() {
        String date = TestData.tomorrow();
        openBookingForm();

        // Fill directly to skip the pickers.
        onView(withId(R.id.appointDate)).perform(scrollTo(), replaceText(date));
        onView(withId(R.id.appointTime)).perform(scrollTo(), replaceText("10:30"));
        onView(withId(R.id.bookAppointButton)).perform(scrollTo(), click());

        assertEquals(1, TestData.db().count(
                "SELECT COUNT(*) FROM appointment WHERE patient_id = ? AND date = ? AND time = ?",
                TestData.patientId(), date, "10:30"));

        // Back to home, then check.
        pressBack();
        onView(withId(R.id.stat1Value)).check(matches(withText("1")));
        onView(withId(R.id.myAppointments)).perform(scrollTo(), click());
        onView(withText(date + " at 10:30")).check(matches(isDisplayed()));
        onView(withText("Upcoming")).check(matches(isDisplayed()));
    }

    @Test
    public void cannotDoubleBookADoctor() {
        String date = TestData.tomorrow();
        TestData.addAppointment(TestData.patientId(), date, "10:30");
        openBookingForm();

        onView(withId(R.id.appointDate)).perform(scrollTo(), replaceText(date));
        onView(withId(R.id.appointTime)).perform(scrollTo(), replaceText("10:30"));
        onView(withId(R.id.bookAppointButton)).perform(scrollTo(), click());

        onView(withText("Dr. " + TestData.DOCTOR + " is already booked then - try another time"))
                .check(matches(isDisplayed()));
        assertEquals(1, TestData.db().count("SELECT COUNT(*) FROM appointment"));
    }

    @Test
    public void searchWithNoMatchShowsFriendlyMessage() {
        onView(withId(R.id.appointment)).perform(scrollTo(), click());
        onView(withId(R.id.searchField)).perform(replaceText("dentist"));
        onView(withId(R.id.emptyState)).check(matches(isDisplayed()));
    }

    private void openBookingForm() {
        onView(withId(R.id.appointment)).perform(scrollTo(), click());
        onView(withText("Dr. " + TestData.DOCTOR)).perform(click());
    }
}
