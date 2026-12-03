package com.example.finalprojectbankapp.data.payment;

import com.example.finalprojectbankapp.data.model.PaymentRequest;

// Chọn Strategy theo loại tiện ích. Các việc sau chỉ thêm một nhánh ở đây.
public class PaymentEffectFactory {

    private PaymentEffectFactory() {
    }

    public static PaymentEffect create(PaymentRequest request) {
        String category = request.getCategory();

        if (PaymentRequest.CATEGORY_ELECTRICITY.equals(category)
                || PaymentRequest.CATEGORY_WATER.equals(category)) {
            return new BillPaymentEffect();
        }

        return new NoPaymentEffect();
    }
}