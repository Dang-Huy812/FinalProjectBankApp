package com.example.finalprojectbankapp.data.model;

import com.google.firebase.Timestamp;

// Một tài khoản trong collection accounts. Field riêng theo loại sẽ là null ở loại khác.
public class Account {

    public static final String TYPE_CHECKING = "checking";
    public static final String TYPE_SAVING = "saving";
    public static final String TYPE_MORTGAGE = "mortgage";

    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_CLOSED = "closed";

    public static final String FREQUENCY_MONTHLY = "monthly";
    public static final String FREQUENCY_BIWEEKLY = "biweekly";

    // Field chung
    private String accountNumber;
    private String ownerUid;
    private String type;
    private String status;
    private Timestamp createdAt;
    private String createdBy;
    private String ownerName;

    // Checking và Saving
    private Long balance;

    // Checking
    private String dailySpentDate;
    private Long dailySpentAmount;

    // Saving (termMonths dùng chung với Mortgage)
    private Timestamp startDate;
    private Timestamp maturityDate;

    // Saving và Mortgage
    private Long termMonths;

    // Mortgage
    private Long loanAmount;
    private Long outstandingBalance;
    private Double annualInterestRate;
    private String paymentFrequency;
    private Timestamp nextDueDate;

    public Account() {
    }

    public String getAccountNumber() {
        return this.accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getOwnerUid() {
        return this.ownerUid;
    }

    public void setOwnerUid(String ownerUid) {
        this.ownerUid = ownerUid;
    }

    public String getType() {
        return this.type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return this.status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return this.createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Long getBalance() {
        return this.balance;
    }

    public void setBalance(Long balance) {
        this.balance = balance;
    }

    public String getDailySpentDate() {
        return this.dailySpentDate;
    }

    public void setDailySpentDate(String dailySpentDate) {
        this.dailySpentDate = dailySpentDate;
    }

    public Long getDailySpentAmount() {
        return this.dailySpentAmount;
    }

    public void setDailySpentAmount(Long dailySpentAmount) {
        this.dailySpentAmount = dailySpentAmount;
    }

    public Timestamp getStartDate() {
        return this.startDate;
    }

    public void setStartDate(Timestamp startDate) {
        this.startDate = startDate;
    }

    public Timestamp getMaturityDate() {
        return this.maturityDate;
    }

    public void setMaturityDate(Timestamp maturityDate) {
        this.maturityDate = maturityDate;
    }

    public Long getTermMonths() {
        return this.termMonths;
    }

    public void setTermMonths(Long termMonths) {
        this.termMonths = termMonths;
    }

    public Long getLoanAmount() {
        return this.loanAmount;
    }

    public void setLoanAmount(Long loanAmount) {
        this.loanAmount = loanAmount;
    }

    public Long getOutstandingBalance() {
        return this.outstandingBalance;
    }

    public void setOutstandingBalance(Long outstandingBalance) {
        this.outstandingBalance = outstandingBalance;
    }

    public Double getAnnualInterestRate() {
        return this.annualInterestRate;
    }

    public void setAnnualInterestRate(Double annualInterestRate) {
        this.annualInterestRate = annualInterestRate;
    }

    public String getPaymentFrequency() {
        return this.paymentFrequency;
    }

    public void setPaymentFrequency(String paymentFrequency) {
        this.paymentFrequency = paymentFrequency;
    }

    public Timestamp getNextDueDate() {
        return this.nextDueDate;
    }

    public void setNextDueDate(Timestamp nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public String getOwnerName() {
        return this.ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }
}