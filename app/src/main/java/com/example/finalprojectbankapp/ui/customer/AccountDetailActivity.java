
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
import com.example.finalprojectbankapp.data.model.InterestRate;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.AccountDisplayHelper;
import com.example.finalprojectbankapp.util.DateTimeUtil;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;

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
    private View layoutCheckingActions;
    private MaterialButton buttonDeposit;
    private MaterialButton buttonWithdraw;

    private AccountDetailViewModel accountDetailViewModel;
    private MortgageDetailViewModel mortgageDetailViewModel;
    private SavingDetailViewModel savingDetailViewModel;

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

        savingDetailViewModel = new ViewModelProvider(this)
                .get(SavingDetailViewModel.class);

        observeAccount();
        observeSavingRate();

        accountDetailViewModel.startObserving(accountNumber);

        buttonCopyAccountNumber.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        copyAccountNumber();
                    }
                }
        );

        buttonDeposit.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        ScreenNavigator.openDepositWithdrawScreen(
                                AccountDetailActivity.this,
                                accountNumber,
                                ScreenNavigator.MODE_DEPOSIT
                        );
                    }
                }
        );

        buttonWithdraw.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        ScreenNavigator.openDepositWithdrawScreen(
                                AccountDetailActivity.this,
                                accountNumber,
                                ScreenNavigator.MODE_WITHDRAW
                        );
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
        layoutCheckingActions = findViewById(R.id.layoutCheckingActions);
        buttonDeposit = findViewById(R.id.buttonDeposit);
        buttonWithdraw = findViewById(R.id.buttonWithdraw);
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

    private void observeSavingRate() {
        savingDetailViewModel.getRateResult().observe(
                this,
                new Observer<Resource<InterestRate>>() {
                    @Override
                    public void onChanged(Resource<InterestRate> resource) {
                        showSavingRateResult(resource);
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

        boolean canDepositOrWithdraw = Account.TYPE_CHECKING.equals(type)
                && Account.STATUS_ACTIVE.equals(account.getStatus());
        if (canDepositOrWithdraw) {
            layoutCheckingActions.setVisibility(View.VISIBLE);
        } else {
            layoutCheckingActions.setVisibility(View.GONE);
        }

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
            showSavingDetails(account);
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

    private void showSavingDetails(Account account) {
        buttonToggleFrequency.setVisibility(View.GONE);

        Long termMonths = account.getTermMonths();

        if (termMonths == null) {
            textViewError.setText(
                    "Tài khoản tiết kiệm chưa có thông tin kỳ hạn"
            );
            textViewError.setVisibility(View.VISIBLE);
            textViewExtra.setText(buildSavingBaseInfo(account));
            return;
        }

        savingDetailViewModel.observeRate(termMonths.longValue());
    }

    private void showSavingRateResult(
            Resource<InterestRate> resource
    ) {
        if (currentAccount == null
                || !Account.TYPE_SAVING.equals(currentAccount.getType())
                || resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarDetail.setVisibility(View.VISIBLE);
            textViewError.setVisibility(View.GONE);

            textViewExtra.setText(
                    buildSavingBaseInfo(currentAccount)
                            + "\nĐang tải thông tin lãi suất..."
            );
            return;
        }

        progressBarDetail.setVisibility(View.GONE);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            textViewExtra.setText(
                    buildSavingBaseInfo(currentAccount)
            );
            return;
        }

        InterestRate interestRate = resource.getData();

        if (interestRate == null
                || interestRate.getAnnualRate() == null) {
            textViewError.setText("Dữ liệu lãi suất không hợp lệ");
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        textViewError.setVisibility(View.GONE);

        showSavingRateDetails(currentAccount, interestRate);
    }

    private void showSavingRateDetails(
            Account account,
            InterestRate interestRate
    ) {
        long balance = account.getBalance() == null
                ? 0L
                : account.getBalance().longValue();

        long termMonths = account.getTermMonths() == null
                ? 0L
                : account.getTermMonths().longValue();

        double annualRate = interestRate.getAnnualRate().doubleValue();

        long monthlyInterest = Math.round(
                balance * annualRate / 100.0 / 12.0
        );

        StringBuilder stringBuilder = new StringBuilder();

        stringBuilder.append(buildSavingBaseInfo(account));

        stringBuilder.append("\nKỳ hạn: ")
                .append(InterestRate.getTermLabel(termMonths))
                .append("\n");

        stringBuilder.append("Lãi suất hiện hành: ")
                .append(String.format(
                        Locale.getDefault(),
                        "%.2f",
                        annualRate
                ))
                .append("%/năm\n");

        stringBuilder.append("Lãi dự kiến mỗi tháng: ")
                .append(MoneyFormatter.formatVnd(monthlyInterest))
                .append("\n");

        if (termMonths > 0L) {
            long totalInterest = Math.round(
                    balance * annualRate * termMonths / 1200.0
            );

            stringBuilder.append("Tổng lãi dự kiến đến hạn: ")
                    .append(MoneyFormatter.formatVnd(totalInterest))
                    .append("\n");
        }

        textViewExtra.setText(stringBuilder.toString());
    }

    private String buildSavingBaseInfo(Account account) {
        StringBuilder stringBuilder = new StringBuilder();

        if (Account.STATUS_CLOSED.equals(account.getStatus())) {
            stringBuilder.append("Trạng thái: Đã đóng\n");
        } else {
            stringBuilder.append("Trạng thái: Đang hoạt động\n");
        }

        if (account.getCreatedAt() != null) {
            stringBuilder.append("Ngày mở tài khoản: ")
                    .append(DateTimeUtil.formatDate(
                            account.getCreatedAt().toDate()
                    ))
                    .append("\n");
        }

        if (account.getStartDate() != null) {
            stringBuilder.append("Ngày bắt đầu gửi: ")
                    .append(DateTimeUtil.formatDate(
                            account.getStartDate().toDate()
                    ))
                    .append("\n");
        }

        if (account.getMaturityDate() != null) {
            stringBuilder.append("Ngày đáo hạn: ")
                    .append(DateTimeUtil.formatDate(
                            account.getMaturityDate().toDate()
                    ))
                    .append("\n");
        }

        return stringBuilder.toString();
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
                        Locale.getDefault(),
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
                        Locale.getDefault(),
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
