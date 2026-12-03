package com.example.finalprojectbankapp.data.model;

// Thông tin một mã OTP vừa được phát hành (chỉ giữ trong bộ nhớ, không lưu mã thật xuống Firestore).
public class OtpSession {

    private final String otpId;
    private final long issuedAtMillis;
    private final long expiresAtMillis;

    public OtpSession(String otpId, long issuedAtMillis, long expiresAtMillis) {
        this.otpId = otpId;
        this.issuedAtMillis = issuedAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    public String getOtpId() {
        return this.otpId;
    }

    public long getIssuedAtMillis() {
        return this.issuedAtMillis;
    }

    public long getExpiresAtMillis() {
        return this.expiresAtMillis;
    }
}
