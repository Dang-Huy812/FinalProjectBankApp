package com.example.finalprojectbankapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.repository.AuthRepository;

public class LoginActivity extends AppCompatActivity {
    private EditText editTextEmail, editTextPassword;
    private Button btnLogin;
    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savInstanceState) {
        super.onCreate(savInstanceState);
        setContentView(R.layout.activity_login);

        editTextPassword = findViewById(R.id.editTextPassword);
        editTextEmail = findViewById(R.id.editTextEmail);
        btnLogin = findViewById(R.id.buttonLogin);
        authRepository = new AuthRepository();

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkClickButton();
            }
        });
    }

    private String getEmail() {
        return editTextEmail.getText().toString().trim();
    }

    private String getPassword() {
        return editTextPassword.getText().toString().trim();
    }

    private void checkClickButton() {
        if (getEmail().isEmpty()) {
            editTextEmail.setError("Vui long nhap Email");
            editTextEmail.requestFocus();
            return;
        }

        if (getPassword().isEmpty()) {
            editTextPassword.setError("Vui long nhap mat khau");
            editTextPassword.requestFocus();
            return;
        }

        btnLogin.setEnabled(false);

        authRepository.signIn(getEmail(), getPassword(), new AuthRepository.LoginCallback() {
            @Override
            public void onSuccess() {
                openMainScreen();
            }

            @Override
            public void onError(String message) {
                btnLogin.setEnabled(true);
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openMainScreen() {
        Intent mainIntent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(mainIntent);
        finish();
    }
}
