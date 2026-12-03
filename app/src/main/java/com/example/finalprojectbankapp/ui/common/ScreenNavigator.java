package com.example.finalprojectbankapp.ui.common;

import android.app.Activity;
import android.content.Intent;

import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.auth.LoginActivity;
import com.example.finalprojectbankapp.ui.customer.CustomerHomeActivity;
import com.example.finalprojectbankapp.ui.officer.OfficerHomeActivity;
import com.example.finalprojectbankapp.ui.customer.AccountDetailActivity;
import com.example.finalprojectbankapp.ui.customer.DepositWithdrawActivity;

public class ScreenNavigator {

    public static final String EXTRA_USER_EMAIL = "extra_user_email";
    public static final String EXTRA_USER_ROLE = "extra_user_role";
    public static final String EXTRA_ACCOUNT_NUMBER = "extra_account_number";
    public static final String EXTRA_TRANSACTION_MODE = "extra_transaction_mode";
    public static final String MODE_DEPOSIT = "deposit";
    public static final String MODE_WITHDRAW = "withdraw";

    private ScreenNavigator() {
    }

    public static void openHomeScreen(Activity currentActivity, User user) {
        Intent homeIntent;

        if (user.isOfficer()) {
            homeIntent = new Intent(currentActivity, OfficerHomeActivity.class);
        } else {
            homeIntent = new Intent(currentActivity, CustomerHomeActivity.class);
        }

        homeIntent.putExtra(EXTRA_USER_EMAIL, user.getEmail());
        homeIntent.putExtra(EXTRA_USER_ROLE, user.getRole());
        startAsNewTask(currentActivity, homeIntent);
    }

    // Mở một màn hình của Officer (không xoá màn trước để nút Back quay lại được).
    public static void openOfficerScreen(Activity currentActivity,
                                         Class<? extends Activity> screenClass) {
        Intent screenIntent = new Intent(currentActivity, screenClass);
        screenIntent.putExtra(EXTRA_USER_ROLE, User.ROLE_OFFICER);
        currentActivity.startActivity(screenIntent);
    }

    // Mở màn chi tiết một tài khoản của khách (không xoá màn trước để nút Back quay lại được).
    public static void openAccountDetailScreen(Activity currentActivity, String accountNumber) {
        Intent detailIntent = new Intent(currentActivity, AccountDetailActivity.class);
        detailIntent.putExtra(EXTRA_ACCOUNT_NUMBER, accountNumber);
        currentActivity.startActivity(detailIntent);
    }

    // Mở màn nạp hoặc rút tiền của một tài khoản checking.
    public static void openDepositWithdrawScreen(Activity currentActivity,
                                                 String accountNumber,
                                                 String mode) {
        Intent transactionIntent = new Intent(currentActivity, DepositWithdrawActivity.class);
        transactionIntent.putExtra(EXTRA_ACCOUNT_NUMBER, accountNumber);
        transactionIntent.putExtra(EXTRA_TRANSACTION_MODE, mode);
        currentActivity.startActivity(transactionIntent);
    }

    public static void openLoginScreen(Activity currentActivity) {
        Intent loginIntent = new Intent(currentActivity, LoginActivity.class);
        startAsNewTask(currentActivity, loginIntent);
    }

    private static void startAsNewTask(Activity currentActivity, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        currentActivity.startActivity(intent);
        currentActivity.finish();
    }
}