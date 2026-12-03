package com.example.finalprojectbankapp.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MoneyFormatterTest {

    @Test
    public void formatNumber_smallNumbersHaveNoSeparator() {
        assertEquals("0", MoneyFormatter.formatNumber(0L));
        assertEquals("5", MoneyFormatter.formatNumber(5L));
        assertEquals("999", MoneyFormatter.formatNumber(999L));
    }

    @Test
    public void formatNumber_groupsByThousands() {
        assertEquals("1.000", MoneyFormatter.formatNumber(1000L));
        assertEquals("12.345", MoneyFormatter.formatNumber(12345L));
        assertEquals("123.456", MoneyFormatter.formatNumber(123456L));
        assertEquals("1.234.567", MoneyFormatter.formatNumber(1234567L));
        assertEquals("10.000.000", MoneyFormatter.formatNumber(10000000L));
    }

    @Test
    public void formatNumber_handlesNegativeNumbers() {
        assertEquals("-1.500", MoneyFormatter.formatNumber(-1500L));
        assertEquals("-500", MoneyFormatter.formatNumber(-500L));
    }

    @Test
    public void formatNumber_handlesLargestLong() {
        assertEquals("9.223.372.036.854.775.807", MoneyFormatter.formatNumber(Long.MAX_VALUE));
        assertEquals("-9.223.372.036.854.775.808", MoneyFormatter.formatNumber(Long.MIN_VALUE));
    }

    @Test
    public void formatVnd_appendsCurrencySymbol() {
        assertEquals("1.500.000 ₫", MoneyFormatter.formatVnd(1500000L));
        assertEquals("0 ₫", MoneyFormatter.formatVnd(0L));
    }

    @Test
    public void parseAmount_acceptsPlainDigits() {
        assertEquals(1500000L, MoneyFormatter.parseAmount("1500000"));
        assertEquals(0L, MoneyFormatter.parseAmount("0"));
        assertEquals(50L, MoneyFormatter.parseAmount("  50  "));
    }

    @Test
    public void parseAmount_acceptsGroupedDigits() {
        assertEquals(1500000L, MoneyFormatter.parseAmount("1.500.000"));
        assertEquals(1500000L, MoneyFormatter.parseAmount("1,500,000"));
        assertEquals(1500000L, MoneyFormatter.parseAmount("1 500 000"));
    }

    @Test
    public void parseAmount_acceptsCurrencySuffix() {
        assertEquals(1500000L, MoneyFormatter.parseAmount("1.500.000 ₫"));
        assertEquals(1500000L, MoneyFormatter.parseAmount("1.500.000đ"));
        assertEquals(1500000L, MoneyFormatter.parseAmount("1500000 VND"));
        assertEquals(1500000L, MoneyFormatter.parseAmount("1500000 vnd"));
    }

    @Test
    public void parseAmount_roundTripsWithFormatNumber() {
        long[] amounts = new long[]{0L, 7L, 1000L, 987654321L, 10000000L};
        for (int index = 0; index < amounts.length; index++) {
            String formatted = MoneyFormatter.formatNumber(amounts[index]);
            assertEquals(amounts[index], MoneyFormatter.parseAmount(formatted));
        }
    }

    @Test
    public void parseAmount_rejectsInvalidInput() {
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount(null));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount(""));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("   "));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("abc"));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("12a34"));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("-5000"));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("1.5"));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("12.34"));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("1.500.00"));
        assertEquals(MoneyFormatter.INVALID_AMOUNT, MoneyFormatter.parseAmount("₫"));
    }

    @Test
    public void parseAmount_rejectsNumberLargerThanLong() {
        assertEquals(MoneyFormatter.INVALID_AMOUNT,
                MoneyFormatter.parseAmount("99999999999999999999"));
    }
}