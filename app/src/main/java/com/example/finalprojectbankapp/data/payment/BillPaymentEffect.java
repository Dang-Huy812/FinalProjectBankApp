package com.example.finalprojectbankapp.data.payment;

import com.example.finalprojectbankapp.data.model.Bill;
import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Transaction;

import java.util.HashMap;
import java.util.Map;

// Trả hoá đơn điện/nước: kiểm tra hoá đơn còn chưa trả, đúng số tiền, rồi đổi status = paid.
public class BillPaymentEffect implements PaymentEffect {

    private static final String COLLECTION_BILLS = "bills";

    private DocumentReference billReference;

    @Override
    public void readAndValidate(Transaction transaction, PaymentRequest request)
            throws FirebaseFirestoreException {
        String billId = request.getRelatedId();

        if (billId == null || billId.trim().isEmpty()) {
            throw reject("Thiếu mã hoá đơn");
        }

        billReference = FirebaseFirestore.getInstance()
                .collection(COLLECTION_BILLS)
                .document(billId);

        DocumentSnapshot billSnapshot = transaction.get(billReference);

        if (!billSnapshot.exists()) {
            throw reject("Hoá đơn không tồn tại");
        }

        if (!Bill.STATUS_UNPAID.equals(billSnapshot.getString("status"))) {
            throw reject("Hoá đơn này đã được thanh toán");
        }

        Long billAmount = billSnapshot.getLong("amount");

        if (billAmount == null || billAmount.longValue() != request.getAmount()) {
            throw reject("Số tiền hoá đơn đã thay đổi, vui lòng tra cứu lại");
        }
    }

    @Override
    public void write(Transaction transaction,
                      PaymentRequest request,
                      String ownerUid,
                      String transactionId) throws FirebaseFirestoreException {
        Map<String, Object> updates = new HashMap<String, Object>();
        updates.put("status", Bill.STATUS_PAID);
        updates.put("paidBy", ownerUid);
        updates.put("paidAt", FieldValue.serverTimestamp());
        updates.put("transactionId", transactionId);

        transaction.update(billReference, updates);
    }

    private FirebaseFirestoreException reject(String message) {
        return new FirebaseFirestoreException(
                message,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION
        );
    }
}