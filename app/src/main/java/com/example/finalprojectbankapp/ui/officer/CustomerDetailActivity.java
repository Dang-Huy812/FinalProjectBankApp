
package com.example.finalprojectbankapp.ui.officer;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.appcompat.app.ActionBar;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.Resource;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CustomerDetailActivity extends AppCompatActivity {

    private TextView textViewCustomerDetailName;
    private Button buttonKycRegister;
    private TextView textViewCustomerDetailStatus;
    private TextView textViewCustomerDetailKyc;
    private TextView textViewCustomerDetailAccounts;
    private TextView textViewCustomerDetailError;
    private TextView textViewCustomerDetailSuccess;

    private EditText editTextCustomerName;
    private EditText editTextCustomerPhone;
    private EditText editTextCustomerContactEmail;
    private EditText editTextCustomerAddress;
    private EditText editTextCustomerDateOfBirth;

    private Button buttonSaveCustomer;
    private Button buttonToggleCustomerStatus;
    private ProgressBar progressBarCustomerDetail;

    private CustomerDetailViewModel customerDetailViewModel;
    private User currentCustomer;

    private String customerUid;
    private String pendingAction;

    private static final String ACTION_SAVE = "save";
    private static final String ACTION_TOGGLE_STATUS = "toggle_status";

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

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

        customerUid = getIntent().getStringExtra("customer_uid");

        if (customerUid == null || customerUid.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    "Không tìm thấy mã khách hàng",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_customer_detail);
        setTitle("Chi tiết khách hàng");
        ActionBar actionBar = getSupportActionBar();

        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();
        setupViewModel();
        setupButtons();

        customerDetailViewModel.loadCustomer(customerUid);
    }

    private void findViews() {
        textViewCustomerDetailName =
                findViewById(R.id.textViewCustomerDetailName);
        textViewCustomerDetailStatus =
                findViewById(R.id.textViewCustomerDetailStatus);
        textViewCustomerDetailKyc =
                findViewById(R.id.textViewCustomerDetailKyc);
        textViewCustomerDetailAccounts =
                findViewById(R.id.textViewCustomerDetailAccounts);
        textViewCustomerDetailError =
                findViewById(R.id.textViewCustomerDetailError);
        textViewCustomerDetailSuccess =
                findViewById(R.id.textViewCustomerDetailSuccess);

        editTextCustomerName = findViewById(R.id.editTextCustomerName);
        editTextCustomerPhone = findViewById(R.id.editTextCustomerPhone);
        editTextCustomerContactEmail =
                findViewById(R.id.editTextCustomerContactEmail);
        editTextCustomerAddress =
                findViewById(R.id.editTextCustomerAddress);
        editTextCustomerDateOfBirth =
                findViewById(R.id.editTextCustomerDateOfBirth);

        buttonSaveCustomer = findViewById(R.id.buttonSaveCustomer);
        buttonToggleCustomerStatus =
                findViewById(R.id.buttonToggleCustomerStatus);
        buttonKycRegister = findViewById(R.id.buttonKycRegister);

        progressBarCustomerDetail =
                findViewById(R.id.progressBarCustomerDetail);
    }

    private void setupViewModel() {
        customerDetailViewModel = new ViewModelProvider(this)
                .get(CustomerDetailViewModel.class);

        customerDetailViewModel.getCustomerResult().observe(
                this,
                new Observer<Resource<User>>() {
                    @Override
                    public void onChanged(Resource<User> resource) {
                        showCustomerResult(resource);
                    }
                }
        );

        customerDetailViewModel.getAccountsResult().observe(
                this,
                new Observer<Resource<List<Account>>>() {
                    @Override
                    public void onChanged(Resource<List<Account>> resource) {
                        showAccountsResult(resource);
                    }
                }
        );

        customerDetailViewModel.getActionResult().observe(
                this,
                new Observer<Resource<Boolean>>() {
                    @Override
                    public void onChanged(Resource<Boolean> resource) {
                        showActionResult(resource);
                    }
                }
        );
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void setupButtons() {
        buttonSaveCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveCustomer();
            }
        });

        buttonToggleCustomerStatus.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        confirmToggleCustomerStatus();
                    }
                }
        );
        buttonKycRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openKycRegisterScreen();
            }
        });
    }

    private void showCustomerResult(Resource<User> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            progressBarCustomerDetail.setVisibility(View.VISIBLE);
            textViewCustomerDetailError.setVisibility(View.GONE);
            return;
        }

        if (resource.getState() == Resource.State.ERROR) {
            progressBarCustomerDetail.setVisibility(View.GONE);
            showError(resource.getMessage());
            return;
        }

        progressBarCustomerDetail.setVisibility(View.GONE);

        currentCustomer = resource.getData();

        if (currentCustomer == null) {
            showError("Không tìm thấy thông tin khách hàng");
            return;
        }

        displayCustomerInformation();
    }

    private void displayCustomerInformation() {
        String fullName = currentCustomer.getFullName();

        if (fullName == null || fullName.trim().isEmpty()) {
            fullName = "Chưa cập nhật tên";
        }

        textViewCustomerDetailName.setText(fullName);

        if (currentCustomer.isActive()) {
            textViewCustomerDetailStatus.setText(
                    "Trạng thái: Đang hoạt động"
            );
            buttonToggleCustomerStatus.setText("Khóa khách hàng");
        } else {
            textViewCustomerDetailStatus.setText(
                    "Trạng thái: Đã khóa"
            );
            buttonToggleCustomerStatus.setText("Mở khóa khách hàng");
        }

        if (User.KYC_VERIFIED.equals(currentCustomer.getKycStatus())) {
            textViewCustomerDetailKyc.setText("KYC: Đã xác minh");
        } else {
            textViewCustomerDetailKyc.setText("KYC: Chưa xác minh");
        }

        editTextCustomerName.setText(currentCustomer.getFullName());
        editTextCustomerPhone.setText(currentCustomer.getPhone());
        editTextCustomerContactEmail.setText(
                currentCustomer.getContactEmail()
        );
        editTextCustomerAddress.setText(currentCustomer.getAddress());

        if (currentCustomer.getDateOfBirth() != null) {
            Date dateOfBirth = currentCustomer.getDateOfBirth().toDate();
            editTextCustomerDateOfBirth.setText(
                    dateFormat.format(dateOfBirth)
            );
        } else {
            editTextCustomerDateOfBirth.setText("");
        }
    }

    private void showAccountsResult(Resource<List<Account>> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            return;
        }

        if (resource.getState() == Resource.State.ERROR) {
            textViewCustomerDetailAccounts.setText(
                    "Không thể tải danh sách tài khoản: "
                            + resource.getMessage()
            );
            return;
        }

        List<Account> accounts = resource.getData();

        if (accounts == null || accounts.isEmpty()) {
            textViewCustomerDetailAccounts.setText(
                    "Danh sách tài khoản: Chưa có tài khoản"
            );
            return;
        }

        StringBuilder accountInformation = new StringBuilder();
        accountInformation.append("Danh sách tài khoản:\n");

        for (Account account : accounts) {
            accountInformation.append("\nSố tài khoản: ");
            accountInformation.append(account.getAccountNumber());

            accountInformation.append("\nLoại: ");
            accountInformation.append(getAccountTypeName(account.getType()));

            accountInformation.append("\nTrạng thái: ");
            accountInformation.append(
                    Account.STATUS_ACTIVE.equals(account.getStatus())
                            ? "Đang hoạt động"
                            : "Đã đóng"
            );

            if (account.getBalance() != null) {
                accountInformation.append("\nSố dư: ");
                accountInformation.append(account.getBalance());
                accountInformation.append(" VND");
            }

            if (account.getOutstandingBalance() != null) {
                accountInformation.append("\nDư nợ: ");
                accountInformation.append(
                        account.getOutstandingBalance()
                );
                accountInformation.append(" VND");
            }

            accountInformation.append("\n--------------------\n");
        }

        textViewCustomerDetailAccounts.setText(
                accountInformation.toString()
        );
    }

    private String getAccountTypeName(String accountType) {
        if (Account.TYPE_CHECKING.equals(accountType)) {
            return "Thanh toán";
        }

        if (Account.TYPE_SAVING.equals(accountType)) {
            return "Tiết kiệm";
        }

        if (Account.TYPE_MORTGAGE.equals(accountType)) {
            return "Vay thế chấp";
        }

        return "Không xác định";
    }

    private void saveCustomer() {
        if (currentCustomer == null) {
            showError("Thông tin khách hàng chưa được tải");
            return;
        }

        String fullName = editTextCustomerName.getText()
                .toString().trim();

        String phone = editTextCustomerPhone.getText()
                .toString().trim();

        String contactEmail = editTextCustomerContactEmail.getText()
                .toString().trim();

        String address = editTextCustomerAddress.getText()
                .toString().trim();

        String dateOfBirthText = editTextCustomerDateOfBirth.getText()
                .toString().trim();

        if (fullName.isEmpty()) {
            showError("Vui lòng nhập họ và tên");
            return;
        }

        if (phone.isEmpty()) {
            showError("Vui lòng nhập số điện thoại");
            return;
        }

        if (contactEmail.isEmpty()) {
            showError("Vui lòng nhập email liên hệ");
            return;
        }

        Date dateOfBirth = null;

        if (!dateOfBirthText.isEmpty()) {
            try {
                dateFormat.setLenient(false);
                dateOfBirth = dateFormat.parse(dateOfBirthText);
            } catch (ParseException exception) {
                showError("Ngày sinh không hợp lệ. Định dạng: dd/MM/yyyy");
                return;
            }
        }

        hideMessages();
        pendingAction = ACTION_SAVE;

        customerDetailViewModel.updateCustomer(
                currentCustomer,
                fullName,
                phone,
                contactEmail,
                address,
                dateOfBirth
        );
    }

    private void confirmToggleCustomerStatus() {
        if (currentCustomer == null) {
            return;
        }

        String message;

        if (currentCustomer.isActive()) {
            message = "Bạn có chắc chắn muốn khóa khách hàng này không?";
        } else {
            message = "Bạn có chắc chắn muốn mở khóa khách hàng này không?";
        }

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận")
                .setMessage(message)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Đồng ý", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        hideMessages();
                        pendingAction = ACTION_TOGGLE_STATUS;
                        customerDetailViewModel.toggleCustomerStatus(currentCustomer);
                    }
                })
                .show();

    }

    private void showActionResult(Resource<Boolean> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            progressBarCustomerDetail.setVisibility(View.VISIBLE);
            buttonSaveCustomer.setEnabled(false);
            buttonToggleCustomerStatus.setEnabled(false);
            return;
        }

        progressBarCustomerDetail.setVisibility(View.GONE);
        buttonSaveCustomer.setEnabled(true);
        buttonToggleCustomerStatus.setEnabled(true);

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            pendingAction = null;
            return;
        }

        if (resource.getState() == Resource.State.SUCCESS) {
            if (ACTION_SAVE.equals(pendingAction)) {
                textViewCustomerDetailSuccess.setText(
                        "Cập nhật thông tin khách hàng thành công"
                );
            } else if (ACTION_TOGGLE_STATUS.equals(pendingAction)) {
                textViewCustomerDetailSuccess.setText(
                        "Thay đổi trạng thái khách hàng thành công"
                );
            }

            textViewCustomerDetailSuccess.setVisibility(View.VISIBLE);

            pendingAction = null;

            customerDetailViewModel.loadCustomer(customerUid);
        }
    }

    private void openKycRegisterScreen() {
        if (currentCustomer == null) {
            showError("Thông tin khách hàng chưa được tải");
            return;
        }

        Intent kycIntent = new Intent(this, KycRegisterActivity.class);
        kycIntent.putExtra(ScreenNavigator.EXTRA_USER_ROLE, User.ROLE_OFFICER);
        kycIntent.putExtra(
                KycRegisterActivity.EXTRA_CUSTOMER_UID, customerUid
        );
        kycIntent.putExtra(
                KycRegisterActivity.EXTRA_CUSTOMER_NAME,
                currentCustomer.getFullName()
        );
        kycIntent.putExtra(
                KycRegisterActivity.EXTRA_KYC_STATUS,
                currentCustomer.getKycStatus()
        );
        startActivity(kycIntent);
    }

    // Quay lại từ màn eKYC thì tải lại để cập nhật dòng "KYC: Đã xác minh".
    @Override
    protected void onRestart() {
        super.onRestart();
        customerDetailViewModel.loadCustomer(customerUid);
    }

    private void showError(String message) {
        textViewCustomerDetailError.setText(message);
        textViewCustomerDetailError.setVisibility(View.VISIBLE);
        textViewCustomerDetailSuccess.setVisibility(View.GONE);
    }

    private void hideMessages() {
        textViewCustomerDetailError.setVisibility(View.GONE);
        textViewCustomerDetailSuccess.setVisibility(View.GONE);
    }
}
