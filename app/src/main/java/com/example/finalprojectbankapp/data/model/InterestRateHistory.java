package com.example.finalprojectbankapp.data.model;

import com.google.firebase.Timestamp;

// Một lần đổi lãi suất, lưu ở interest_rates/term_N/history/{id}.
public class InterestRateHistory {

    // oldRate là null nếu đây là lần thiết lập đầu tiên.
    private Double oldRate;
    private Double newRate;
    private String changedBy;
    private Timestamp changedAt;

    public InterestRateHistory() {
    }

    public Double getOldRate() {
        return this.oldRate;
    }

    public void setOldRate(Double oldRate) {
        this.oldRate = oldRate;
    }

    public Double getNewRate() {
        return this.newRate;
    }

    public void setNewRate(Double newRate) {
        this.newRate = newRate;
    }

    public String getChangedBy() {
        return this.changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public Timestamp getChangedAt() {
        return this.changedAt;
    }

    public void setChangedAt(Timestamp changedAt) {
        this.changedAt = changedAt;
    }
}