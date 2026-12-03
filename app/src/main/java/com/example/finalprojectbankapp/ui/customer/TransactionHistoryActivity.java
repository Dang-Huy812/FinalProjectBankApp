
package com.example.finalprojectbankapp.ui.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class TransactionHistoryActivity extends AppCompatActivity {

    private EditText editTextAccountNumber;
    private Spinner spinnerTransactionType;
    private MaterialButton buttonFilter;
    private MaterialButton buttonLoadMore;

    private ProgressBar progressBar;
    private TextView textViewError;
    private TextView textViewEmpty;
    private RecyclerView recyclerView;

    private TransactionHistoryAdapter adapter;
    private HistoryViewModel historyViewModel;

    private final String[] transactionTypeLabels = {
            "Tất cả giao dịch",
            "Nạp tiền",
            "Rút tiền",
            "Chuyển tiền",
            "Nhận tiền",
            "Chuyển liên ngân hàng",
            "Thanh toán",
            "Nạp tiền VNPay"
    };

    private final String[] transactionTypeValues = {
            "",
            TransactionRecord.TYPE_DEPOSIT,
            TransactionRecord.TYPE_WITHDRAW,
            TransactionRecord.TYPE_TRANSFER_OUT,
            TransactionRecord.TYPE_TRANSFER_IN,
            TransactionRecord.TYPE_INTERBANK_OUT,
            TransactionRecord.TYPE_PAYMENT,
            TransactionRecord.TYPE_VNPAY_TOPUP
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        setTitle("Lịch sử giao dịch");

        ActionBar actionBar = getSupportActionBar();

        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();
        setupSpinner();
        setupRecyclerView();

        historyViewModel = new ViewModelProvider(this)
                .get(HistoryViewModel.class);

        observeHistory();
        observeHasMore();

        buttonFilter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                applyFilter();
            }
        });

        buttonLoadMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                historyViewModel.loadNextPage();
            }
        });

        loadAllHistory();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        editTextAccountNumber = findViewById(
                R.id.editTextAccountNumber
        );

        spinnerTransactionType = findViewById(
                R.id.spinnerTransactionType
        );

        buttonFilter = findViewById(
                R.id.buttonFilterHistory
        );

        buttonLoadMore = findViewById(
                R.id.buttonLoadMoreHistory
        );

        progressBar = findViewById(
                R.id.progressBarHistory
        );

        textViewError = findViewById(
                R.id.textViewHistoryError
        );

        textViewEmpty = findViewById(
                R.id.textViewHistoryEmpty
        );

        recyclerView = findViewById(
                R.id.recyclerViewHistory
        );
    }

    private void setupSpinner() {
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                transactionTypeLabels
        );

        spinnerAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerTransactionType.setAdapter(spinnerAdapter);
    }

    private void setupRecyclerView() {
        adapter = new TransactionHistoryAdapter();

        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerView.setAdapter(adapter);
    }

    private void observeHistory() {
        historyViewModel.getHistoryResult().observe(
                this,
                new Observer<Resource<List<TransactionRecord>>>() {
                    @Override
                    public void onChanged(
                            Resource<List<TransactionRecord>> resource
                    ) {
                        showHistoryResult(resource);
                    }
                }
        );
    }

    private void observeHasMore() {
        historyViewModel.getHasMoreResult().observe(
                this,
                new Observer<Boolean>() {
                    @Override
                    public void onChanged(Boolean hasMore) {
                        if (hasMore != null && hasMore.booleanValue()) {
                            buttonLoadMore.setVisibility(View.VISIBLE);
                        } else {
                            buttonLoadMore.setVisibility(View.GONE);
                        }
                    }
                }
        );
    }

    private void loadAllHistory() {
        historyViewModel.loadFirstPage(
                null,
                null,
                null,
                null
        );
    }

    private void applyFilter() {
        String accountNumber = editTextAccountNumber.getText()
                .toString()
                .trim();

        if (accountNumber.isEmpty()) {
            accountNumber = null;
        }

        int selectedPosition = spinnerTransactionType.getSelectedItemPosition();

        String transactionType = null;

        if (selectedPosition >= 0
                && selectedPosition < transactionTypeValues.length) {

            String selectedValue = transactionTypeValues[selectedPosition];

            if (!selectedValue.isEmpty()) {
                transactionType = selectedValue;
            }
        }

        historyViewModel.loadFirstPage(
                accountNumber,
                transactionType,
                null,
                null
        );
    }

    private void showHistoryResult(
            Resource<List<TransactionRecord>> resource
    ) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBar.setVisibility(View.VISIBLE);
            textViewError.setVisibility(View.GONE);
            textViewEmpty.setVisibility(View.GONE);
            buttonFilter.setEnabled(false);
            return;
        }

        progressBar.setVisibility(View.GONE);
        buttonFilter.setEnabled(true);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            textViewEmpty.setVisibility(View.GONE);
            return;
        }

        textViewError.setVisibility(View.GONE);

        List<TransactionRecord> transactions = resource.getData();

        adapter.setTransactions(transactions);

        if (transactions == null || transactions.isEmpty()) {
            textViewEmpty.setVisibility(View.VISIBLE);
        } else {
            textViewEmpty.setVisibility(View.GONE);
        }
    }
}
