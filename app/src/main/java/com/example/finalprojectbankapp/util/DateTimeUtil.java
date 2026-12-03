package com.example.finalprojectbankapp.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.Calendar;

// Định dạng ngày giờ hiển thị và khoá ngày yyyyMMdd cho hạn mức ngày.
// Luôn dùng múi giờ Việt Nam để "ngày" không lệch theo múi giờ của máy.
// Dùng java.util.Date (Timestamp.toDate() của Firestore trả về kiểu này)
// và SimpleDateFormat vì minSdk 24 chưa có java.time.
// SimpleDateFormat không an toàn khi dùng chung giữa các luồng,
// nên mỗi lần gọi tạo một đối tượng mới.
public class DateTimeUtil {

    public static final String TIME_ZONE_ID = "Asia/Ho_Chi_Minh";

    private static final String PATTERN_DATE = "dd/MM/yyyy";
    private static final String PATTERN_TIME = "HH:mm";
    private static final String PATTERN_DATE_TIME = "dd/MM/yyyy HH:mm";
    private static final String PATTERN_DAY_KEY = "yyyyMMdd";

    private DateTimeUtil() {
    }

    // Ngày hiển thị: 03/12/2026
    public static String formatDate(Date date) {
        return format(date, PATTERN_DATE);
    }

    // Giờ hiển thị: 14:05
    public static String formatTime(Date date) {
        return format(date, PATTERN_TIME);
    }

    // Ngày giờ hiển thị: 03/12/2026 14:05
    public static String formatDateTime(Date date) {
        return format(date, PATTERN_DATE_TIME);
    }

    // Khoá ngày dùng so sánh hạn mức ngày: 20261203
    public static String toDayKey(Date date) {
        return format(date, PATTERN_DAY_KEY);
    }

    // Khoá ngày của hôm nay
    public static String getTodayKey() {
        return toDayKey(new Date());
    }

    // So sánh dailySpentDate lưu trên tài khoản với hôm nay.
    // Khác nhau (hoặc null) nghĩa là hôm nay chưa chi gì: coi như đã chi 0.
    public static boolean isToday(String dayKey) {
        return getTodayKey().equals(dayKey);
    }

    // Cộng thêm số tháng (dùng tính ngày đáo hạn tiết kiệm, ngày đến hạn trả nợ hàng tháng).
    public static Date addMonths(Date date, int months) {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone(TIME_ZONE_ID));
        calendar.setTime(date);
        calendar.add(Calendar.MONTH, months);
        return calendar.getTime();
    }

    // Cộng thêm số ngày (dùng tính ngày đến hạn trả nợ mỗi 2 tuần = 14 ngày).
    public static Date addDays(Date date, int days) {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone(TIME_ZONE_ID));
        calendar.setTime(date);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTime();
    }

    // Đọc ngày người dùng nhập dạng dd/MM/yyyy (ví dụ ngày sinh).
    // Trả về null nếu sai định dạng hoặc ngày không tồn tại (31/02/2000).
    public static Date parseDate(String text) {
        if (text == null) {
            return null;
        }

        String trimmedText = text.trim();
        if (trimmedText.length() != PATTERN_DATE.length()) {
            return null;
        }

        SimpleDateFormat dateFormat = createDateFormat(PATTERN_DATE);
        dateFormat.setLenient(false);
        try {
            return dateFormat.parse(trimmedText);
        } catch (ParseException exception) {
            return null;
        }
    }

    private static String format(Date date, String pattern) {
        if (date == null) {
            return "";
        }
        return createDateFormat(pattern).format(date);
    }

    private static SimpleDateFormat createDateFormat(String pattern) {
        SimpleDateFormat dateFormat = new SimpleDateFormat(pattern, Locale.US);
        dateFormat.setTimeZone(TimeZone.getTimeZone(TIME_ZONE_ID));
        return dateFormat;
    }
}