
package com.example.finalprojectbankapp.ui.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.ui.common.SessionViewModel;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class CustomerHomeActivity extends AppCompatActivity {

    private TextView textViewUserEmail;
    private TextView textViewTotalAssets;
    private TextView textViewTotalDebt;
    private TextView textViewError;
    private TextView textViewEmpty;
    private MaterialButton buttonOpenInterbank;

    private ProgressBar progressBarHome;
    private RecyclerView recyclerViewAccounts;

    private MaterialButton buttonLogout;
    private MaterialButton buttonOpenProfile;
    private MaterialButton buttonOpenTransfer;
    private MaterialButton buttonOpenHistory;
    private MaterialButton buttonOpenBillPayment;
    private AccountAdapter accountAdapter;

    private SessionViewModel sessionViewModel;
    private HomeViewModel homeViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_home);

        findViews();

        sessionViewModel = new ViewModelProvider(this)
                .get(SessionViewModel.class);

        homeViewModel = new ViewModelProvider(this)
                .get(HomeViewModel.class);

        String userEmail = getIntent().getStringExtra(
                ScreenNavigator.EXTRA_USER_EMAIL
        );

        if (userEmail == null) {
            userEmail = "";
        }

        textViewUserEmail.setText("Xin chào, " + userEmail);

        setupRecyclerView();
        observeAccounts();

        homeViewModel.startObserving();

        buttonLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sessionViewModel.signOut();
                ScreenNavigator.openLoginScreen(CustomerHomeActivity.this);
            }
        });

        buttonOpenTransfer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(
                        CustomerHomeActivity.this,
                        TransferActivity.class
                );

                startActivity(intent);
            }
        });

        buttonOpenProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(
                        CustomerHomeActivity.this,
                        ProfileActivity.class
                );

                startActivity(intent);
            }
        });

        buttonOpenBillPayment.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(
                        CustomerHomeActivity.this,
                        BillPaymentActivity.class
                );

                startActivity(intent);
            }
        });

        buttonOpenHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(
                        CustomerHomeActivity.this,
                        TransactionHistoryActivity.class
                );

                startActivity(intent);
            }
        });

        buttonOpenInterbank.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(
                        CustomerHomeActivity.this,
                        InterbankActivity.class
                );

                startActivity(intent);
            }
        });
    }

    private void findViews() {
        textViewUserEmail = findViewById(R.id.textViewUserEmail);
        textViewTotalAssets = findViewById(R.id.textViewTotalAssets);
        textViewTotalDebt = findViewById(R.id.textViewTotalDebt);
        textViewError = findViewById(R.id.textViewError);
        textViewEmpty = findViewById(R.id.textViewEmpty);
        buttonOpenInterbank = findViewById(R.id.buttonOpenInterbank);
        progressBarHome = findViewById(R.id.progressBarHome);
        recyclerViewAccounts = findViewById(R.id.recyclerViewAccounts);

        buttonLogout = findViewById(R.id.buttonLogout);
        buttonOpenProfile = findViewById(R.id.buttonOpenProfile);
        buttonOpenTransfer = findViewById(R.id.buttonOpenTransfer);
        buttonOpenHistory = findViewById(R.id.buttonOpenHistory);
        buttonOpenBillPayment = findViewById(R.id.buttonOpenBillPayment);
    }

    private void setupRecyclerView() {
        accountAdapter = new AccountAdapter(
                new AccountAdapter.OnAccountClickListener() {
                    @Override
                    public void onAccountClick(Account account) {
                        ScreenNavigator.openAccountDetailScreen(
                                CustomerHomeActivity.this,
                                account.getAccountNumber()
                        );
                    }
                }
        );

        recyclerViewAccounts.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerViewAccounts.setAdapter(accountAdapter);
    }

    private void observeAccounts() {
        homeViewModel.getAccountsResult().observe(
                this,
                new Observer<Resource<List<Account>>>() {
                    @Override
                    public void onChanged(Resource<List<Account>> resource) {
                        showAccountsResult(resource);
                    }
                }
        );
    }

    private void showAccountsResult(Resource<List<Account>> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarHome.setVisibility(View.VISIBLE);
            textViewError.setVisibility(View.GONE);
            return;
        }

        progressBarHome.setVisibility(View.GONE);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        textViewError.setVisibility(View.GONE);

        List<Account> accounts = resource.getData();

        accountAdapter.setAccounts(accounts);

        if (accounts.isEmpty()) {
            textViewEmpty.setVisibility(View.VISIBLE);
        } else {
            textViewEmpty.setVisibility(View.GONE);
        }

        long totalAssets = HomeViewModel.calculateTotalAssets(accounts);

        textViewTotalAssets.setText(
                MoneyFormatter.formatVnd(totalAssets)
        );

        long totalDebt = HomeViewModel.calculateTotalDebt(accounts);

        if (totalDebt > 0) {
            textViewTotalDebt.setText(
                    "Dư nợ vay: " + MoneyFormatter.formatVnd(totalDebt)
            );

            textViewTotalDebt.setVisibility(View.VISIBLE);
        } else {
            textViewTotalDebt.setVisibility(View.GONE);
        }
    }
}
