package com.example.finalprojectbankapp.data.model;

import java.util.ArrayList;
import java.util.List;

public class CustomerListItem {

    private User customer;
    private List<String> accountNumbers;

    public CustomerListItem(User customer, List<String> accountNumbers) {
        this.customer = customer;
        this.accountNumbers = accountNumbers;
    }

    public User getCustomer() {
        return this.customer;
    }

    public List<String> getAccountNumbers() {
        return this.accountNumbers;
    }

    public boolean matches(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return true;
        }

        String searchText = keyword.trim().toLowerCase();

        if (customer.getFullName() != null
                && customer.getFullName().toLowerCase().contains(searchText)) {
            return true;
        }

        if (customer.getPhone() != null
                && customer.getPhone().contains(searchText)) {
            return true;
        }

        for (String accountNumber : accountNumbers) {
            if (accountNumber.contains(searchText)) {
                return true;
            }
        }

        return false;
    }
}