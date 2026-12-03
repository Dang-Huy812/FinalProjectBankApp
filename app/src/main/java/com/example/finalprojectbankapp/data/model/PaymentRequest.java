package com.example.finalprojectbankapp.data.model;

// Dữ liệu một lần thanh toán tiện ích. Mọi tiện ích chỉ cần tạo đối tượng này rồi gọi PaymentFlow.
public class PaymentRequest {

    public static final String CATEGORY_ELECTRICITY = "electricity";
    public static final String CATEGORY_WATER = "water";
    public static final String CATEGORY_PHONE_TOPUP = "phone_topup";
    public static final String CATEGORY_MOVIE = "movie";
    public static final String CATEGORY_FLIGHT = "flight";
    public static final String CATEGORY_HOTEL = "hotel";
    public static final String CATEGORY_SHOPPING = "shopping";

    private final String fromAccountNumber;
    private final long amount;
    private final String description;
    private final String category;
    private final String relatedId;
    private final String payeeName;
    private final String summary;
    private final String receiptTitle;

    public PaymentRequest(String fromAccountNumber,
                          long amount,
                          String description,
                          String category,
                          String relatedId,
                          String payeeName,
                          String summary,
                          String receiptTitle) {
        this.fromAccountNumber = fromAccountNumber;
        this.amount = amount;
        this.description = description;
        this.category = category;
        this.relatedId = relatedId;
        this.payeeName = payeeName;
        this.summary = summary;
        this.receiptTitle = receiptTitle;
    }

    public String getFromAccountNumber() {
        return this.fromAccountNumber;
    }

    public long getAmount() {
        return this.amount;
    }

    public String getDescription() {
        return this.description;
    }

    public String getCategory() {
        return this.category;
    }

    // ID hoá đơn, vé, đơn hàng liên quan (có thể null).
    public String getRelatedId() {
        return this.relatedId;
    }

    public String getPayeeName() {
        return this.payeeName;
    }

    // Dòng tóm tắt hiển thị ở màn OTP.
    public String getSummary() {
        return this.summary;
    }

    public String getReceiptTitle() {
        return this.receiptTitle;
    }
}