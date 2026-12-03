package com.example.finalprojectbankapp.data.model;

// Kết quả một giao dịch thành công, dùng để hiển thị biên lai (sẽ dùng chung ở việc 27).
public class TransactionReceipt {

    private final String referenceCode;
    private final String type;
    private final String accountNumber;
    private final long amount;
    private final long balanceAfter;
    private final String description;

    public TransactionReceipt(String referenceCode,
                              String type,
                              String accountNumber,
                              long amount,
                              long balanceAfter,
                              String description) {
        this.referenceCode = referenceCode;
        this.type = type;
        this.accountNumber = accountNumber;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.description = description;
    }

    public String getReferenceCode() {
        return this.referenceCode;
    }

    public String getType() {
        return this.type;
    }

    public String getAccountNumber() {
        return this.accountNumber;
    }

    public long getAmount() {
        return this.amount;
    }

    public long getBalanceAfter() {
        return this.balanceAfter;
    }

    public String getDescription() {
        return this.description;
    }
}
