package com.example.finalprojectbankapp.ui.customer;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.util.DateTimeUtil;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.google.android.material.button.MaterialButton;

import java.util.Date;

// Biên lai dùng chung cho mọi loại giao dịch.
public class ReceiptActivity extends AppCompatActivity {

    private static final String EXTRA_TITLE = "extra_receipt_title";
    private static final String EXTRA_REFERENCE_CODE = "extra_receipt_reference_code";
    private static final String EXTRA_ACCOUNT = "extra_receipt_account";
    private static final String EXTRA_COUNTERPARTY_ACCOUNT = "extra_receipt_counterparty_account";
    private static final String EXTRA_COUNTERPARTY_NAME = "extra_receipt_counterparty_name";
    private static final String EXTRA_AMOUNT = "extra_receipt_amount";
    private static final String EXTRA_FEE = "extra_receipt_fee";
    private static final String EXTRA_BALANCE_AFTER = "extra_receipt_balance_after";
    private static final String EXTRA_DESCRIPTION = "extra_receipt_description";
    private static final String EXTRA_TIME = "extra_receipt_time";

    // counterpartyAccount và counterpartyName có thể null (nạp/rút không có bên đối ứng).
    public static Intent createIntent(Context context,
                                      String title,
                                      String referenceCode,
                                      String accountNumber,
                                      String counterpartyAccount,
                                      String counterpartyName,
                                      long amount,
                                      long fee,
                                      long balanceAfter,
                                      String description,
                                      long timeMilliseconds) {
        Intent intent = new Intent(context, ReceiptActivity.class);
        intent.putExtra(EXTRA_TITLE, title);
        intent.putExtra(EXTRA_REFERENCE_CODE, referenceCode);
        intent.putExtra(EXTRA_ACCOUNT, accountNumber);
        intent.putExtra(EXTRA_COUNTERPARTY_ACCOUNT, counterpartyAccount);
        intent.putExtra(EXTRA_COUNTERPARTY_NAME, counterpartyName);
        intent.putExtra(EXTRA_AMOUNT, amount);
        intent.putExtra(EXTRA_FEE, fee);
        intent.putExtra(EXTRA_BALANCE_AFTER, balanceAfter);
        intent.putExtra(EXTRA_DESCRIPTION, description);
        intent.putExtra(EXTRA_TIME, timeMilliseconds);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receipt);
        setTitle("Biên lai");

        TextView textViewReceiptTitle = findViewById(R.id.textViewReceiptTitle);
        TextView textViewReceiptAmount = findViewById(R.id.textViewReceiptAmount);
        TextView textViewReceiptDetails = findViewById(R.id.textViewReceiptDetails);
        MaterialButton buttonReceiptDone = findViewById(R.id.buttonReceiptDone);

        Intent intent = getIntent();

        textViewReceiptTitle.setText(intent.getStringExtra(EXTRA_TITLE));

        long amount = intent.getLongExtra(EXTRA_AMOUNT, 0L);
        long fee = intent.getLongExtra(EXTRA_FEE, 0L);
        long balanceAfter = intent.getLongExtra(EXTRA_BALANCE_AFTER, 0L);
        long timeMilliseconds = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis());

        textViewReceiptAmount.setText(MoneyFormatter.formatVnd(amount));

        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("Mã giao dịch: ")
                .append(intent.getStringExtra(EXTRA_REFERENCE_CODE)).append("\n");
        stringBuilder.append("Thời gian: ")
                .append(DateTimeUtil.formatDateTime(new Date(timeMilliseconds))).append("\n");
        stringBuilder.append("Tài khoản: ")
                .append(intent.getStringExtra(EXTRA_ACCOUNT)).append("\n");

        String counterpartyAccount = intent.getStringExtra(EXTRA_COUNTERPARTY_ACCOUNT);
        if (counterpartyAccount != null) {
            stringBuilder.append("Tới tài khoản: ").append(counterpartyAccount).append("\n");
        }

        String counterpartyName = intent.getStringExtra(EXTRA_COUNTERPARTY_NAME);
        if (counterpartyName != null) {
            stringBuilder.append("Người nhận: ").append(counterpartyName).append("\n");
        }

        stringBuilder.append("Phí: ").append(MoneyFormatter.formatVnd(fee)).append("\n");
        stringBuilder.append("Số dư sau giao dịch: ")
                .append(MoneyFormatter.formatVnd(balanceAfter));

        String description = intent.getStringExtra(EXTRA_DESCRIPTION);
        if (description != null && !description.isEmpty()) {
            stringBuilder.append("\nNội dung: ").append(description);
        }

        textViewReceiptDetails.setText(stringBuilder.toString());

        buttonReceiptDone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goBackToHome();
            }
        });

        // Nút Back cũng về trang chủ, không quay lại màn OTP/chuyển tiền đã dùng xong.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goBackToHome();
            }
        });
    }

    private void goBackToHome() {
        Intent homeIntent = new Intent(this, CustomerHomeActivity.class);
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(homeIntent);
        finish();
    }
}