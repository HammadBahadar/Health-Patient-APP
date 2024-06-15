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

/** Logging in, wrong passwords and signing up. */
@RunWith(AndroidJUnit4.class)
public class LoginTest {
    private ActivityScenario<LoginActivity> scenario;

    @Before
    public void setUp() {
        TestData.reset();
        TestData.seedBasics();
        scenario = ActivityScenario.launch(LoginActivity.class);
    }

    @After
    public void tearDown() {
        scenario.close();
        TestData.finishAllActivities();
    }

    @Test
    public void wrongPasswordShowsAnError() {
        TestData.logIn(TestData.PATIENT, "nope");
        onView(withText("Incorrect username or password")).check(matches(isDisplayed()));
    }

    @Test
    public void missingPasswordIsFlagged() {
        onView(withId(R.id.loginUsername)).perform(scrollTo(), replaceText(TestData.PATIENT));
        closeSoftKeyboard();
        onView(withId(R.id.loginButton)).perform(scrollTo(), click());
        onView(withText("This field is required")).check(matches(isDisplayed()));
    }

    @Test
    public void patientLandsOnPatientHome() {
        TestData.logIn(TestData.PATIENT, TestData.PASSWORD);
        onView(withId(R.id.welcomeText)).check(matches(withText(TestData.PATIENT)));
        onView(withId(R.id.headerRole)).check(matches(withText("Patient")));
        onView(withId(R.id.headerAvatar)).check(matches(withText("A")));
    }

    @Test
    public void doctorLandsOnDoctorHome() {
        TestData.logIn(TestData.DOCTOR, TestData.PASSWORD);
        onView(withId(R.id.welcomeText)).check(matches(withText("Dr. " + TestData.DOCTOR)));
        onView(withId(R.id.headerRole)).check(matches(withText("Doctor")));
    }

    @Test
    public void adminLandsOnAdminHome() {
        TestData.logIn(TestData.ADMIN, TestData.PASSWORD);
        onView(withId(R.id.headerRole)).check(matches(withText("Admin")));
        // One doctor and one patient were seeded.
        onView(withId(R.id.stat1Value)).check(matches(withText("1")));
        onView(withId(R.id.stat2Value)).check(matches(withText("1")));
    }

    @Test
    public void newPatientCanSignUpAndLogIn() {
        fillSignUp("bilal", "bilal@mail.test", "Str0ng!pass");

        assertEquals(1, TestData.db().count(
                "SELECT COUNT(*) FROM patient WHERE patient_name = ?", "bilal"));

        // Sign-up returns to login.
        TestData.logIn("bilal", "Str0ng!pass");
        onView(withId(R.id.welcomeText)).check(matches(withText("bilal")));
    }

    @Test
    public void weakPasswordIsRejectedAtSignUp() {
        fillSignUp("bilal", "bilal@mail.test", "short");

        onView(withText("Needs to be at least 8 characters long.")).check(matches(isDisplayed()));
        assertEquals(0, TestData.db().count(
                "SELECT COUNT(*) FROM patient WHERE patient_name = ?", "bilal"));
    }

    @Test
    public void takenUsernameIsRejectedAtSignUp() {
        fillSignUp(TestData.DOCTOR, "someone@mail.test", "Str0ng!pass");
        onView(withText("This username is already taken")).check(matches(isDisplayed()));
    }

    private void fillSignUp(String username, String email, String password) {
        onView(withId(R.id.signUpPatient)).perform(scrollTo(), click());
        onView(withId(R.id.registerUsername)).perform(scrollTo(), replaceText(username));
        onView(withId(R.id.registerEmail)).perform(scrollTo(), replaceText(email));
        onView(withId(R.id.registerPassword)).perform(scrollTo(), replaceText(password));
        onView(withId(R.id.registerConfirmationPassword)).perform(scrollTo(), replaceText(password));
        closeSoftKeyboard();
        onView(withId(R.id.registerButton)).perform(scrollTo(), click());
    }
}
