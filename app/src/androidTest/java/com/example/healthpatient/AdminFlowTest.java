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

/** An admin posting a lab result and adding a department. */
@RunWith(AndroidJUnit4.class)
public class AdminFlowTest {
    private ActivityScenario<LoginActivity> scenario;

    @Before
    public void setUp() {
        TestData.reset();
        TestData.seedBasics();
        TestData.addPrescription();
        scenario = ActivityScenario.launch(LoginActivity.class);
        TestData.logIn(TestData.ADMIN, TestData.PASSWORD);
    }

    @After
    public void tearDown() {
        scenario.close();
        TestData.finishAllActivities();
    }

    @Test
    public void postALabResult() {
        // The seeded prescription ordered one lab test, so one result is due.
        onView(withId(R.id.stat3Value)).check(matches(withText("1")));

        onView(withId(R.id.adminPost)).perform(scrollTo(), click());
        onView(withText("Pending")).check(matches(isDisplayed()));
        onView(withText(TestData.LAB_TEST)).perform(click());

        onView(withId(R.id.labResult)).perform(scrollTo(), replaceText("All values normal"));
        closeSoftKeyboard();
        onView(withId(R.id.postLRButton)).perform(scrollTo(), click());

        // Back on the list, the same test now says its result is in.
        onView(withText("Result in")).check(matches(isDisplayed()));
        assertEquals(1, TestData.db().count("SELECT COUNT(*) FROM lab_result"));
    }

    @Test
    public void addADepartment() {
        onView(withId(R.id.adminDepartment)).perform(scrollTo(), click());
        onView(withId(R.id.addNewButton)).perform(click());
        onView(withId(R.id.depId)).perform(scrollTo(), replaceText("20"));
        onView(withId(R.id.depName)).perform(scrollTo(), replaceText("Dermatology"));
        closeSoftKeyboard();
        onView(withId(R.id.addDepButton)).perform(scrollTo(), click());

        assertEquals(1, TestData.db().count(
                "SELECT COUNT(*) FROM department WHERE dep_name = ?", "Dermatology"));
    }
}
