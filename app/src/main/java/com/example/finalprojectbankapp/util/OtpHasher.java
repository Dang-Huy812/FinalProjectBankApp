package com.example.finalprojectbankapp.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

// Băm OTP bằng SHA-256 kèm salt. Firestore chỉ lưu codeHash và salt, không lưu mã thật.
// codeHash = SHA-256(salt + mã), viết dưới dạng 64 ký tự hex chữ thường.
public class OtpHasher {

    private static final int SALT_LENGTH_IN_BYTES = 16;
    private static final String HASH_ALGORITHM = "SHA-256";
    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();

    private OtpHasher() {
    }

    // Sinh salt ngẫu nhiên 16 byte bằng SecureRandom, trả về 32 ký tự hex.
    public static String generateSalt() {
        byte[] saltBytes = new byte[SALT_LENGTH_IN_BYTES];
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(saltBytes);
        return toHex(saltBytes);
    }

    // Băm SHA-256 của chuỗi (salt + mã OTP).
    public static String hash(String salt, String code) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] input = (salt + code).getBytes(StandardCharsets.UTF_8);
            byte[] digest = messageDigest.digest(input);
            return toHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            // SHA-256 là thuật toán bắt buộc phải có trên mọi máy Java/Android.
            throw new IllegalStateException("Thiết bị không hỗ trợ SHA-256", exception);
        }
    }

    // Kiểm tra mã người dùng nhập có khớp bản băm đã lưu không.
    // Dùng MessageDigest.isEqual để so sánh thời gian không phụ thuộc vị trí khác biệt.
    public static boolean matches(String salt, String code, String expectedHash) {
        if (salt == null || code == null || expectedHash == null) {
            return false;
        }

        String actualHash = hash(salt, code);
        byte[] actualBytes = actualHash.getBytes(StandardCharsets.UTF_8);
        byte[] expectedBytes = expectedHash.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(actualBytes, expectedBytes);
    }

    private static String toHex(byte[] bytes) {
        char[] hexCharacters = new char[bytes.length * 2];
        for (int index = 0; index < bytes.length; index++) {
            int value = bytes[index] & 0xFF;
            hexCharacters[index * 2] = HEX_DIGITS[value >>> 4];
            hexCharacters[index * 2 + 1] = HEX_DIGITS[value & 0x0F];
        }
        return new String(hexCharacters);
    }
}