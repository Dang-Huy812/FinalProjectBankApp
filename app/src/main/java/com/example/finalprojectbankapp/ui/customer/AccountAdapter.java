package com.example.finalprojectbankapp.ui.customer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.util.AccountDisplayHelper;
import com.example.finalprojectbankapp.util.MoneyFormatter;

import java.util.ArrayList;
import java.util.List;

public class AccountAdapter extends RecyclerView.Adapter<AccountAdapter.AccountViewHolder> {

    public interface OnAccountClickListener {
        void onAccountClick(Account account);
    }

    private final List<Account> accounts = new ArrayList<Account>();
    private final OnAccountClickListener clickListener;

    public AccountAdapter(OnAccountClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void setAccounts(List<Account> newAccounts) {
        accounts.clear();
        accounts.addAll(newAccounts);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AccountViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account, parent, false);
        return new AccountViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull AccountViewHolder holder, int position) {
        final Account account = accounts.get(position);

        String typeLabel = AccountDisplayHelper.getTypeLabel(account.getType());
        if (Account.STATUS_CLOSED.equals(account.getStatus())) {
            typeLabel = typeLabel + " (đã đóng)";
        }
        holder.textViewTypeLabel.setText(typeLabel);
        holder.textViewAccountNumber.setText("Số TK: " + account.getAccountNumber());

        String amountLabel = AccountDisplayHelper.getMainAmountLabel(account.getType());
        long amount = AccountDisplayHelper.getMainAmount(account);
        holder.textViewAmount.setText(amountLabel + ": " + MoneyFormatter.formatVnd(amount));

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                clickListener.onAccountClick(account);
            }
        });
    }

    @Override
    public int getItemCount() {
        return accounts.size();
    }

    public static class AccountViewHolder extends RecyclerView.ViewHolder {

        private final TextView textViewTypeLabel;
        private final TextView textViewAccountNumber;
        private final TextView textViewAmount;

        public AccountViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewTypeLabel = itemView.findViewById(R.id.textViewTypeLabel);
            textViewAccountNumber = itemView.findViewById(R.id.textViewAccountNumber);
            textViewAmount = itemView.findViewById(R.id.textViewAmount);
        }
    }
}