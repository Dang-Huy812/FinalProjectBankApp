
package com.example.finalprojectbankapp.ui.customer;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.util.MoneyFormatter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionHistoryAdapter
        extends RecyclerView.Adapter<TransactionHistoryAdapter.TransactionViewHolder> {

    private final List<TransactionRecord> transactions =
            new ArrayList<TransactionRecord>();

    public void setTransactions(List<TransactionRecord> newTransactions) {
        transactions.clear();

        if (newTransactions != null) {
            transactions.addAll(newTransactions);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction_history, parent, false);

        return new TransactionViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(
            @NonNull TransactionViewHolder holder,
            int position
    ) {
        TransactionRecord transaction = transactions.get(position);

        holder.textViewType.setText(
                getTransactionTypeLabel(transaction.getType())
        );

        long amount = transaction.getAmount() == null
                ? 0L
                : transaction.getAmount().longValue();

        String amountLabel = MoneyFormatter.formatVnd(amount);

        boolean isCredit = TransactionRecord.DIRECTION_CREDIT.equals(
                transaction.getDirection()
        );

        if (isCredit) {
            amountLabel = "+ " + amountLabel;
            holder.textViewAmount.setTextColor(Color.rgb(46, 125, 50));
        } else {
            amountLabel = "- " + amountLabel;
            holder.textViewAmount.setTextColor(Color.rgb(211, 47, 47));
        }

        holder.textViewAmount.setText(amountLabel);

        holder.textViewAccount.setText(
                "Tài khoản: " + getSafeText(transaction.getAccountNumber())
        );

        String counterparty = transaction.getCounterpartyName();

        if (counterparty == null || counterparty.trim().isEmpty()) {
            counterparty = transaction.getCounterpartyAccountNumber();
        }

        if (counterparty == null || counterparty.trim().isEmpty()) {
            holder.textViewCounterparty.setVisibility(View.GONE);
        } else {
            holder.textViewCounterparty.setVisibility(View.VISIBLE);
            holder.textViewCounterparty.setText("Đối tác: " + counterparty);
        }

        String description = transaction.getDescription();

        if (description == null || description.trim().isEmpty()) {
            holder.textViewDescription.setVisibility(View.GONE);
        } else {
            holder.textViewDescription.setVisibility(View.VISIBLE);
            holder.textViewDescription.setText("Nội dung: " + description);
        }

        if (transaction.getCreatedAt() != null) {
            Date createdDate = transaction.getCreatedAt().toDate();

            SimpleDateFormat dateFormat = new SimpleDateFormat(
                    "dd/MM/yyyy HH:mm",
                    Locale.getDefault()
            );

            holder.textViewDate.setText(
                    dateFormat.format(createdDate)
            );
        } else {
            holder.textViewDate.setText("Không có thời gian");
        }

        if (TransactionRecord.STATUS_SUCCESS.equals(transaction.getStatus())) {
            holder.textViewStatus.setText("Thành công");
            holder.textViewStatus.setTextColor(Color.rgb(46, 125, 50));
        } else if (TransactionRecord.STATUS_FAILED.equals(transaction.getStatus())) {
            holder.textViewStatus.setText("Thất bại");
            holder.textViewStatus.setTextColor(Color.rgb(211, 47, 47));
        } else {
            holder.textViewStatus.setText("Không xác định");
            holder.textViewStatus.setTextColor(Color.GRAY);
        }
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    private String getTransactionTypeLabel(String type) {
        if (TransactionRecord.TYPE_DEPOSIT.equals(type)) {
            return "Nạp tiền";
        }

        if (TransactionRecord.TYPE_WITHDRAW.equals(type)) {
            return "Rút tiền";
        }

        if (TransactionRecord.TYPE_TRANSFER_OUT.equals(type)) {
            return "Chuyển tiền";
        }

        if (TransactionRecord.TYPE_TRANSFER_IN.equals(type)) {
            return "Nhận tiền";
        }

        if (TransactionRecord.TYPE_INTERBANK_OUT.equals(type)) {
            return "Chuyển liên ngân hàng";
        }

        if (TransactionRecord.TYPE_PAYMENT.equals(type)) {
            return "Thanh toán";
        }

        if (TransactionRecord.TYPE_VNPAY_TOPUP.equals(type)) {
            return "Nạp tiền VNPay";
        }

        return "Giao dịch khác";
    }

    private String getSafeText(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "Không xác định";
        }

        return value;
    }

    public static class TransactionViewHolder extends RecyclerView.ViewHolder {

        private final TextView textViewType;
        private final TextView textViewAmount;
        private final TextView textViewAccount;
        private final TextView textViewCounterparty;
        private final TextView textViewDescription;
        private final TextView textViewDate;
        private final TextView textViewStatus;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);

            textViewType = itemView.findViewById(
                    R.id.textViewTransactionType
            );

            textViewAmount = itemView.findViewById(
                    R.id.textViewTransactionAmount
            );

            textViewAccount = itemView.findViewById(
                    R.id.textViewTransactionAccount
            );

            textViewCounterparty = itemView.findViewById(
                    R.id.textViewTransactionCounterparty
            );

            textViewDescription = itemView.findViewById(
                    R.id.textViewTransactionDescription
            );

            textViewDate = itemView.findViewById(
                    R.id.textViewTransactionDate
            );

            textViewStatus = itemView.findViewById(
                    R.id.textViewTransactionStatus
            );
        }
    }
}
