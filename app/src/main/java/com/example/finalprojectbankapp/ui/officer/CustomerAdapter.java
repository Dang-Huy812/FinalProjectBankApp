
package com.example.finalprojectbankapp.ui.officer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.CustomerListItem;
import com.example.finalprojectbankapp.data.model.User;

import java.util.ArrayList;
import java.util.List;

public class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.CustomerViewHolder> {

    public interface OnCustomerClickListener {
        void onCustomerClick(User customer);
    }

    private final List<CustomerListItem> customerList;
    private final OnCustomerClickListener listener;

    public CustomerAdapter(OnCustomerClickListener listener) {
        this.customerList = new ArrayList<CustomerListItem>();
        this.listener = listener;
    }

    public void setCustomers(List<CustomerListItem> customers) {
        customerList.clear();
        customerList.addAll(customers);
        notifyDataSetChanged();
    }

    public void filterCustomers(String keyword, List<CustomerListItem> originalList) {
        customerList.clear();

        for (CustomerListItem item : originalList) {
            if (item.matches(keyword)) {
                customerList.add(item);
            }
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CustomerViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_customer, parent, false);

        return new CustomerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CustomerViewHolder holder,
            int position) {

        CustomerListItem item = customerList.get(position);
        User customer = item.getCustomer();

        String name = customer.getFullName();

        if (name == null || name.trim().isEmpty()) {
            name = "Chưa cập nhật tên";
        }

        String phone = customer.getPhone();

        if (phone == null || phone.trim().isEmpty()) {
            phone = "Chưa cập nhật số điện thoại";
        }

        holder.textViewName.setText(name);
        holder.textViewPhone.setText("SĐT: " + phone);

        if (customer.isActive()) {
            holder.textViewStatus.setText("Trạng thái: Đang hoạt động");
        } else {
            holder.textViewStatus.setText("Trạng thái: Đã khóa");
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                listener.onCustomerClick(customer);
            }
        });
    }

    @Override
    public int getItemCount() {
        return customerList.size();
    }

    public static class CustomerViewHolder extends RecyclerView.ViewHolder {

        private final TextView textViewName;
        private final TextView textViewPhone;
        private final TextView textViewStatus;

        public CustomerViewHolder(@NonNull View itemView) {
            super(itemView);

            textViewName = itemView.findViewById(R.id.textViewCustomerName);
            textViewPhone = itemView.findViewById(R.id.textViewCustomerPhone);
            textViewStatus = itemView.findViewById(R.id.textViewCustomerStatus);
        }
    }
}
