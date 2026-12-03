package com.example.finalprojectbankapp.data.payment;

import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Transaction;

// Strategy: phần nghiệp vụ riêng của từng tiện ích, chạy TRONG cùng runTransaction với việc trừ tiền.
// Quy tắc Firestore: ĐỌC hết trước rồi mới GHI, nên tách làm hai bước.
public interface PaymentEffect {

    // Bước ĐỌC và kiểm tra. Chỉ được gọi transaction.get(...). Ném lỗi nếu không hợp lệ.
    void readAndValidate(Transaction transaction, PaymentRequest request)
            throws FirebaseFirestoreException;

    // Bước GHI. Chỉ được gọi sau khi mọi lệnh đọc đã xong.
    void write(Transaction transaction,
               PaymentRequest request,
               String ownerUid,
               String transactionId) throws FirebaseFirestoreException;
}