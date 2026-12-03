package com.example.finalprojectbankapp.ui.customer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.AccountDisplayHelper;
import com.example.finalprojectbankapp.util.DateTimeUtil;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;

public class AccountDetailActivity extends AppCompatActivity {

    private TextView textViewTypeLabel;
    private TextView textViewAccountNumber;
    private TextView textViewAmountLabel;
    private TextView textViewAmount;
    private TextView textViewExtra;
    private TextView textViewError;
    private ProgressBar progressBarDetail;
    private MaterialButton buttonCopyAccountNumber;

    private AccountDetailViewModel accountDetailViewModel;
    private String accountNumber;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        accountNumber = getIntent().getStringExtra(ScreenNavigator.EXTRA_ACCOUNT_NUMBER);
        if (accountNumber == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_account_detail);
        setTitle("Chi tiết tài khoản");
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();

        accountDetailViewModel = new ViewModelProvider(this).get(AccountDetailViewModel.class);
        observeAccount();
        accountDetailViewModel.startObserving(accountNumber);

        buttonCopyAccountNumber.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                copyAccountNumber();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        textViewTypeLabel = findViewById(R.id.textViewTypeLabel);
        textViewAccountNumber = findViewById(R.id.textViewAccountNumber);
        textViewAmountLabel = findViewById(R.id.textViewAmountLabel);
        textViewAmount = findViewById(R.id.textViewAmount);
        textViewExtra = findViewById(R.id.textViewExtra);
        textViewError = findViewById(R.id.textViewError);
        progressBarDetail = findViewById(R.id.progressBarDetail);
        buttonCopyAccountNumber = findViewById(R.id.buttonCopyAccountNumber);
    }

    private void observeAccount() {
        accountDetailViewModel.getAccountResult().observe(this, new Observer<Resource<Account>>() {
            @Override
            public void onChanged(Resource<Account> resource) {
                showAccountResult(resource);
            }
        });
    }

    private void showAccountResult(Resource<Account> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarDetail.setVisibility(View.VISIBLE);
            textViewError.setVisibility(View.GONE);
            return;
        }

        progressBarDetail.setVisibility(View.GONE);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        textViewError.setVisibility(View.GONE);
        showAccount(resource.getData());
    }

    private void showAccount(Account account) {
        String type = account.getType();

        textViewTypeLabel.setText(AccountDisplayHelper.getTypeLabel(type));
        textViewAccountNumber.setText("Số tài khoản: " + account.getAccountNumber());
        textViewAmountLabel.setText(AccountDisplayHelper.getMainAmountLabel(type));
        textViewAmount.setText(
                MoneyFormatter.formatVnd(AccountDisplayHelper.getMainAmount(account)));

        StringBuilder stringBuilder = new StringBuilder();

        if (Account.STATUS_CLOSED.equals(account.getStatus())) {
            stringBuilder.append("Trạng thái: Đã đóng\n");
        } else {
            stringBuilder.append("Trạng thái: Đang hoạt động\n");
        }

        if (account.getCreatedAt() != null) {
            stringBuilder.append("Ngày mở: ")
                    .append(DateTimeUtil.formatDate(account.getCreatedAt().toDate()))
                    .append("\n");
        }

        if (Account.TYPE_CHECKING.equals(type)) {
            long spentToday = 0L;
            if (DateTimeUtil.isToday(account.getDailySpentDate())
                    && account.getDailySpentAmount() != null) {
                spentToday = account.getDailySpentAmount().longValue();
            }
            stringBuilder.append("Đã chi hôm nay: ")
                    .append(MoneyFormatter.formatVnd(spentToday));
        } else if (Account.TYPE_SAVING.equals(type)) {
            stringBuilder.append("\n(Lãi suất và lãi hàng tháng sẽ hiển thị ở bước sau)");
        } else if (Account.TYPE_MORTGAGE.equals(type)) {
            stringBuilder.append("\n(Số tiền phải trả mỗi kỳ sẽ hiển thị ở bước sau)");
        }

        textViewExtra.setText(stringBuilder.toString());
    }

    private void copyAccountNumber() {
        ClipboardManager clipboardManager =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clipData = ClipData.newPlainText("Số tài khoản", accountNumber);
        clipboardManager.setPrimaryClip(clipData);
        Toast.makeText(this, "Đã sao chép số tài khoản", Toast.LENGTH_SHORT).show();
    }
}