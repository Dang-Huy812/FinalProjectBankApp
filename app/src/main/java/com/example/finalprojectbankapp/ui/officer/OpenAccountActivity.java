package com.example.finalprojectbankapp.ui.officer;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.OpenAccountRequest;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class OpenAccountActivity extends AppCompatActivity {

    private static final long MAXIMUM_AMOUNT = 1000000000000L;
    private static final double INVALID_NUMBER = -1.0;
    private static final double MAXIMUM_INTEREST_RATE = 100.0;
    private static final int MAXIMUM_MORTGAGE_MONTHS = 600;

    private static final String[] ACCOUNT_TYPE_LABELS = new String[]{
            "Checking (thanh toán)", "Saving (tiết kiệm)", "Mortgage (vay thế chấp)"};
    private static final String[] ACCOUNT_TYPE_VALUES = new String[]{
            Account.TYPE_CHECKING, Account.TYPE_SAVING, Account.TYPE_MORTGAGE};

    private static final String[] SAVING_TERM_LABELS = new String[]{
            "Không kỳ hạn", "3 tháng", "6 tháng", "12 tháng"};
    private static final long[] SAVING_TERM_VALUES = new long[]{0L, 3L, 6L, 12L};

    private static final String[] FREQUENCY_LABELS = new String[]{
            "Hàng tháng", "2 tuần một lần"};
    private static final String[] FREQUENCY_VALUES = new String[]{
            Account.FREQUENCY_MONTHLY, Account.FREQUENCY_BIWEEKLY};

    private Spinner spinnerCustomer;
    private Spinner spinnerAccountType;
    private Spinner spinnerSavingTerm;
    private Spinner spinnerPaymentFrequency;

    private LinearLayout layoutSavingFields;
    private LinearLayout layoutMortgageFields;

    private TextInputLayout textInputLayoutAmount;
    private TextInputLayout textInputLayoutInterestRate;
    private TextInputLayout textInputLayoutMortgageMonths;
    private TextInputEditText editTextAmount;
    private TextInputEditText editTextInterestRate;
    private TextInputEditText editTextMortgageMonths;

    private TextView textViewError;
    private TextView textViewSuccess;
    private ProgressBar progressBarOpen;
    private MaterialButton buttonOpenAccount;

    private OpenAccountViewModel openAccountViewModel;
    private List<User> customerList = new ArrayList<User>();
    private String submittedCustomerName = "";
    private String submittedTypeLabel = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String userRole = getIntent().getStringExtra(ScreenNavigator.EXTRA_USER_ROLE);
        if (!User.ROLE_OFFICER.equals(userRole)) {
            finish();
            return;
        }

        setContentView(R.layout.activity_open_account);
        setTitle("Mở tài khoản");
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();
        setupFixedSpinners();

        openAccountViewModel = new ViewModelProvider(this).get(OpenAccountViewModel.class);
        observeCustomers();
        observeOpenResult();

        if (openAccountViewModel.getCustomersResult().getValue() == null) {
            openAccountViewModel.loadCustomers();
        }

        buttonOpenAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                handleOpenClick();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        spinnerCustomer = findViewById(R.id.spinnerCustomer);
        spinnerAccountType = findViewById(R.id.spinnerAccountType);
        spinnerSavingTerm = findViewById(R.id.spinnerSavingTerm);
        spinnerPaymentFrequency = findViewById(R.id.spinnerPaymentFrequency);

        layoutSavingFields = findViewById(R.id.layoutSavingFields);
        layoutMortgageFields = findViewById(R.id.layoutMortgageFields);

        textInputLayoutAmount = findViewById(R.id.textInputLayoutAmount);
        textInputLayoutInterestRate = findViewById(R.id.textInputLayoutInterestRate);
        textInputLayoutMortgageMonths = findViewById(R.id.textInputLayoutMortgageMonths);
        editTextAmount = findViewById(R.id.editTextAmount);
        editTextInterestRate = findViewById(R.id.editTextInterestRate);
        editTextMortgageMonths = findViewById(R.id.editTextMortgageMonths);

        textViewError = findViewById(R.id.textViewError);
        textViewSuccess = findViewById(R.id.textViewSuccess);
        progressBarOpen = findViewById(R.id.progressBarOpen);
        buttonOpenAccount = findViewById(R.id.buttonOpenAccount);
    }

    private void setupFixedSpinners() {
        spinnerAccountType.setAdapter(createSpinnerAdapter(ACCOUNT_TYPE_LABELS));
        spinnerSavingTerm.setAdapter(createSpinnerAdapter(SAVING_TERM_LABELS));
        spinnerPaymentFrequency.setAdapter(createSpinnerAdapter(FREQUENCY_LABELS));

        spinnerAccountType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateFieldsForType(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        updateFieldsForType(0);
    }

    private ArrayAdapter<String> createSpinnerAdapter(String[] labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    // Hiện/ẩn ô nhập theo loại tài khoản đang chọn.
    private void updateFieldsForType(int typePosition) {
        String type = ACCOUNT_TYPE_VALUES[typePosition];

        if (Account.TYPE_MORTGAGE.equals(type)) {
            textInputLayoutAmount.setHint("Số tiền vay (₫)");
        } else {
            textInputLayoutAmount.setHint("Số dư ban đầu (₫)");
        }

        if (Account.TYPE_SAVING.equals(type)) {
            layoutSavingFields.setVisibility(View.VISIBLE);
        } else {
            layoutSavingFields.setVisibility(View.GONE);
        }

        if (Account.TYPE_MORTGAGE.equals(type)) {
            layoutMortgageFields.setVisibility(View.VISIBLE);
        } else {
            layoutMortgageFields.setVisibility(View.GONE);
        }

        clearFieldErrors();
    }

    private void observeCustomers() {
        openAccountViewModel.getCustomersResult().observe(this,
                new Observer<Resource<List<User>>>() {
                    @Override
                    public void onChanged(Resource<List<User>> resource) {
                        showCustomersResult(resource);
                    }
                });
    }

    private void showCustomersResult(Resource<List<User>> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarOpen.setVisibility(View.VISIBLE);
            buttonOpenAccount.setEnabled(false);
            return;
        }

        progressBarOpen.setVisibility(View.GONE);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            buttonOpenAccount.setEnabled(false);
            return;
        }

        customerList = resource.getData();
        if (customerList.isEmpty()) {
            textViewError.setText("Chưa có khách hàng đang hoạt động, hãy tạo khách trước");
            textViewError.setVisibility(View.VISIBLE);
            buttonOpenAccount.setEnabled(false);
            return;
        }

        String[] customerLabels = new String[customerList.size()];
        for (int index = 0; index < customerList.size(); index++) {
            customerLabels[index] = buildCustomerLabel(customerList.get(index));
        }
        spinnerCustomer.setAdapter(createSpinnerAdapter(customerLabels));
        buttonOpenAccount.setEnabled(true);
    }

    private String buildCustomerLabel(User customer) {
        String name = customer.getFullName();
        if (name == null || name.isEmpty()) {
            name = "(chưa có tên)";
        }

        String label = name;
        if (customer.getNationalId() != null) {
            label = label + " - CCCD " + customer.getNationalId();
        }
        if (customer.getEmail() != null) {
            label = label + " - " + customer.getEmail();
        }
        return label;
    }

    private void observeOpenResult() {
        openAccountViewModel.getOpenResult().observe(this, new Observer<Resource<String>>() {
            @Override
            public void onChanged(Resource<String> resource) {
                showOpenResult(resource);
            }
        });
    }

    private void showOpenResult(Resource<String> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            showOpening(true);
            return;
        }

        showOpening(false);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        if (state == Resource.State.SUCCESS) {
            textViewSuccess.setText("Đã mở tài khoản " + submittedTypeLabel
                    + " số " + resource.getData() + " cho " + submittedCustomerName);
            textViewSuccess.setVisibility(View.VISIBLE);
            editTextAmount.setText("");
            editTextInterestRate.setText("");
            editTextMortgageMonths.setText("");
        }
    }

    private void showOpening(boolean isOpening) {
        textViewError.setVisibility(View.GONE);
        textViewSuccess.setVisibility(View.GONE);

        if (isOpening) {
            progressBarOpen.setVisibility(View.VISIBLE);
            buttonOpenAccount.setEnabled(false);
        } else {
            progressBarOpen.setVisibility(View.GONE);
            buttonOpenAccount.setEnabled(true);
        }
    }

    private void handleOpenClick() {
        int customerPosition = spinnerCustomer.getSelectedItemPosition();
        if (customerPosition < 0 || customerPosition >= customerList.size()) {
            return;
        }
        User customer = customerList.get(customerPosition);

        int typePosition = spinnerAccountType.getSelectedItemPosition();
        String type = ACCOUNT_TYPE_VALUES[typePosition];

        clearFieldErrors();

        long amount = MoneyFormatter.parseAmount(readText(editTextAmount));
        if (!validateAmount(type, amount)) {
            return;
        }

        OpenAccountRequest request;

        if (Account.TYPE_CHECKING.equals(type)) {
            request = OpenAccountRequest.forChecking(customer.getUid(), amount);
        } else if (Account.TYPE_SAVING.equals(type)) {
            int termPosition = spinnerSavingTerm.getSelectedItemPosition();
            request = OpenAccountRequest.forSaving(
                    customer.getUid(), amount, SAVING_TERM_VALUES[termPosition]);
        } else {
            double interestRate = parseDecimal(readText(editTextInterestRate));
            if (interestRate <= 0 || interestRate > MAXIMUM_INTEREST_RATE) {
                textInputLayoutInterestRate.setError("Lãi suất phải lớn hơn 0 và tối đa 100 (%/năm)");
                editTextInterestRate.requestFocus();
                return;
            }

            double monthsValue = parseDecimal(readText(editTextMortgageMonths));
            boolean isWholeNumber = monthsValue == Math.floor(monthsValue);
            if (monthsValue < 1 || monthsValue > MAXIMUM_MORTGAGE_MONTHS || !isWholeNumber) {
                textInputLayoutMortgageMonths.setError("Kỳ hạn vay là số tháng nguyên từ 1 đến 600");
                editTextMortgageMonths.requestFocus();
                return;
            }

            int frequencyPosition = spinnerPaymentFrequency.getSelectedItemPosition();
            request = OpenAccountRequest.forMortgage(customer.getUid(), amount, interestRate,
                    (long) monthsValue, FREQUENCY_VALUES[frequencyPosition]);
        }

        submittedCustomerName = customer.getFullName();
        if (submittedCustomerName == null) {
            submittedCustomerName = customer.getEmail();
        }
        submittedTypeLabel = ACCOUNT_TYPE_LABELS[typePosition];

        openAccountViewModel.openAccount(request);
    }

    private boolean validateAmount(String type, long amount) {
        if (amount == MoneyFormatter.INVALID_AMOUNT) {
            textInputLayoutAmount.setError("Số tiền không hợp lệ (chỉ nhập số nguyên)");
            editTextAmount.requestFocus();
            return false;
        }

        boolean mustBePositive = !Account.TYPE_CHECKING.equals(type);
        if (mustBePositive && amount <= 0) {
            textInputLayoutAmount.setError("Số tiền phải lớn hơn 0");
            editTextAmount.requestFocus();
            return false;
        }

        if (amount > MAXIMUM_AMOUNT) {
            textInputLayoutAmount.setError("Số tiền quá lớn");
            editTextAmount.requestFocus();
            return false;
        }

        return true;
    }

    // Đọc số thập phân, chấp nhận cả dấu phẩy. Trả về INVALID_NUMBER (-1) nếu sai.
    private double parseDecimal(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException exception) {
            return INVALID_NUMBER;
        }
    }

    private void clearFieldErrors() {
        textInputLayoutAmount.setError(null);
        textInputLayoutInterestRate.setError(null);
        textInputLayoutMortgageMonths.setError(null);
    }

    private String readText(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }
}