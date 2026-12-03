package com.example.finalprojectbankapp.ui.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.Bill;
import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.example.finalprojectbankapp.data.model.Provider;
import com.example.finalprojectbankapp.ui.common.PaymentFlow;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Thanh toán hoá đơn điện, nước. Toàn bộ phần bảo mật và trừ tiền do PaymentFlow đảm nhiệm.
public class BillPaymentActivity extends AppCompatActivity {

    private static final String[] TYPE_LABELS = new String[] {"Điện", "Nước"};
    private static final String[] TYPE_VALUES = new String[] {
            PaymentRequest.CATEGORY_ELECTRICITY,
            PaymentRequest.CATEGORY_WATER
    };

    private Spinner spinnerBillType;
    private Spinner spinnerProvider;
    private Spinner spinnerBillFromAccount;
    private EditText editTextCustomerCode;
    private Button buttonLookupBill;
    private Button buttonPayBill;
    private TextView textViewBillInfo;
    private TextView textViewBillError;
    private ProgressBar progressBarBill;

    private BillPaymentViewModel viewModel;
    private PaymentFlow paymentFlow;

    private List<Provider> providers = new ArrayList<Provider>();
    private List<Account> checkingAccounts = new ArrayList<Account>();
    private Bill currentBill;
    private Provider currentBillProvider;
    private boolean isLookingUp;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_payment);
        setTitle("Thanh toán hoá đơn");

        ActionBar actionBar = getSupportActionBar();

        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();

        viewModel = new ViewModelProvider(this).get(BillPaymentViewModel.class);

        paymentFlow = new PaymentFlow(this, new PaymentFlow.Listener() {
            @Override
            public void onBusyChanged(boolean isBusy) {
                showBusy(isBusy);
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });

        setupTypeSpinner();
        observeViewModel();
        setupButtons();

        viewModel.startObserving();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        spinnerBillType = findViewById(R.id.spinnerBillType);
        spinnerProvider = findViewById(R.id.spinnerProvider);
        spinnerBillFromAccount = findViewById(R.id.spinnerBillFromAccount);
        editTextCustomerCode = findViewById(R.id.editTextCustomerCode);
        buttonLookupBill = findViewById(R.id.buttonLookupBill);
        buttonPayBill = findViewById(R.id.buttonPayBill);
        textViewBillInfo = findViewById(R.id.textViewBillInfo);
        textViewBillError = findViewById(R.id.textViewBillError);
        progressBarBill = findViewById(R.id.progressBarBill);
    }

    private void setupTypeSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                TYPE_LABELS
        );
        spinnerBillType.setAdapter(adapter);

        spinnerBillType.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view,
                                               int position, long id) {
                        clearBill();
                        viewModel.loadProviders(TYPE_VALUES[position]);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );
    }

    private void observeViewModel() {
        viewModel.getProvidersResult().observe(this,
                new Observer<Resource<List<Provider>>>() {
                    @Override
                    public void onChanged(Resource<List<Provider>> resource) {
                        showProvidersResult(resource);
                    }
                });

        viewModel.getBillResult().observe(this,
                new Observer<Resource<Bill>>() {
                    @Override
                    public void onChanged(Resource<Bill> resource) {
                        showBillResult(resource);
                    }
                });

        viewModel.getCheckingAccountsResult().observe(this,
                new Observer<Resource<List<Account>>>() {
                    @Override
                    public void onChanged(Resource<List<Account>> resource) {
                        showAccountsResult(resource);
                    }
                });
    }

    private void setupButtons() {
        buttonLookupBill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                lookupBill();
            }
        });

        buttonPayBill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                payBill();
            }
        });
    }

    private void showProvidersResult(Resource<List<Provider>> resource) {
        if (resource == null || resource.getState() == Resource.State.LOADING) {
            return;
        }

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        providers = resource.getData();

        List<String> names = new ArrayList<String>();

        for (int index = 0; index < providers.size(); index++) {
            names.add(providers.get(index).getName());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                names
        );
        spinnerProvider.setAdapter(adapter);

        if (providers.isEmpty()) {
            showError("Chưa có nhà cung cấp cho loại hoá đơn này");
        }
    }

    private void showAccountsResult(Resource<List<Account>> resource) {
        if (resource == null || resource.getState() == Resource.State.LOADING) {
            return;
        }

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        // Giữ nguyên tài khoản đang chọn khi số dư cập nhật realtime.
        String selectedAccountNumber = null;
        int selectedPosition = spinnerBillFromAccount.getSelectedItemPosition();

        if (selectedPosition >= 0 && selectedPosition < checkingAccounts.size()) {
            selectedAccountNumber =
                    checkingAccounts.get(selectedPosition).getAccountNumber();
        }

        checkingAccounts = resource.getData();

        List<String> labels = new ArrayList<String>();
        int positionToSelect = 0;

        for (int index = 0; index < checkingAccounts.size(); index++) {
            Account account = checkingAccounts.get(index);
            long balance = 0L;

            if (account.getBalance() != null) {
                balance = account.getBalance().longValue();
            }

            labels.add(account.getAccountNumber() + " - "
                    + MoneyFormatter.formatVnd(balance));

            if (account.getAccountNumber().equals(selectedAccountNumber)) {
                positionToSelect = index;
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                labels
        );
        spinnerBillFromAccount.setAdapter(adapter);

        if (!labels.isEmpty()) {
            spinnerBillFromAccount.setSelection(positionToSelect);
        } else {
            showError("Bạn chưa có tài khoản thanh toán");
        }
    }

    private void lookupBill() {
        hideError();
        clearBill();

        int providerPosition = spinnerProvider.getSelectedItemPosition();

        if (providerPosition < 0 || providerPosition >= providers.size()) {
            showError("Vui lòng chọn nhà cung cấp");
            return;
        }

        String customerCode = editTextCustomerCode.getText().toString().trim();

        if (customerCode.isEmpty()) {
            showError("Vui lòng nhập mã khách hàng");
            return;
        }

        currentBillProvider = providers.get(providerPosition);
        isLookingUp = true;
        viewModel.findBill(currentBillProvider.getProviderId(), customerCode);
    }

    private void showBillResult(Resource<Bill> resource) {
        if (resource == null || !isLookingUp) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            showBusy(true);
            return;
        }

        showBusy(false);
        isLookingUp = false;

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        Bill bill = resource.getData();

        if (bill == null) {
            textViewBillInfo.setText("Không có hoá đơn nào chưa thanh toán cho mã này");
            return;
        }

        currentBill = bill;
        textViewBillInfo.setText(buildBillText(bill));
        buttonPayBill.setEnabled(true);
    }

    private String buildBillText(Bill bill) {
        StringBuilder builder = new StringBuilder();

        builder.append("Khách hàng: ").append(bill.getCustomerName()).append("\n");
        builder.append("Mã khách hàng: ").append(bill.getCustomerCode()).append("\n");
        builder.append("Kỳ: ").append(bill.getPeriod()).append("\n");

        if (bill.getConsumption() != null) {
            String unit = PaymentRequest.CATEGORY_ELECTRICITY.equals(bill.getType())
                    ? "kWh" : "m³";
            builder.append("Tiêu thụ: ").append(bill.getConsumption())
                    .append(" ").append(unit).append("\n");
        }

        if (bill.getDueDate() != null) {
            builder.append("Hạn thanh toán: ")
                    .append(dateFormat.format(bill.getDueDate().toDate()))
                    .append("\n");
        }

        long amount = 0L;

        if (bill.getAmount() != null) {
            amount = bill.getAmount().longValue();
        }

        builder.append("Số tiền: ").append(MoneyFormatter.formatVnd(amount));

        return builder.toString();
    }

    private void payBill() {
        hideError();

        int accountPosition = spinnerBillFromAccount.getSelectedItemPosition();
        Account fromAccount = null;

        if (accountPosition >= 0 && accountPosition < checkingAccounts.size()) {
            fromAccount = checkingAccounts.get(accountPosition);
        }

        String validationError = viewModel.validatePayment(fromAccount, currentBill);

        if (validationError != null) {
            showError(validationError);
            return;
        }

        PaymentRequest request = viewModel.buildRequest(
                fromAccount, currentBill, currentBillProvider
        );

        paymentFlow.start(request);
    }

    private void clearBill() {
        currentBill = null;
        textViewBillInfo.setText("");
        buttonPayBill.setEnabled(false);
    }

    private void showBusy(boolean isBusy) {
        if (isBusy) {
            progressBarBill.setVisibility(View.VISIBLE);
            buttonLookupBill.setEnabled(false);
            buttonPayBill.setEnabled(false);
        } else {
            progressBarBill.setVisibility(View.GONE);
            buttonLookupBill.setEnabled(true);
            buttonPayBill.setEnabled(currentBill != null);
        }
    }

    private void showError(String message) {
        textViewBillError.setText(message);
        textViewBillError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        textViewBillError.setVisibility(View.GONE);
    }
}