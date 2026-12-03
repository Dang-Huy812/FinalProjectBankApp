package com.example.finalprojectbankapp.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

public class DateTimeUtilTest {

    // Tạo một thời điểm theo giờ UTC để test không phụ thuộc múi giờ của máy chạy test.
    private Date createUtcDate(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTime();
    }

    @Test
    public void formatDate_usesVietnamTimeZone() {
        Date date = createUtcDate(2026, 12, 3, 10, 0);
        assertEquals("03/12/2026", DateTimeUtil.formatDate(date));
    }

    @Test
    public void formatTimeAndDateTime_useVietnamTimeZone() {
        Date date = createUtcDate(2026, 12, 3, 7, 5);
        assertEquals("14:05", DateTimeUtil.formatTime(date));
        assertEquals("03/12/2026 14:05", DateTimeUtil.formatDateTime(date));
    }

    @Test
    public void toDayKey_hasYyyyMmDdFormat() {
        Date date = createUtcDate(2026, 12, 3, 10, 0);
        assertEquals("20261203", DateTimeUtil.toDayKey(date));
    }

    @Test
    public void toDayKey_rollsOverAtMidnightVietnamTime() {
        // 16:59 UTC = 23:59 giờ Việt Nam: vẫn là ngày 30/11
        Date beforeMidnight = createUtcDate(2026, 11, 30, 16, 59);
        // 17:00 UTC = 00:00 giờ Việt Nam: đã sang ngày 01/12
        Date afterMidnight = createUtcDate(2026, 11, 30, 17, 0);

        assertEquals("20261130", DateTimeUtil.toDayKey(beforeMidnight));
        assertEquals("20261201", DateTimeUtil.toDayKey(afterMidnight));
    }

    @Test
    public void nullDate_givesEmptyString() {
        assertEquals("", DateTimeUtil.formatDate(null));
        assertEquals("", DateTimeUtil.formatTime(null));
        assertEquals("", DateTimeUtil.formatDateTime(null));
        assertEquals("", DateTimeUtil.toDayKey(null));
    }

    @Test
    public void isToday_comparesWithTodayKey() {
        String todayKey = DateTimeUtil.getTodayKey();
        assertEquals(8, todayKey.length());
        assertTrue(DateTimeUtil.isToday(todayKey));
        assertFalse(DateTimeUtil.isToday("19990101"));
        assertFalse(DateTimeUtil.isToday(null));
    }

    @Test
    public void parseDate_acceptsValidDate() {
        Date date = DateTimeUtil.parseDate("15/08/2000");
        assertNotNull(date);
        assertEquals("15/08/2000", DateTimeUtil.formatDate(date));
        assertEquals("20000815", DateTimeUtil.toDayKey(date));
    }

    @Test
    public void parseDate_acceptsLeapDayOnlyInLeapYear() {
        assertNotNull(DateTimeUtil.parseDate("29/02/2024"));
        assertNull(DateTimeUtil.parseDate("29/02/2023"));
    }

    @Test
    public void parseDate_rejectsInvalidInput() {
        assertNull(DateTimeUtil.parseDate(null));
        assertNull(DateTimeUtil.parseDate(""));
        assertNull(DateTimeUtil.parseDate("abc"));
        assertNull(DateTimeUtil.parseDate("31/02/2000"));
        assertNull(DateTimeUtil.parseDate("32/01/2000"));
        assertNull(DateTimeUtil.parseDate("15/13/2000"));
        assertNull(DateTimeUtil.parseDate("2000-08-15"));
        assertNull(DateTimeUtil.parseDate("5/8/2000"));
    }
}