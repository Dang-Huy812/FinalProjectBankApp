package com.example.finalprojectbankapp.util;

// Các phép kiểm tra hợp lệ giao dịch thuần Java (không phụ thuộc Firebase) để dễ kiểm thử.
// Mọi hàm kiểm tra trả về null nếu hợp lệ, ngược lại trả về thông báo lỗi tiếng Việt.
public class TransactionValidator {

    // Giá trị mặc định khi chưa có tài liệu config/limits trên Firestore.
    public static final long DEFAULT_SINGLE_TRANSACTION_LIMIT = 50000000L;
    public static final long DEFAULT_DAILY_LIMIT = 200000000L;

    private TransactionValidator() {
    }

    public static String validateAmount(long amount) {
        if (amount <= 0L) {
            return "Số tiền phải lớn hơn 0";
        }
        return null;
    }

    public static String validateDifferentAccounts(String fromAccountNumber,
                                                   String toAccountNumber) {
        if (fromAccountNumber == null || toAccountNumber == null) {
            return "Thiếu số tài khoản";
        }
        if (fromAccountNumber.equals(toAccountNumber)) {
            return "Không thể chuyển tiền cho chính tài khoản của mình";
        }
        return null;
    }

    // Kiểm tra một giao dịch trừ tiền: đủ số dư, không vượt hạn mức một lần và hạn mức ngày.
    // totalDebit là số tiền gốc cộng phí. Hạn mức chỉ tính trên số tiền gốc (amount).
    public static String validateDebit(long balance,
                                       long amount,
                                       long fee,
                                       long singleTransactionLimit,
                                       long dailyLimit,
                                       long spentToday) {
        String amountError = validateAmount(amount);
        if (amountError != null) {
            return amountError;
        }
        if (fee < 0L) {
            return "Phí giao dịch không hợp lệ";
        }
        if (amount > singleTransactionLimit) {
            return "Vượt hạn mức một lần giao dịch ("
                    + MoneyFormatter.formatVnd(singleTransactionLimit) + ")";
        }
        if (spentToday + amount > dailyLimit) {
            return "Vượt hạn mức giao dịch trong ngày ("
                    + MoneyFormatter.formatVnd(dailyLimit) + ")";
        }
        long totalDebit = amount + fee;
        if (balance < totalDebit) {
            return "Số dư không đủ để thực hiện giao dịch";
        }
        return null;
    }

    // Số tiền đã chi trong ngày hôm nay. Nếu ngày lưu trên tài khoản khác hôm nay thì coi như 0.
    public static long resolveSpentToday(String storedDayKey,
                                         Long storedAmount,
                                         String todayKey) {
        if (storedDayKey == null || storedAmount == null) {
            return 0L;
        }
        if (!storedDayKey.equals(todayKey)) {
            return 0L;
        }
        if (storedAmount.longValue() < 0L) {
            return 0L;
        }
        return storedAmount.longValue();
    }
}
