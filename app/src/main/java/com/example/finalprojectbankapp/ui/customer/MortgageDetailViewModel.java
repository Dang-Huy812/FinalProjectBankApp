package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.Account;

public class MortgageDetailViewModel extends ViewModel {

    public long calculatePayment(Account account, boolean isBiweekly) {
        if (account == null
                || account.getOutstandingBalance() == null
                || account.getAnnualInterestRate() == null
                || account.getTermMonths() == null) {
            return 0L;
        }

        double principal = account.getOutstandingBalance().doubleValue();
        double annualInterestRate = account.getAnnualInterestRate().doubleValue();
        double termMonths = account.getTermMonths().doubleValue();

        if (principal <= 0 || annualInterestRate <= 0 || termMonths <= 0) {
            return 0L;
        }

        double periodicInterestRate;
        double numberOfPeriods;

        if (isBiweekly) {
            periodicInterestRate = annualInterestRate / 100.0 / 26.0;
            numberOfPeriods = termMonths * 26.0 / 12.0;
        } else {
            periodicInterestRate = annualInterestRate / 100.0 / 12.0;
            numberOfPeriods = termMonths;
        }

        if (periodicInterestRate <= 0 || numberOfPeriods <= 0) {
            return 0L;
        }

        double denominator = 1.0 - Math.pow(
                1.0 + periodicInterestRate,
                -numberOfPeriods
        );

        if (denominator <= 0) {
            return 0L;
        }

        double payment = principal * periodicInterestRate / denominator;

        return Math.round(payment);
    }

    public double calculateNumberOfPeriods(long termMonths, boolean isBiweekly) {
        if (termMonths <= 0) {
            return 0.0;
        }

        if (isBiweekly) {
            return termMonths * 26.0 / 12.0;
        }

        return termMonths;
    }
}