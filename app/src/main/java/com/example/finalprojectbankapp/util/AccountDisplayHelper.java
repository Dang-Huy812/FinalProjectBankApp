package com.example.finalprojectbankapp.util;

import com.example.finalprojectbankapp.data.model.Account;

// Nhãn và số tiền chính để hiển thị tài khoản (dùng chung cho thẻ ở Trang chủ và màn chi tiết).
public class AccountDisplayHelper {

    private AccountDisplayHelper() {
    }

    public static String getTypeLabel(String type) {
        if (Account.TYPE_CHECKING.equals(type)) {
            return "Tài khoản thanh toán";
        }
        if (Account.TYPE_SAVING.equals(type)) {
            return "Tài khoản tiết kiệm";
        }
        if (Account.TYPE_MORTGAGE.equals(type)) {
            return "Khoản vay thế chấp";
        }
        return "Tài khoản";
    }

    // Mortgage hiển thị dư nợ, hai loại còn lại hiển thị số dư.
    public static String getMainAmountLabel(String type) {
        if (Account.TYPE_MORTGAGE.equals(type)) {
            return "Dư nợ";
        }
        return "Số dư";
    }

    // Số tiền chính: số dư (checking, saving) hoặc dư nợ (mortgage). Thiếu dữ liệu thì coi là 0.
    public static long getMainAmount(Account account) {
        Long amount;
        if (Account.TYPE_MORTGAGE.equals(account.getType())) {
            amount = account.getOutstandingBalance();
        } else {
            amount = account.getBalance();
        }

        if (amount == null) {
            return 0L;
        }
        return amount.longValue();
    }
}