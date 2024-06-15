package com.example.healthpatient;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Checks the password rules and hashing. These run on your computer (no phone needed):
 * right-click this file in Android Studio and pick "Run", or run ./gradlew test
 */
public class PasswordUtilsTest {

    @Test
    public void hashedPasswordMatchesOnlyTheRightPassword() {
        String stored = PasswordUtils.hash("Secret#123");

        assertTrue(PasswordUtils.matches("Secret#123", stored));
        assertFalse(PasswordUtils.matches("secret#123", stored));
        assertFalse(PasswordUtils.matches("", stored));
    }

    @Test
    public void samePasswordGetsADifferentHashEachTime() {
        // Random salt - so two people with the same password don't end up with the same hash.
        assertNotEquals(PasswordUtils.hash("Secret#123"), PasswordUtils.hash("Secret#123"));
    }

    @Test
    public void hashNeverContainsThePlainPassword() {
        String stored = PasswordUtils.hash("Secret#123");
        assertTrue(PasswordUtils.isHashed(stored));
        assertFalse(stored.contains("Secret#123"));
    }

    @Test
    public void oldPlainTextPasswordsStillWork() {
        // Accounts made before hashing was added are stored as plain text.
        assertFalse(PasswordUtils.isHashed("oldpass1!"));
        assertTrue(PasswordUtils.matches("oldpass1!", "oldpass1!"));
        assertFalse(PasswordUtils.matches("wrong", "oldpass1!"));
    }

    @Test
    public void nullOrBrokenStoredValueNeverMatches() {
        assertFalse(PasswordUtils.matches("anything", null));
        assertFalse(PasswordUtils.matches("anything", "pbkdf2$broken"));
    }

    @Test
    public void strongPasswordIsAccepted() {
        assertNull(PasswordUtils.strengthProblem("Secret#123"));
    }

    @Test
    public void weakPasswordsAreRejected() {
        assertNotNull("too short", PasswordUtils.strengthProblem("Ab1!"));
        assertNotNull("no symbol", PasswordUtils.strengthProblem("Secret1234"));
        assertNotNull("no number", PasswordUtils.strengthProblem("Secret####"));
        assertNotNull("no letter", PasswordUtils.strengthProblem("12345678#"));
    }

    @Test
    public void lengthRuleIsExactlyEightCharacters() {
        assertNotNull(PasswordUtils.strengthProblem("Abc12#7"));   // 7 characters
        assertNull(PasswordUtils.strengthProblem("Abc12#78"));     // 8 characters
        assertEquals("Needs to be at least 8 characters long.",
                PasswordUtils.strengthProblem("Ab1#"));
    }
}
