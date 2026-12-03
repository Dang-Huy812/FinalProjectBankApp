package com.example.finalprojectbankapp.ui.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class ProfileActivity extends AppCompatActivity {
    private static final int REQUEST_CODE_AVATAR = 1001;
    private ImageView imageViewProfileAvatar;
    private TextInputEditText editTextProfileFullName;
    private TextInputEditText editTextProfileNationalId;
    private TextInputEditText editTextProfileEmail;
    private TextInputEditText editTextProfilePhone;
    private TextInputEditText editTextProfileAddress;
    private TextInputEditText editTextCurrentPassword;
    private TextInputEditText editTextNewPassword;
    private TextInputEditText editTextConfirmPassword;
    private TextView textViewProfileKycStatus;
    private TextView textViewProfileError;
    private TextView textViewProfileSuccess;
    private ProgressBar progressBarProfile;
    private MaterialButton buttonChooseAvatar;
    private MaterialButton buttonSaveProfile;
    private MaterialButton buttonChangePassword;
    private ProfileViewModel profileViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        setTitle("Hồ sơ cá nhân");
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) { actionBar.setDisplayHomeAsUpEnabled(true); }
        findViews();
        setupViewModel();
        setupButtons();
        profileViewModel.loadProfile();
    }

    private void findViews() {
        imageViewProfileAvatar = findViewById(R.id.imageViewProfileAvatar);
        editTextProfileFullName = findViewById(R.id.editTextProfileFullName);
        editTextProfileNationalId = findViewById(R.id.editTextProfileNationalId);
        editTextProfileEmail = findViewById(R.id.editTextProfileEmail);
        editTextProfilePhone = findViewById(R.id.editTextProfilePhone);
        editTextProfileAddress = findViewById(R.id.editTextProfileAddress);
        editTextCurrentPassword = findViewById(R.id.editTextCurrentPassword);
        editTextNewPassword = findViewById(R.id.editTextNewPassword);
        editTextConfirmPassword = findViewById(R.id.editTextConfirmPassword);
        textViewProfileKycStatus = findViewById(R.id.textViewProfileKycStatus);
        textViewProfileError = findViewById(R.id.textViewProfileError);
        textViewProfileSuccess = findViewById(R.id.textViewProfileSuccess);
        progressBarProfile = findViewById(R.id.progressBarProfile);
        buttonChooseAvatar = findViewById(R.id.buttonChooseAvatar);
        buttonSaveProfile = findViewById(R.id.buttonSaveProfile);
        buttonChangePassword = findViewById(R.id.buttonChangePassword);
    }

    private void setupViewModel() {
        profileViewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        profileViewModel.getProfileResult().observe(this, new Observer<Resource<User>>() {
            @Override
            public void onChanged(Resource<User> resource) { showProfileResult(resource); }
        });
        profileViewModel.getActionResult().observe(this, new Observer<Resource<Boolean>>() {
            @Override
            public void onChanged(Resource<Boolean> resource) { showActionResult(resource); }
        });
        profileViewModel.getPasswordResult().observe(this, new Observer<Resource<Boolean>>() {
            @Override
            public void onChanged(Resource<Boolean> resource) { showPasswordResult(resource); }
        });
    }

    private void setupButtons() {
        buttonChooseAvatar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) { chooseAvatar(); }
        });
        buttonSaveProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) { saveProfile(); }
        });
        buttonChangePassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) { changePassword(); }
        });
    }

    private void showProfileResult(Resource<User> resource) {
        if (resource == null) { return; }
        if (resource.getState() == Resource.State.LOADING) {
            progressBarProfile.setVisibility(View.VISIBLE);
            hideMessages();
            return;
        }
        if (resource.getState() == Resource.State.ERROR) {
            progressBarProfile.setVisibility(View.GONE);
            showError(resource.getMessage());
            return;
        }
        progressBarProfile.setVisibility(View.GONE);
        User user = resource.getData();
        if (user == null) { showError("Không đọc được thông tin hồ sơ"); return; }
        editTextProfileFullName.setText(displayValue(user.getFullName()));
        editTextProfileNationalId.setText(displayValue(user.getNationalId()));
        editTextProfileEmail.setText(displayValue(user.getEmail()));
        editTextProfilePhone.setText(displayValue(user.getPhone()));
        editTextProfileAddress.setText(displayValue(user.getAddress()));
        if (User.KYC_VERIFIED.equals(user.getKycStatus())) {
            textViewProfileKycStatus.setText("Trạng thái eKYC: Đã xác minh");
        } else {
            textViewProfileKycStatus.setText("Trạng thái eKYC: Chưa xác minh");
        }
        if (user.getAvatarUrl() != null && !user.getAvatarUrl().trim().isEmpty()) {
            Glide.with(this).load(user.getAvatarUrl())
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .error(R.drawable.ic_launcher_foreground)
                    .circleCrop().into(imageViewProfileAvatar);
        } else {
            imageViewProfileAvatar.setImageResource(R.drawable.ic_launcher_foreground);
        }
    }

    private String displayValue(String value) {
        if (value == null) { return ""; }
        return value;
    }

    private void chooseAvatar() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "Chọn ảnh đại diện"), REQUEST_CODE_AVATAR);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CODE_AVATAR || resultCode != RESULT_OK
                || data == null || data.getData() == null) { return; }
        Uri imageUri = data.getData();
        imageViewProfileAvatar.setImageURI(imageUri);
        hideMessages();
        profileViewModel.uploadAvatar(imageUri);
    }

    private void saveProfile() {
        String phone = editTextProfilePhone.getText().toString().trim();
        String address = editTextProfileAddress.getText().toString().trim();
        if (phone.isEmpty()) {
            showError("Vui lòng nhập số điện thoại");
            editTextProfilePhone.requestFocus();
            return;
        }
        if (!isValidPhone(phone)) {
            showError("Số điện thoại phải gồm 9 đến 11 chữ số");
            editTextProfilePhone.requestFocus();
            return;
        }
        hideMessages();
        profileViewModel.updateProfile(phone, address);
    }

    private boolean isValidPhone(String phone) {
        if (phone.length() < 9 || phone.length() > 11) { return false; }
        for (int index = 0; index < phone.length(); index++) {
            if (!Character.isDigit(phone.charAt(index))) { return false; }
        }
        return true;
    }

    private void changePassword() {
        String currentPassword = editTextCurrentPassword.getText().toString();
        String newPassword = editTextNewPassword.getText().toString();
        String confirmPassword = editTextConfirmPassword.getText().toString();
        if (currentPassword.trim().isEmpty()) {
            showError("Vui lòng nhập mật khẩu hiện tại");
            editTextCurrentPassword.requestFocus();
            return;
        }
        if (newPassword.length() < 6) {
            showError("Mật khẩu mới phải có ít nhất 6 ký tự");
            editTextNewPassword.requestFocus();
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            showError("Mật khẩu xác nhận không khớp");
            editTextConfirmPassword.requestFocus();
            return;
        }
        hideMessages();
        profileViewModel.changePassword(currentPassword, newPassword);
    }

    private void showActionResult(Resource<Boolean> resource) {
        if (resource == null) { return; }
        if (resource.getState() == Resource.State.LOADING) {
            setActionLoading(true);
            return;
        }
        setActionLoading(false);
        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }
        showSuccess("Đã cập nhật hồ sơ thành công");
        profileViewModel.loadProfile();
    }

    private void showPasswordResult(Resource<Boolean> resource) {
        if (resource == null) { return; }
        if (resource.getState() == Resource.State.LOADING) {
            progressBarProfile.setVisibility(View.VISIBLE);
            buttonChangePassword.setEnabled(false);
            return;
        }
        progressBarProfile.setVisibility(View.GONE);
        buttonChangePassword.setEnabled(true);
        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }
        editTextCurrentPassword.setText("");
        editTextNewPassword.setText("");
        editTextConfirmPassword.setText("");
        showSuccess("Đổi mật khẩu thành công");
    }

    private void setActionLoading(boolean loading) {
        progressBarProfile.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonChooseAvatar.setEnabled(!loading);
        buttonSaveProfile.setEnabled(!loading);
    }

    private void showError(String message) {
        textViewProfileSuccess.setVisibility(View.GONE);
        textViewProfileError.setText(message);
        textViewProfileError.setVisibility(View.VISIBLE);
    }

    private void showSuccess(String message) {
        textViewProfileError.setVisibility(View.GONE);
        textViewProfileSuccess.setText(message);
        textViewProfileSuccess.setVisibility(View.VISIBLE);
    }

    private void hideMessages() {
        textViewProfileError.setVisibility(View.GONE);
        textViewProfileSuccess.setVisibility(View.GONE);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
