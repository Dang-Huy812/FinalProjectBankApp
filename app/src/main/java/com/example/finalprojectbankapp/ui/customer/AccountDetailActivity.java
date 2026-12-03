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
    private MaterialButton buttonToggleFrequency;

    private AccountDetailViewModel accountDetailViewModel;
    private MortgageDetailViewModel mortgageDetailViewModel;

    private String accountNumber;
    private Account currentAccount;

    private boolean isBiweeklySelected;
    private boolean hasSelectedFrequency;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        accountNumber = getIntent().getStringExtra(
                ScreenNavigator.EXTRA_ACCOUNT_NUMBER
        );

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

        accountDetailViewModel = new ViewModelProvider(this)
                .get(AccountDetailViewModel.class);

        mortgageDetailViewModel = new ViewModelProvider(this)
                .get(MortgageDetailViewModel.class);

        observeAccount();
        accountDetailViewModel.startObserving(accountNumber);

        buttonCopyAccountNumber.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        copyAccountNumber();
                    }
                }
        );

        buttonToggleFrequency.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        isBiweeklySelected = !isBiweeklySelected;
                        hasSelectedFrequency = true;

                        if (currentAccount != null) {
                            showMortgageDetails(currentAccount);
                        }
                    }
                }
        );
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
        buttonToggleFrequency = findViewById(R.id.buttonToggleFrequency);
    }

    private void observeAccount() {
        accountDetailViewModel.getAccountResult().observe(
                this,
                new Observer<Resource<Account>>() {
                    @Override
                    public void onChanged(Resource<Account> resource) {
                        showAccountResult(resource);
                    }
                }
        );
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

        Account account = resource.getData();

        if (account == null) {
            textViewError.setText("Không có dữ liệu tài khoản");
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        currentAccount = account;
        showAccount(account);
    }

    private void showAccount(Account account) {
        String type = account.getType();

        textViewTypeLabel.setText(
                AccountDisplayHelper.getTypeLabel(type)
        );

        textViewAccountNumber.setText(
                "Số tài khoản: " + account.getAccountNumber()
        );

        textViewAmountLabel.setText(
                AccountDisplayHelper.getMainAmountLabel(type)
        );

        textViewAmount.setText(
                MoneyFormatter.formatVnd(
                        AccountDisplayHelper.getMainAmount(account)
                )
        );

        StringBuilder stringBuilder = new StringBuilder();

        if (Account.STATUS_CLOSED.equals(account.getStatus())) {
            stringBuilder.append("Trạng thái: Đã đóng\n");
        } else {
            stringBuilder.append("Trạng thái: Đang hoạt động\n");
        }

        if (account.getCreatedAt() != null) {
            stringBuilder.append("Ngày mở: ")
                    .append(DateTimeUtil.formatDate(
                            account.getCreatedAt().toDate()
                    ))
                    .append("\n");
        }

        if (Account.TYPE_CHECKING.equals(type)) {
            showCheckingDetails(account, stringBuilder);
        } else if (Account.TYPE_SAVING.equals(type)) {
            buttonToggleFrequency.setVisibility(View.GONE);

            stringBuilder.append(
                    "\n(Lãi suất và lãi hàng tháng sẽ hiển thị ở bước sau)"
            );

            textViewExtra.setText(stringBuilder.toString());
        } else if (Account.TYPE_MORTGAGE.equals(type)) {
            showMortgageDetails(account);
        } else {
            buttonToggleFrequency.setVisibility(View.GONE);
            textViewExtra.setText(stringBuilder.toString());
        }
    }

    private void showCheckingDetails(
            Account account,
            StringBuilder stringBuilder
    ) {
        buttonToggleFrequency.setVisibility(View.GONE);

        long spentToday = 0L;

        if (DateTimeUtil.isToday(account.getDailySpentDate())
                && account.getDailySpentAmount() != null) {
            spentToday = account.getDailySpentAmount().longValue();
        }

        stringBuilder.append("Đã chi hôm nay: ")
                .append(MoneyFormatter.formatVnd(spentToday));

        textViewExtra.setText(stringBuilder.toString());
    }

    private void showMortgageDetails(Account account) {
        buttonToggleFrequency.setVisibility(View.VISIBLE);

        if (!hasSelectedFrequency) {
            isBiweeklySelected = Account.FREQUENCY_BIWEEKLY.equals(
                    account.getPaymentFrequency()
            );
        }

        long paymentAmount = mortgageDetailViewModel.calculatePayment(
                account,
                isBiweeklySelected
        );

        double numberOfPeriods =
                mortgageDetailViewModel.calculateNumberOfPeriods(
                        account.getTermMonths() == null
                                ? 0L
                                : account.getTermMonths().longValue(),
                        isBiweeklySelected
                );

        String frequencyLabel;
        String nextFrequencyLabel;

        if (isBiweeklySelected) {
            frequencyLabel = "2 tuần một lần";
            nextFrequencyLabel = "Xem theo chu kỳ hàng tháng";
        } else {
            frequencyLabel = "Hàng tháng";
            nextFrequencyLabel = "Xem theo chu kỳ 2 tuần";
        }

        buttonToggleFrequency.setText(nextFrequencyLabel);

        StringBuilder stringBuilder = new StringBuilder();

        stringBuilder.append("Số tiền vay ban đầu: ")
                .append(MoneyFormatter.formatVnd(
                        account.getLoanAmount() == null
                                ? 0L
                                : account.getLoanAmount().longValue()
                ))
                .append("\n");

        stringBuilder.append("Lãi suất: ")
                .append(String.format(
                        java.util.Locale.getDefault(),
                        "%.2f",
                        account.getAnnualInterestRate() == null
                                ? 0.0
                                : account.getAnnualInterestRate()
                ))
                .append("%/năm\n");

        stringBuilder.append("Kỳ hạn vay: ")
                .append(account.getTermMonths() == null
                        ? 0L
                        : account.getTermMonths())
                .append(" tháng\n");

        stringBuilder.append("Chu kỳ thanh toán: ")
                .append(frequencyLabel)
                .append("\n");

        stringBuilder.append("Số kỳ thanh toán: ")
                .append(String.format(
                        java.util.Locale.getDefault(),
                        "%.2f",
                        numberOfPeriods
                ))
                .append("\n");

        stringBuilder.append("Số tiền phải trả mỗi kỳ: ")
                .append(MoneyFormatter.formatVnd(paymentAmount))
                .append("\n");

        if (account.getNextDueDate() != null) {
            stringBuilder.append("Ngày đến hạn tiếp theo: ")
                    .append(DateTimeUtil.formatDate(
                            account.getNextDueDate().toDate()
                    ));
        } else {
            stringBuilder.append("Chưa có ngày đến hạn tiếp theo");
        }

        textViewExtra.setText(stringBuilder.toString());
    }

    private void copyAccountNumber() {
        ClipboardManager clipboardManager =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        ClipData clipData = ClipData.newPlainText(
                "Số tài khoản",
                accountNumber
        );

        clipboardManager.setPrimaryClip(clipData);

        Toast.makeText(
                this,
                "Đã sao chép số tài khoản",
                Toast.LENGTH_SHORT
        ).show();
    }
}