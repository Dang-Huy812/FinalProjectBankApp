package com.example.finalprojectbankapp.util;

import java.security.SecureRandom;

// Quy tắc OTP thuần Java (không phụ thuộc Firebase/Android) để dễ kiểm thử.
// OtpRepository dùng lớp này để quyết định một lần nhập mã là đúng, sai, hết hạn...
public class OtpPolicy {

    public static final int CODE_LENGTH = 6;
    public static final long EXPIRY_MILLIS = 60000L;
    public static final long RESEND_COOLDOWN_MILLIS = 30000L;
    public static final int MAXIMUM_ATTEMPTS = 3;

    public enum VerifyOutcome {
        ACCEPTED,
        WRONG_CODE,
        EXPIRED,
        ALREADY_USED,
        TOO_MANY_ATTEMPTS
    }

    private OtpPolicy() {
    }

    // Sinh mã 6 chữ số bằng SecureRandom (giữ cả số 0 đứng đầu).
    public static String generateCode() {
        SecureRandom secureRandom = new SecureRandom();
        StringBuilder stringBuilder = new StringBuilder();
        for (int index = 0; index < CODE_LENGTH; index++) {
            stringBuilder.append(secureRandom.nextInt(10));
        }
        return stringBuilder.toString();
    }

    // Mã nhập vào phải đúng 6 chữ số.
    public static boolean isFormatValid(String code) {
        if (code == null || code.length() != CODE_LENGTH) {
            return false;
        }
        for (int index = 0; index < code.length(); index++) {
            char character = code.charAt(index);
            if (character < '0' || character > '9') {
                return false;
            }
        }
        return true;
    }

    // Quyết định kết quả một lần nhập mã. Thứ tự kiểm tra:
    // đã dùng -> sai quá số lần -> hết hạn -> sai mã -> chấp nhận.
    public static VerifyOutcome evaluate(boolean codeMatches,
                                         boolean alreadyUsed,
                                         long expiresAtMillis,
                                         long nowMillis,
                                         long attemptsBefore) {
        if (alreadyUsed) {
            return VerifyOutcome.ALREADY_USED;
        }
        if (attemptsBefore >= MAXIMUM_ATTEMPTS) {
            return VerifyOutcome.TOO_MANY_ATTEMPTS;
        }
        if (nowMillis > expiresAtMillis) {
            return VerifyOutcome.EXPIRED;
        }
        if (!codeMatches) {
            return VerifyOutcome.WRONG_CODE;
        }
        return VerifyOutcome.ACCEPTED;
    }

    // Số lần còn được thử sau một lần nhập sai.
    public static int attemptsLeftAfterWrongCode(long attemptsBefore) {
        long left = MAXIMUM_ATTEMPTS - (attemptsBefore + 1L);
        if (left < 0L) {
            return 0;
        }
        return (int) left;
    }

    // Số giây còn phải chờ trước khi được gửi lại mã (0 nghĩa là gửi lại được ngay).
    public static long resendWaitSeconds(long lastSentAtMillis, long nowMillis) {
        long remainingMillis = RESEND_COOLDOWN_MILLIS - (nowMillis - lastSentAtMillis);
        if (remainingMillis <= 0L) {
            return 0L;
        }
        return (remainingMillis + 999L) / 1000L;
    }
}
