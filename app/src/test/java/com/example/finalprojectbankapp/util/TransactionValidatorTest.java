package com.example.finalprojectbankapp.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class TransactionValidatorTest {

    private static final long SINGLE_LIMIT = 50000000L;
    private static final long DAILY_LIMIT = 200000000L;

    @Test
    public void validateAmount_zeroOrNegative_isRejected() {
        assertNotNull(TransactionValidator.validateAmount(0L));
        assertNotNull(TransactionValidator.validateAmount(-1000L));
    }

    @Test
    public void validateAmount_positive_isAccepted() {
        assertNull(TransactionValidator.validateAmount(1L));
    }

    @Test
    public void validateDifferentAccounts_sameAccount_isRejected() {
        assertNotNull(TransactionValidator.validateDifferentAccounts("0123456789", "0123456789"));
    }

    @Test
    public void validateDifferentAccounts_differentAccounts_isAccepted() {
        assertNull(TransactionValidator.validateDifferentAccounts("0123456789", "9876543210"));
    }

    @Test
    public void validateDebit_enoughMoney_isAccepted() {
        assertNull(TransactionValidator.validateDebit(
                1000000L, 500000L, 0L, SINGLE_LIMIT, DAILY_LIMIT, 0L));
    }

    @Test
    public void validateDebit_insufficientBalance_isRejected() {
        assertEquals("Số dư không đủ để thực hiện giao dịch",
                TransactionValidator.validateDebit(
                        100000L, 500000L, 0L, SINGLE_LIMIT, DAILY_LIMIT, 0L));
    }

    @Test
    public void validateDebit_feeCountsTowardBalance() {
        assertNotNull(TransactionValidator.validateDebit(
                500000L, 500000L, 1100L, SINGLE_LIMIT, DAILY_LIMIT, 0L));
        assertNull(TransactionValidator.validateDebit(
                501100L, 500000L, 1100L, SINGLE_LIMIT, DAILY_LIMIT, 0L));
    }

    @Test
    public void validateDebit_overSingleLimit_isRejected() {
        assertNotNull(TransactionValidator.validateDebit(
                900000000L, 50000001L, 0L, SINGLE_LIMIT, DAILY_LIMIT, 0L));
        assertNull(TransactionValidator.validateDebit(
                900000000L, 50000000L, 0L, SINGLE_LIMIT, DAILY_LIMIT, 0L));
    }

    @Test
    public void validateDebit_overDailyLimit_isRejected() {
        assertNotNull(TransactionValidator.validateDebit(
                900000000L, 10000000L, 0L, SINGLE_LIMIT, DAILY_LIMIT, 195000000L));
        assertNull(TransactionValidator.validateDebit(
                900000000L, 5000000L, 0L, SINGLE_LIMIT, DAILY_LIMIT, 195000000L));
    }

    @Test
    public void validateDebit_negativeFee_isRejected() {
        assertNotNull(TransactionValidator.validateDebit(
                900000000L, 1000L, -5L, SINGLE_LIMIT, DAILY_LIMIT, 0L));
    }

    @Test
    public void resolveSpentToday_sameDay_returnsStoredAmount() {
        assertEquals(300000L,
                TransactionValidator.resolveSpentToday("20261203", Long.valueOf(300000L), "20261203"));
    }

    @Test
    public void resolveSpentToday_otherDayOrMissing_returnsZero() {
        assertEquals(0L,
                TransactionValidator.resolveSpentToday("20261202", Long.valueOf(300000L), "20261203"));
        assertEquals(0L,
                TransactionValidator.resolveSpentToday(null, null, "20261203"));
    }
}
