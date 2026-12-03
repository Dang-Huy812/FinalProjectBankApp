package com.example.finalprojectbankapp.ui.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.ui.common.SessionViewModel;
import com.google.android.material.button.MaterialButton;

public class CustomerHomeActivity extends AppCompatActivity {

    private TextView textViewUserEmail;
    private MaterialButton buttonLogout;
    private SessionViewModel sessionViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_home);

        textViewUserEmail = findViewById(R.id.textViewUserEmail);
        buttonLogout = findViewById(R.id.buttonLogout);
        sessionViewModel = new ViewModelProvider(this).get(SessionViewModel.class);

        String userEmail = getIntent().getStringExtra(ScreenNavigator.EXTRA_USER_EMAIL);
        if (userEmail == null) {
            userEmail = "";
        }
        textViewUserEmail.setText("Xin chào, " + userEmail);

        buttonLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sessionViewModel.signOut();
                ScreenNavigator.openLoginScreen(CustomerHomeActivity.this);
            }
        });
    }
}