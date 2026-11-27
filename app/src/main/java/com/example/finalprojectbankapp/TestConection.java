package com.example.finalprojectbankapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class TestConection extends AppCompatActivity {
    private TextView textView;
    private Button btn;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle saveInstanceState) {
        super.onCreate(saveInstanceState);
        setContentView(R.layout.activity_main);

        // Ánh xạ View từ layout activity_main.xml
        textView = findViewById(R.id.tvKetQua);
        btn = findViewById(R.id.btnTest);

        db = FirebaseFirestore.getInstance();

        // Chuẩn bị dữ liệu
        Map<String, Object> taikhoan = new HashMap<>();
        taikhoan.put("ThoiGianTao", "22/10/2024");

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                db.collection("TaiKhoan").document("Tk1").set(taikhoan, SetOptions.merge())
                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                        @Override
                        public void onSuccess(Void unused) {
                            textView.setText("Thành công");
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            textView.setText("Thất bại: " + e.getMessage());
                        }
                    });
            }
        });
    }
}