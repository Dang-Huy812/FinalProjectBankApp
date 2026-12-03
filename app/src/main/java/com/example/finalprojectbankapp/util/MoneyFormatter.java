package com.example.finalprojectbankapp.util;

import java.util.regex.Pattern;

// Định dạng và đọc số tiền VND. Tiền luôn là số nguyên (long), không dùng số thực.
// Tự ghép dấu chấm ngăn cách hàng nghìn, không phụ thuộc Locale của máy
// để kết quả hiển thị và kết quả unit test luôn giống nhau.
public class MoneyFormatter {

    public static final long INVALID_AMOUNT = -1L;

    private static final String CURRENCY_SYMBOL = "₫";
    private static final char THOUSAND_SEPARATOR = '.';

    private static final Pattern PLAIN_DIGITS_PATTERN = Pattern.compile("^[0-9]+$");
    private static final Pattern GROUPED_DIGITS_PATTERN =
            Pattern.compile("^[0-9]{1,3}([.,\\s][0-9]{3})+$");

    private MoneyFormatter() {
    }

    // 1500000 -> "1.500.000" (không kèm ký hiệu, dùng cho ô nhập liệu)
    public static String formatNumber(long amount) {
        String digits = String.valueOf(amount);
        boolean isNegative = false;
        if (digits.startsWith("-")) {
            isNegative = true;
            digits = digits.substring(1);
        }

        StringBuilder stringBuilder = new StringBuilder();
        int digitCount = digits.length();
        for (int index = 0; index < digitCount; index++) {
            if (index > 0 && (digitCount - index) % 3 == 0) {
                stringBuilder.append(THOUSAND_SEPARATOR);
            }
            stringBuilder.append(digits.charAt(index));
        }

        if (isNegative) {
            return "-" + stringBuilder.toString();
        }
        return stringBuilder.toString();
    }

    // 1500000 -> "1.500.000 ₫" (dùng để hiển thị cho khách)
    public static String formatVnd(long amount) {
        return formatNumber(amount) + " " + CURRENCY_SYMBOL;
    }

    // Đọc số tiền người dùng gõ vào. Chấp nhận "1500000", "1.500.000", "1,500,000",
    // "1 500 000", và có thể kèm "₫", "đ", "VND" ở cuối.
    // Trả về INVALID_AMOUNT (-1) nếu rỗng, có chữ lạ, số âm, số thập phân
    // hoặc nhóm nghìn sai (ví dụ "1.5", "12.34") hoặc vượt giới hạn long.
    public static long parseAmount(String input) {
        if (input == null) {
            return INVALID_AMOUNT;
        }

        String cleaned = input.trim();
        cleaned = removeCurrencySuffix(cleaned);
        if (cleaned.isEmpty()) {
            return INVALID_AMOUNT;
        }

        String digitsOnly;
        if (PLAIN_DIGITS_PATTERN.matcher(cleaned).matches()) {
            digitsOnly = cleaned;
        } else if (GROUPED_DIGITS_PATTERN.matcher(cleaned).matches()) {
            digitsOnly = cleaned.replaceAll("[.,\\s]", "");
        } else {
            return INVALID_AMOUNT;
        }

        try {
            return Long.parseLong(digitsOnly);
        } catch (NumberFormatException exception) {
            return INVALID_AMOUNT;
        }
    }

    private static String removeCurrencySuffix(String text) {
        String lowerCaseText = text.toLowerCase();
        String[] suffixes = new String[]{CURRENCY_SYMBOL, "vnd", "đ"};
        for (int index = 0; index < suffixes.length; index++) {
            if (lowerCaseText.endsWith(suffixes[index])) {
                int newLength = text.length() - suffixes[index].length();
                return text.substring(0, newLength).trim();
            }
        }
        return text;
    }
}