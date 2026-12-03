package com.example.finalprojectbankapp.data.model;

import java.util.Date;

// Dữ liệu officer nhập trên form tạo khách hàng.
public class CreateCustomerRequest {

    private final String fullName;
    private final String nationalId;
    private final String phone;
    private final String email;
    private final String address;
    private final Date dateOfBirth;
    private final String temporaryPassword;

    public CreateCustomerRequest(String fullName, String nationalId, String phone,
                                 String email, String address, Date dateOfBirth,
                                 String temporaryPassword) {
        this.fullName = fullName;
        this.nationalId = nationalId;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.dateOfBirth = dateOfBirth;
        this.temporaryPassword = temporaryPassword;
    }

    public String getFullName() {
        return this.fullName;
    }

    public String getNationalId() {
        return this.nationalId;
    }

    public String getPhone() {
        return this.phone;
    }

    public String getEmail() {
        return this.email;
    }

    public String getAddress() {
        return this.address;
    }

    public Date getDateOfBirth() {
        return this.dateOfBirth;
    }

    public String getTemporaryPassword() {
        return this.temporaryPassword;
    }
}