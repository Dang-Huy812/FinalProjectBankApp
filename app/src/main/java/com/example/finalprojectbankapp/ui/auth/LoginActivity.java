package com.example.finalprojectbankapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout textInputLayoutEmail;
    private TextInputLayout textInputLayoutPassword;
    private TextInputEditText editTextEmail;
    private TextInputEditText editTextPassword;
    private TextView textViewError;
    private ProgressBar progressBarLogin;
    private MaterialButton buttonLogin;

    private LoginViewModel loginViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        findViews();

        loginViewModel = new ViewModelProvider(this).get(LoginViewModel.class);
        observeLoginResult();

        buttonLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                handleLoginClick();
            }
        });
    }

    private void findViews() {
        textInputLayoutEmail = findViewById(R.id.textInputLayoutEmail);
        textInputLayoutPassword = findViewById(R.id.textInputLayoutPassword);
        editTextEmail = findViewById(R.id.editTextEmail);
        editTextPassword = findViewById(R.id.editTextPassword);
        textViewError = findViewById(R.id.textViewError);
        progressBarLogin = findViewById(R.id.progressBarLogin);
        buttonLogin = findViewById(R.id.buttonLogin);
    }

    private void observeLoginResult() {
        loginViewModel.getLoginResult().observe(this, new Observer<Resource<User>>() {
            @Override
            public void onChanged(Resource<User> resource) {
                showLoginResult(resource);
            }
        });
    }

    private void showLoginResult(Resource<User> resource) {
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
            openMainScreen(resource.getData());
        }
    }

    private void showLoading(boolean isLoading) {
        textViewError.setVisibility(View.GONE);

        if (isLoading) {
            progressBarLogin.setVisibility(View.VISIBLE);
            buttonLogin.setEnabled(false);
        } else {
            progressBarLogin.setVisibility(View.GONE);
            buttonLogin.setEnabled(true);
        }
    }

    private void handleLoginClick() {
        String email = readText(editTextEmail).trim();
        String password = readText(editTextPassword);

        boolean isInputValid = validateInput(email, password);
        if (!isInputValid) {
            return;
        }

        loginViewModel.login(email, password);
    }

    private boolean validateInput(String email, String password) {
        textInputLayoutEmail.setError(null);
        textInputLayoutPassword.setError(null);

        if (email.isEmpty()) {
            textInputLayoutEmail.setError("Vui lòng nhập email");
            editTextEmail.requestFocus();
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            textInputLayoutEmail.setError("Email không đúng định dạng");
            editTextEmail.requestFocus();
            return false;
        }

        if (password.isEmpty()) {
            textInputLayoutPassword.setError("Vui lòng nhập mật khẩu");
            editTextPassword.requestFocus();
            return false;
        }

        return true;
    }

    private String readText(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }

    private void openMainScreen(User user) {
        Toast.makeText(this, "Đăng nhập thành công, vai trò: " + user.getRole(), Toast.LENGTH_LONG).show();

        Intent mainIntent = new Intent(LoginActivity.this, com.example.finalprojectbankapp.ui.auth.MainActivity.class);
        startActivity(mainIntent);
        finish();
    }
}