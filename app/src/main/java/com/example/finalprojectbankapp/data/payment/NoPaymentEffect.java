package com.example.finalprojectbankapp.data.payment;

import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.google.firebase.firestore.Transaction;

// Tiện ích không có thao tác phụ nào ngoài trừ tiền.
public class NoPaymentEffect implements PaymentEffect {

    @Override
    public void readAndValidate(Transaction transaction, PaymentRequest request) {
    }

    @Override
    public void write(Transaction transaction,
                      PaymentRequest request,
                      String ownerUid,
                      String transactionId) {
    }
}