package com.example.finalprojectbankapp.data.model;

// Dữ liệu officer nhập để mở tài khoản. Dùng 3 hàm tạo sẵn theo từng loại cho rõ nghĩa.
public class OpenAccountRequest {

    private final String ownerUid;
    private final String type;
    // Checking/Saving: số dư ban đầu. Mortgage: số tiền vay.
    private final long amount;
    // Saving: 0, 3, 6, 12. Mortgage: số tháng vay.
    private final long termMonths;
    // Chỉ dùng cho Mortgage (% mỗi năm).
    private final double annualInterestRate;
    // Chỉ dùng cho Mortgage: monthly hoặc biweekly.
    private final String paymentFrequency;

    private OpenAccountRequest(String ownerUid, String type, long amount, long termMonths,
                               double annualInterestRate, String paymentFrequency) {
        this.ownerUid = ownerUid;
        this.type = type;
        this.amount = amount;
        this.termMonths = termMonths;
        this.annualInterestRate = annualInterestRate;
        this.paymentFrequency = paymentFrequency;
    }

    public static OpenAccountRequest forChecking(String ownerUid, long initialBalance) {
        return new OpenAccountRequest(ownerUid, Account.TYPE_CHECKING,
                initialBalance, 0L, 0.0, null);
    }

    public static OpenAccountRequest forSaving(String ownerUid, long initialBalance,
                                               long termMonths) {
        return new OpenAccountRequest(ownerUid, Account.TYPE_SAVING,
                initialBalance, termMonths, 0.0, null);
    }

    public static OpenAccountRequest forMortgage(String ownerUid, long loanAmount,
                                                 double annualInterestRate, long termMonths,
                                                 String paymentFrequency) {
        return new OpenAccountRequest(ownerUid, Account.TYPE_MORTGAGE,
                loanAmount, termMonths, annualInterestRate, paymentFrequency);
    }

    public String getOwnerUid() {
        return this.ownerUid;
    }

    public String getType() {
        return this.type;
    }

    public long getAmount() {
        return this.amount;
    }

    public long getTermMonths() {
        return this.termMonths;
    }

    public double getAnnualInterestRate() {
        return this.annualInterestRate;
    }

    public String getPaymentFrequency() {
        return this.paymentFrequency;
    }
}