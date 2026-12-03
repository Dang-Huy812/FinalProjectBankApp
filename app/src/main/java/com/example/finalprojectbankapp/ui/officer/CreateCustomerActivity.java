package com.example.finalprojectbankapp.ui.officer;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.CreateCustomerRequest;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.DateTimeUtil;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Date;
import java.util.Locale;

public class CreateCustomerActivity extends AppCompatActivity {

    private TextInputLayout textInputLayoutFullName;
    private TextInputLayout textInputLayoutNationalId;
    private TextInputLayout textInputLayoutPhone;
    private TextInputLayout textInputLayoutEmail;
    private TextInputLayout textInputLayoutAddress;
    private TextInputLayout textInputLayoutDateOfBirth;
    private TextInputLayout textInputLayoutTemporaryPassword;

    private TextInputEditText editTextFullName;
    private TextInputEditText editTextNationalId;
    private TextInputEditText editTextPhone;
    private TextInputEditText editTextEmail;
    private TextInputEditText editTextAddress;
    private TextInputEditText editTextDateOfBirth;
    private TextInputEditText editTextTemporaryPassword;

    private TextView textViewError;
    private TextView textViewSuccess;
    private ProgressBar progressBarCreate;
    private MaterialButton buttonCreateCustomer;

    private CreateCustomerViewModel createCustomerViewModel;
    private String submittedSummary = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String userRole = getIntent().getStringExtra(ScreenNavigator.EXTRA_USER_ROLE);
        if (!User.ROLE_OFFICER.equals(userRole)) {
            finish();
            return;
        }

        setContentView(R.layout.activity_create_customer);
        setTitle("Tạo khách hàng");
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();

        createCustomerViewModel = new ViewModelProvider(this).get(CreateCustomerViewModel.class);
        observeCreateResult();

        buttonCreateCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                handleCreateClick();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        textInputLayoutFullName = findViewById(R.id.textInputLayoutFullName);
        textInputLayoutNationalId = findViewById(R.id.textInputLayoutNationalId);
        textInputLayoutPhone = findViewById(R.id.textInputLayoutPhone);
        textInputLayoutEmail = findViewById(R.id.textInputLayoutEmail);
        textInputLayoutAddress = findViewById(R.id.textInputLayoutAddress);
        textInputLayoutDateOfBirth = findViewById(R.id.textInputLayoutDateOfBirth);
        textInputLayoutTemporaryPassword = findViewById(R.id.textInputLayoutTemporaryPassword);

        editTextFullName = findViewById(R.id.editTextFullName);
        editTextNationalId = findViewById(R.id.editTextNationalId);
        editTextPhone = findViewById(R.id.editTextPhone);
        editTextEmail = findViewById(R.id.editTextEmail);
        editTextAddress = findViewById(R.id.editTextAddress);
        editTextDateOfBirth = findViewById(R.id.editTextDateOfBirth);
        editTextTemporaryPassword = findViewById(R.id.editTextTemporaryPassword);

