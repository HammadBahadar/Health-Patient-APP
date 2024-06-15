package com.example.healthpatient;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FormUtilsTest {

    @Test
    public void initialsUseFirstAndLastName() {
        assertEquals("AK", FormUtils.initials("Ali Khan"));
        assertEquals("AK", FormUtils.initials("ali raza khan"));
    }

    @Test
    public void initialsOfSingleName() {
        assertEquals("S", FormUtils.initials("sara"));
    }

    @Test
    public void initialsSkipDoctorTitle() {
        assertEquals("SA", FormUtils.initials("Dr. Sara Ahmed"));
        assertEquals("S", FormUtils.initials("dr sara"));
    }

    @Test
    public void initialsOfEmptyName() {
        assertEquals("?", FormUtils.initials(""));
        assertEquals("?", FormUtils.initials(null));
        assertEquals("?", FormUtils.initials("   "));
    }
}
