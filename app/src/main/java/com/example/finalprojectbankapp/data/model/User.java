package com.example.finalprojectbankapp.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

public class User {

    public static final String ROLE_CUSTOMER = "customer";
    public static final String ROLE_OFFICER = "officer";
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_LOCKED = "locked";
    public static final String KYC_NONE = "none";
    public static final String KYC_VERIFIED = "verified";

    private String uid;
    private String email;
    private String role;
    private String status;
    private String fullName;
    private String nationalId;
    private String phone;
    private String contactEmail;
    private String address;
    private Timestamp dateOfBirth;
    private String avatarUrl;
    private String kycStatus;
    private String kycBy;
    private Timestamp kycAt;
    private String createdBy;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public User() {
    }

    public String getUid() {
        return this.uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getEmail() {
        return this.email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return this.role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return this.status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getFullName() {
        return this.fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getNationalId() {
        return this.nationalId;
    }

    public void setNationalId(String nationalId) {
        this.nationalId = nationalId;
    }

    public String getPhone() {
        return this.phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getContactEmail() {
        return this.contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getAddress() {
        return this.address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Timestamp getDateOfBirth() {
        return this.dateOfBirth;
    }

    public void setDateOfBirth(Timestamp dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getAvatarUrl() {
        return this.avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getKycStatus() {
        return this.kycStatus;
    }

    public void setKycStatus(String kycStatus) {
        this.kycStatus = kycStatus;
    }

    public String getKycBy() {
        return this.kycBy;
    }

    public void setKycBy(String kycBy) {
        this.kycBy = kycBy;
    }

    public Timestamp getKycAt() {
        return this.kycAt;
    }

    public void setKycAt(Timestamp kycAt) {
        this.kycAt = kycAt;
    }

    public String getCreatedBy() {
        return this.createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Timestamp getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return this.updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Exclude
    public boolean isOfficer() {
        return ROLE_OFFICER.equals(this.role);
    }

    @Exclude
    public boolean isCustomer() {
        return ROLE_CUSTOMER.equals(this.role);
    }

    @Exclude
    public boolean isLocked() {
        return STATUS_LOCKED.equals(this.status);
    }

    @Exclude
    public boolean isActive() {
        return STATUS_ACTIVE.equals(this.status);
    }

    @Exclude
    public boolean isKycVerified() {
        return KYC_VERIFIED.equals(this.kycStatus);
    }
}