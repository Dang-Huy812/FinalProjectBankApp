
package com.example.finalprojectbankapp.ui.officer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.app.ActionBar;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.CustomerListItem;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.Resource;

import java.util.ArrayList;
import java.util.List;

public class CustomerListActivity extends AppCompatActivity {

    private EditText editTextSearchCustomer;
    private TextView textViewCustomerError;
    private ProgressBar progressBarCustomers;
    private RecyclerView recyclerViewCustomers;

    private CustomerListViewModel customerListViewModel;
    private CustomerAdapter customerAdapter;

    private final List<CustomerListItem> originalCustomerList =
            new ArrayList<CustomerListItem>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String userRole = getIntent().getStringExtra(
                ScreenNavigator.EXTRA_USER_ROLE
        );

        if (!User.ROLE_OFFICER.equals(userRole)) {
            finish();
            return;
        }

        setContentView(R.layout.activity_customer_list);
        setTitle("Quản lý khách hàng");
        ActionBar actionBar = getSupportActionBar();

        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();
        setupRecyclerView();
        setupSearch();

        customerListViewModel = new ViewModelProvider(this)
                .get(CustomerListViewModel.class);

        observeCustomers();

        if (customerListViewModel.getCustomersResult().getValue() == null) {
            customerListViewModel.loadCustomers();
        }
    }

    private void findViews() {
        editTextSearchCustomer = findViewById(R.id.editTextSearchCustomer);
        textViewCustomerError = findViewById(R.id.textViewCustomerError);
        progressBarCustomers = findViewById(R.id.progressBarCustomers);
        recyclerViewCustomers = findViewById(R.id.recyclerViewCustomers);
    }

    private void setupRecyclerView() {
        customerAdapter = new CustomerAdapter(
                new CustomerAdapter.OnCustomerClickListener() {
                    @Override
                    public void onCustomerClick(User customer) {
                        openCustomerDetail(customer);
                    }
                }
        );

        recyclerViewCustomers.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerViewCustomers.setAdapter(customerAdapter);
    }

    private void setupSearch() {
        editTextSearchCustomer.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence sequence,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence sequence,
                    int start,
                    int before,
                    int count) {

                customerAdapter.filterCustomers(
                        sequence.toString(),
                        originalCustomerList
                );
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void observeCustomers() {
        customerListViewModel.getCustomersResult().observe(
                this,
                new Observer<Resource<List<CustomerListItem>>>() {
                    @Override
                    public void onChanged(
                            Resource<List<CustomerListItem>> resource) {

                        showCustomersResult(resource);
                    }
                }
        );
    }

    private void showCustomersResult(
            Resource<List<CustomerListItem>> resource) {

        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            progressBarCustomers.setVisibility(View.VISIBLE);
            textViewCustomerError.setVisibility(View.GONE);
            return;
        }

        progressBarCustomers.setVisibility(View.GONE);

        if (resource.getState() == Resource.State.ERROR) {
            textViewCustomerError.setText(resource.getMessage());
            textViewCustomerError.setVisibility(View.VISIBLE);
            return;
        }

        originalCustomerList.clear();
        originalCustomerList.addAll(resource.getData());

        customerAdapter.setCustomers(originalCustomerList);

        if (originalCustomerList.isEmpty()) {
            textViewCustomerError.setText("Chưa có khách hàng nào");
            textViewCustomerError.setVisibility(View.VISIBLE);
        } else {
            textViewCustomerError.setVisibility(View.GONE);
        }
    }

    private void openCustomerDetail(User customer) {
        Intent intent = new Intent(
                CustomerListActivity.this,
                CustomerDetailActivity.class
        );

        intent.putExtra("customer_uid", customer.getUid());
        intent.putExtra(
                ScreenNavigator.EXTRA_USER_ROLE,
                User.ROLE_OFFICER
        );

        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (customerListViewModel != null) {
            customerListViewModel.loadCustomers();
        }
    }
}
