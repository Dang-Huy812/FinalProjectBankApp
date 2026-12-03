package com.example.finalprojectbankapp.ui.officer;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.ui.common.SessionViewModel;
import com.google.android.material.button.MaterialButton;

public class OfficerHomeActivity extends AppCompatActivity {

    private TextView textViewUserEmail;
    private MaterialButton buttonCreateCustomer;
    private MaterialButton buttonOpenAccount;
    private MaterialButton buttonInterestRates;
    private MaterialButton buttonLogout;
    private MaterialButton buttonManageCustomers;
    private SessionViewModel sessionViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String userRole = getIntent().getStringExtra(ScreenNavigator.EXTRA_USER_ROLE);
        if (!User.ROLE_OFFICER.equals(userRole)) {
            ScreenNavigator.openLoginScreen(this);
            return;
        }

        setContentView(R.layout.activity_officer_home);

        textViewUserEmail = findViewById(R.id.textViewUserEmail);
        buttonCreateCustomer = findViewById(R.id.buttonCreateCustomer);
        buttonOpenAccount = findViewById(R.id.buttonOpenAccount);
        buttonInterestRates = findViewById(R.id.buttonInterestRates);
        buttonLogout = findViewById(R.id.buttonLogout);
        buttonManageCustomers = findViewById(R.id.buttonManageCustomers);
        sessionViewModel = new ViewModelProvider(this).get(SessionViewModel.class);

        String userEmail = getIntent().getStringExtra(ScreenNavigator.EXTRA_USER_EMAIL);
        if (userEmail == null) {
            userEmail = "";
        }
        textViewUserEmail.setText("Xin chào, " + userEmail);

        buttonCreateCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ScreenNavigator.openOfficerScreen(
                        OfficerHomeActivity.this, CreateCustomerActivity.class);
            }
        });

        buttonOpenAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ScreenNavigator.openOfficerScreen(
                        OfficerHomeActivity.this, OpenAccountActivity.class);
            }
        });

        buttonManageCustomers.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ScreenNavigator.openOfficerScreen(
                        OfficerHomeActivity.this,
                        CustomerListActivity.class
                );
            }
        });

        buttonInterestRates.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ScreenNavigator.openOfficerScreen(
                        OfficerHomeActivity.this, InterestRateActivity.class);
            }
        });

        buttonLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sessionViewModel.signOut();
                ScreenNavigator.openLoginScreen(OfficerHomeActivity.this);
            }
        });
    }
}