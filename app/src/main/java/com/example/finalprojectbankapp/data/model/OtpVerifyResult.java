package com.example.finalprojectbankapp.data.model;

import com.example.finalprojectbankapp.util.OtpPolicy;

// Kết quả một lần kiểm tra mã OTP.
public class OtpVerifyResult {

    private final OtpPolicy.VerifyOutcome outcome;
    private final int attemptsLeft;

    public OtpVerifyResult(OtpPolicy.VerifyOutcome outcome, int attemptsLeft) {
        this.outcome = outcome;
        this.attemptsLeft = attemptsLeft;
    }

    public OtpPolicy.VerifyOutcome getOutcome() {
        return this.outcome;
    }

    public int getAttemptsLeft() {
        return this.attemptsLeft;
    }
}
