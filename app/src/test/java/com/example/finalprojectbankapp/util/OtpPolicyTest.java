package com.example.finalprojectbankapp.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OtpPolicyTest {

    private static final long NOW = 1000000L;
    private static final long NOT_EXPIRED = NOW + 30000L;
    private static final long EXPIRED = NOW - 1L;

    @Test
    public void generateCode_hasSixDigits() {
        for (int round = 0; round < 200; round++) {
            String code = OtpPolicy.generateCode();
            assertTrue(OtpPolicy.isFormatValid(code));
        }
    }

    @Test
    public void isFormatValid_rejectsBadInput() {
        assertFalse(OtpPolicy.isFormatValid(null));
        assertFalse(OtpPolicy.isFormatValid(""));
        assertFalse(OtpPolicy.isFormatValid("12345"));
        assertFalse(OtpPolicy.isFormatValid("1234567"));
        assertFalse(OtpPolicy.isFormatValid("12a456"));
        assertTrue(OtpPolicy.isFormatValid("012345"));
    }

    @Test
    public void evaluate_correctFreshCode_isAccepted() {
        assertEquals(OtpPolicy.VerifyOutcome.ACCEPTED,
                OtpPolicy.evaluate(true, false, NOT_EXPIRED, NOW, 0L));
    }

    @Test
    public void evaluate_wrongCode_isRejected() {
        assertEquals(OtpPolicy.VerifyOutcome.WRONG_CODE,
                OtpPolicy.evaluate(false, false, NOT_EXPIRED, NOW, 0L));
    }

    @Test
    public void evaluate_expiredCode_isRejectedEvenIfCorrect() {
        assertEquals(OtpPolicy.VerifyOutcome.EXPIRED,
                OtpPolicy.evaluate(true, false, EXPIRED, NOW, 0L));
    }

    @Test
    public void evaluate_reusedCode_isRejected() {
        assertEquals(OtpPolicy.VerifyOutcome.ALREADY_USED,
                OtpPolicy.evaluate(true, true, NOT_EXPIRED, NOW, 0L));
    }

    @Test
    public void evaluate_afterThreeWrongAttempts_isCancelledEvenIfCorrect() {
        assertEquals(OtpPolicy.VerifyOutcome.TOO_MANY_ATTEMPTS,
                OtpPolicy.evaluate(true, false, NOT_EXPIRED, NOW, 3L));
    }

    @Test
    public void attemptsLeftAfterWrongCode_countsDown() {
        assertEquals(2, OtpPolicy.attemptsLeftAfterWrongCode(0L));
        assertEquals(1, OtpPolicy.attemptsLeftAfterWrongCode(1L));
        assertEquals(0, OtpPolicy.attemptsLeftAfterWrongCode(2L));
        assertEquals(0, OtpPolicy.attemptsLeftAfterWrongCode(5L));
    }

    @Test
    public void resendWaitSeconds_followsCooldown() {
        assertEquals(30L, OtpPolicy.resendWaitSeconds(NOW, NOW));
        assertEquals(15L, OtpPolicy.resendWaitSeconds(NOW, NOW + 15000L));
        assertEquals(1L, OtpPolicy.resendWaitSeconds(NOW, NOW + 29500L));
        assertEquals(0L, OtpPolicy.resendWaitSeconds(NOW, NOW + 30000L));
        assertEquals(0L, OtpPolicy.resendWaitSeconds(NOW, NOW + 90000L));
    }
}