        textViewError = findViewById(R.id.textViewError);
        textViewSuccess = findViewById(R.id.textViewSuccess);
        progressBarCreate = findViewById(R.id.progressBarCreate);
        buttonCreateCustomer = findViewById(R.id.buttonCreateCustomer);
    }

    private void observeCreateResult() {
        createCustomerViewModel.getCreateResult().observe(this, new Observer<Resource<String>>() {
            @Override
            public void onChanged(Resource<String> resource) {
                showCreateResult(resource);
            }
        });
    }

    private void showCreateResult(Resource<String> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            showLoading(true);
            return;
        }

        showLoading(false);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        if (state == Resource.State.SUCCESS) {
            textViewSuccess.setText("Đã tạo khách hàng thành công. " + submittedSummary);
            textViewSuccess.setVisibility(View.VISIBLE);
            clearForm();
        }
    }

    private void showLoading(boolean isLoading) {
        textViewError.setVisibility(View.GONE);
        textViewSuccess.setVisibility(View.GONE);

        if (isLoading) {
            progressBarCreate.setVisibility(View.VISIBLE);
            buttonCreateCustomer.setEnabled(false);
        } else {
            progressBarCreate.setVisibility(View.GONE);
            buttonCreateCustomer.setEnabled(true);
        }
    }

    private void handleCreateClick() {
        String fullName = readText(editTextFullName).trim();
        String nationalId = readText(editTextNationalId).trim();
        String phone = readText(editTextPhone).replace(" ", "").trim();
        String email = readText(editTextEmail).trim().toLowerCase(Locale.ROOT);
        String address = readText(editTextAddress).trim();
        String dateOfBirthText = readText(editTextDateOfBirth).trim();
        String temporaryPassword = readText(editTextTemporaryPassword);

        clearFieldErrors();

        boolean isInputValid = validateInput(fullName, nationalId, phone, email,
                dateOfBirthText, temporaryPassword);
        if (!isInputValid) {
            return;
        }

        Date dateOfBirth = null;
        if (!dateOfBirthText.isEmpty()) {
            dateOfBirth = DateTimeUtil.parseDate(dateOfBirthText);
        }

        submittedSummary = "Email đăng nhập: " + email + " (khách: " + fullName + ")";

        CreateCustomerRequest request = new CreateCustomerRequest(
                fullName, nationalId, phone, email, address, dateOfBirth, temporaryPassword);
        createCustomerViewModel.createCustomer(request);
    }

    private boolean validateInput(String fullName, String nationalId, String phone,
                                  String email, String dateOfBirthText,
                                  String temporaryPassword) {
        if (fullName.length() < 2) {
            textInputLayoutFullName.setError("Vui lòng nhập họ tên");
            editTextFullName.requestFocus();
            return false;
        }

        if (!nationalId.matches("^[0-9]{12}$")) {
            textInputLayoutNationalId.setError("CCCD gồm đúng 12 chữ số");
            editTextNationalId.requestFocus();
            return false;
        }

        if (!phone.matches("^0[0-9]{9}$")) {
            textInputLayoutPhone.setError("Số điện thoại gồm 10 chữ số, bắt đầu bằng 0");
            editTextPhone.requestFocus();
            return false;
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            textInputLayoutEmail.setError("Email không đúng định dạng");
            editTextEmail.requestFocus();
            return false;
        }

        if (!dateOfBirthText.isEmpty()) {
            Date dateOfBirth = DateTimeUtil.parseDate(dateOfBirthText);
            if (dateOfBirth == null) {
                textInputLayoutDateOfBirth.setError("Ngày sinh phải đúng dạng dd/MM/yyyy");
                editTextDateOfBirth.requestFocus();
                return false;
            }
            if (!dateOfBirth.before(new Date())) {
                textInputLayoutDateOfBirth.setError("Ngày sinh phải trước hôm nay");
                editTextDateOfBirth.requestFocus();
                return false;
            }
        }

        if (temporaryPassword.length() < 6) {
            textInputLayoutTemporaryPassword.setError("Mật khẩu tạm tối thiểu 6 ký tự");
            editTextTemporaryPassword.requestFocus();
            return false;
        }

        return true;
    }

    private void clearFieldErrors() {
        textInputLayoutFullName.setError(null);
        textInputLayoutNationalId.setError(null);
        textInputLayoutPhone.setError(null);
        textInputLayoutEmail.setError(null);
        textInputLayoutAddress.setError(null);
        textInputLayoutDateOfBirth.setError(null);
        textInputLayoutTemporaryPassword.setError(null);
    }

    private void clearForm() {
        editTextFullName.setText("");
        editTextNationalId.setText("");
        editTextPhone.setText("");
        editTextEmail.setText("");
        editTextAddress.setText("");
        editTextDateOfBirth.setText("");
        editTextTemporaryPassword.setText("");
    }

    private String readText(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }
}