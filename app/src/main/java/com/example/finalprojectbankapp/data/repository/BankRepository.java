package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;

import com.example.finalprojectbankapp.data.model.Bank;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class BankRepository {

    private static final String COLLECTION_BANKS = "banks";

    private final FirebaseFirestore firestore =
            FirebaseFirestore.getInstance();

    public interface BankListCallback {
        void onSuccess(List<Bank> banks);

        void onError(String message);
    }

    public void getBanks(final BankListCallback callback) {
        firestore.collection(COLLECTION_BANKS)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        List<Bank> banks = new ArrayList<Bank>();

                        for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                            Bank bank = document.toObject(Bank.class);

                            if (bank == null) {
                                continue;
                            }

                            bank.setBankCode(document.getId());
                            banks.add(bank);
                        }

                        callback.onSuccess(banks);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(
                                "Không thể tải danh sách ngân hàng: "
                                        + exception.getMessage()
                        );
                    }
                });
    }
}