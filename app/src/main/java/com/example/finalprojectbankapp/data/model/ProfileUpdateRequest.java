
package com.example.finalprojectbankapp.data.model;

public class ProfileUpdateRequest {

    private String phone;
    private String address;
    private String avatarUrl;

    public ProfileUpdateRequest() {
    }

    public ProfileUpdateRequest(String phone, String address, String avatarUrl) {
        this.phone = phone;
        this.address = address;
        this.avatarUrl = avatarUrl;
    }

    public String getPhone() {
        return this.phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return this.address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getAvatarUrl() {
        return this.avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}
