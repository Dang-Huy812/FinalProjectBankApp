package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;

import com.example.finalprojectbankapp.data.model.Bill;
import com.example.finalprojectbankapp.data.model.Provider;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class BillRepository {

    private static final String COLLECTION_PROVIDERS = "providers";
    private static final String COLLECTION_BILLS = "bills";

    private final FirebaseFirestore firebaseFirestore =
            FirebaseFirestore.getInstance();

    public interface ProviderListCallback {
        void onSuccess(List<Provider> providers);

        void onError(String message);
    }

    public interface BillCallback {
        // bill là null nếu không có hoá đơn chưa thanh toán.
        void onSuccess(Bill bill);

        void onError(String message);
    }

    public void loadProviders(String type, final ProviderListCallback callback) {
        firebaseFirestore.collection(COLLECTION_PROVIDERS)
                .whereEqualTo("type", type)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        List<Provider> providers = new ArrayList<Provider>();

                        for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                            Provider provider = document.toObject(Provider.class);

                            if (provider != null) {
                                provider.setProviderId(document.getId());
                                providers.add(provider);
                            }
                        }

                        callback.onSuccess(providers);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(
                                "Không tải được nhà cung cấp: " + exception.getMessage()
                        );
                    }
                });
    }

    // Tìm hoá đơn chưa thanh toán của một mã khách hàng. Có nhiều kỳ thì lấy kỳ cũ nhất.
    public void findUnpaidBill(String providerId,
                               String customerCode,
                               final BillCallback callback) {
        firebaseFirestore.collection(COLLECTION_BILLS)
                .whereEqualTo("providerId", providerId)
                .whereEqualTo("customerCode", customerCode)
                .whereEqualTo("status", Bill.STATUS_UNPAID)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        Bill oldestBill = null;

                        for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                            Bill bill = document.toObject(Bill.class);

                            if (bill == null) {
                                continue;
                            }

                            bill.setBillId(document.getId());

                            if (oldestBill == null
                                    || isEarlier(bill.getPeriod(), oldestBill.getPeriod())) {
                                oldestBill = bill;
                            }
                        }

                        callback.onSuccess(oldestBill);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(
                                "Không tra cứu được hoá đơn: " + exception.getMessage()
                        );
                    }
                });
    }

    // Kỳ có dạng yyyy-MM nên so sánh chuỗi là so sánh thời gian.
    private boolean isEarlier(String period, String otherPeriod) {
        if (period == null) {
            return false;
        }

        if (otherPeriod == null) {
            return true;
        }

        return period.compareTo(otherPeriod) < 0;
    }
}