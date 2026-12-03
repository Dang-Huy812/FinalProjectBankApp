package com.example.finalprojectbankapp.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OtpHasherTest {

    @Test
    public void hash_matchesKnownSha256Vector() {
        // Vector chuẩn của SHA-256: băm chuỗi "abc" (salt rỗng).
        String expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        assertEquals(expected, OtpHasher.hash("", "abc"));
    }

    @Test
    public void hash_concatenatesSaltBeforeCode() {
        // salt "ab" + mã "c" phải cho cùng kết quả với chuỗi "abc".
        assertEquals(OtpHasher.hash("", "abc"), OtpHasher.hash("ab", "c"));
    }

    @Test
    public void hash_has64LowercaseHexCharacters() {
        String hashValue = OtpHasher.hash("somesalt", "123456");
        assertEquals(64, hashValue.length());
        assertTrue(hashValue.matches("^[0-9a-f]{64}$"));
    }

    @Test
    public void hash_isDeterministic() {
        assertEquals(OtpHasher.hash("salt", "123456"), OtpHasher.hash("salt", "123456"));
    }

    @Test
    public void hash_changesWhenSaltOrCodeChanges() {
        String baseHash = OtpHasher.hash("salt", "123456");
        assertNotEquals(baseHash, OtpHasher.hash("salt", "123457"));
        assertNotEquals(baseHash, OtpHasher.hash("other", "123456"));
    }

    @Test
    public void generateSalt_has32HexCharactersAndIsRandom() {
        String firstSalt = OtpHasher.generateSalt();
        String secondSalt = OtpHasher.generateSalt();
        assertEquals(32, firstSalt.length());
        assertTrue(firstSalt.matches("^[0-9a-f]{32}$"));
        assertNotEquals(firstSalt, secondSalt);
    }

    @Test
    public void matches_acceptsCorrectCode() {
        String salt = OtpHasher.generateSalt();
        String storedHash = OtpHasher.hash(salt, "482915");
        assertTrue(OtpHasher.matches(salt, "482915", storedHash));
    }

    @Test
    public void matches_rejectsWrongCode() {
        String salt = OtpHasher.generateSalt();
        String storedHash = OtpHasher.hash(salt, "482915");
        assertFalse(OtpHasher.matches(salt, "482916", storedHash));
        assertFalse(OtpHasher.matches(salt, "", storedHash));
    }

    @Test
    public void matches_rejectsWrongSalt() {
        String storedHash = OtpHasher.hash("saltA", "482915");
        assertFalse(OtpHasher.matches("saltB", "482915", storedHash));
    }

    @Test
    public void matches_rejectsNullArguments() {
        assertFalse(OtpHasher.matches(null, "123456", "hash"));
        assertFalse(OtpHasher.matches("salt", null, "hash"));
        assertFalse(OtpHasher.matches("salt", "123456", null));
    }
}