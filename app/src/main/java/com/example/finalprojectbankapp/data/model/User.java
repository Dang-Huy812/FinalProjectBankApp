package com.example.finalprojectbankapp.data.model;

import com.google.firebase.firestore.Exclude;

public class User {

    public static final String ROLE_CUSTOMER = "customer";
    public static final String ROLE_OFFICER = "officer";
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_LOCKED = "locked";

    private String uid;
    private String email;
    private String role;
    private String status;

    public User() {
    }

    public String getUid() {
        return this.uid;
    }

    public String getEmail() {
        return this.email;
    }

    public String getRole() {
        return this.role;
    }

    public String getStatus() {
        return this.status;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public void setStatus(String status) {
        this.status = status;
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
}