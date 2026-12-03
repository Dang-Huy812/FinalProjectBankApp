package com.example.finalprojectbankapp.data.model;

import com.google.firebase.Timestamp;

// Một bản ghi trong collection "transactions" (xem schema-firestore.md mục 3.3).
// Chuyển nội bộ tạo 2 bản ghi (transfer_out và transfer_in) dùng chung transferId.
public class TransactionRecord {

    public static final String TYPE_DEPOSIT = "deposit";
    public static final String TYPE_WITHDRAW = "withdraw";
    public static final String TYPE_TRANSFER_OUT = "transfer_out";
    public static final String TYPE_TRANSFER_IN = "transfer_in";
    public static final String TYPE_INTERBANK_OUT = "interbank_out";
    public static final String TYPE_PAYMENT = "payment";
    public static final String TYPE_VNPAY_TOPUP = "vnpay_topup";

    public static final String DIRECTION_DEBIT = "debit";
    public static final String DIRECTION_CREDIT = "credit";

    public static final String STATUS_SUCCESS = "success";
    public static final String STATUS_FAILED = "failed";

    private String transactionId;
    private String referenceCode;
    private String category;
    private String relatedId;
    private String ownerUid;
    private String accountNumber;
    private String type;
    private String direction;
    private Long amount;
    private Long fee;
    private Long balanceAfter;
    private String status;
    private Timestamp createdAt;
    private String description;
    private String counterpartyAccountNumber;
    private String counterpartyName;
    private String counterpartyBankCode;
    private String transferId;

    public TransactionRecord() {
    }

    public String getTransactionId() {
        return this.transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getReferenceCode() {
        return this.referenceCode;
    }

    public void setReferenceCode(String referenceCode) {
        this.referenceCode = referenceCode;
    }

    public String getOwnerUid() {
        return this.ownerUid;
    }

    public void setOwnerUid(String ownerUid) {
        this.ownerUid = ownerUid;
    }

    public String getAccountNumber() {
        return this.accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getType() {
        return this.type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDirection() {
        return this.direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public Long getAmount() {
        return this.amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public Long getFee() {
        return this.fee;
    }

    public void setFee(Long fee) {
        this.fee = fee;
    }

    public Long getBalanceAfter() {
        return this.balanceAfter;
    }

    public void setBalanceAfter(Long balanceAfter) {
        this.balanceAfter = balanceAfter;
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

    public String getDescription() {
        return this.description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCounterpartyAccountNumber() {
        return this.counterpartyAccountNumber;
    }

    public void setCounterpartyAccountNumber(String counterpartyAccountNumber) {
        this.counterpartyAccountNumber = counterpartyAccountNumber;
    }

    public String getCounterpartyName() {
        return this.counterpartyName;
    }

    public void setCounterpartyName(String counterpartyName) {
        this.counterpartyName = counterpartyName;
    }

    public String getCounterpartyBankCode() {
        return this.counterpartyBankCode;
    }

    public void setCounterpartyBankCode(String counterpartyBankCode) {
        this.counterpartyBankCode = counterpartyBankCode;
    }

    public String getTransferId() {
        return this.transferId;
    }

    public void setTransferId(String transferId) {
        this.transferId = transferId;
    }

    public String getCategory() {
        return this.category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getRelatedId() {
        return this.relatedId;
    }

    public void setRelatedId(String relatedId) {
        this.relatedId = relatedId;
    }
}
