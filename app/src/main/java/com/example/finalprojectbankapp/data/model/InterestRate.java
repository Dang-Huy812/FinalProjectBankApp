package com.example.finalprojectbankapp.data.model;

import com.google.firebase.Timestamp;

// Lãi suất tiết kiệm theo kỳ hạn, lưu ở interest_rates/term_<số tháng>.
public class InterestRate {

    // Các kỳ hạn của ngân hàng (0 = không kỳ hạn).
    public static final long[] TERM_MONTHS_OPTIONS = new long[]{0L, 3L, 6L, 12L};

    // Lãi suất mặc định (%/năm), cùng thứ tự với TERM_MONTHS_OPTIONS.
    public static final double[] DEFAULT_ANNUAL_RATES = new double[]{0.5, 3.5, 4.5, 5.5};

    private Long termMonths;
    private Double annualRate;
    private String updatedBy;
    private Timestamp updatedAt;

    public InterestRate() {
    }

    // 6 -> "term_6"
    public static String buildDocumentId(long termMonths) {
        return "term_" + termMonths;
    }

    // 0 -> "Không kỳ hạn", 6 -> "6 tháng"
    public static String getTermLabel(long termMonths) {
        if (termMonths == 0L) {
            return "Không kỳ hạn";
        }
        return termMonths + " tháng";
    }

    public Long getTermMonths() {
        return this.termMonths;
    }

    public void setTermMonths(Long termMonths) {
        this.termMonths = termMonths;
    }

    public Double getAnnualRate() {
        return this.annualRate;
    }

    public void setAnnualRate(Double annualRate) {
        this.annualRate = annualRate;
    }

    public String getUpdatedBy() {
        return this.updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Timestamp getUpdatedAt() {
        return this.updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}