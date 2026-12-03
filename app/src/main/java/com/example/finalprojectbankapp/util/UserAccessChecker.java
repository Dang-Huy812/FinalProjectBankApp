package com.example.finalprojectbankapp.util;

import com.example.finalprojectbankapp.data.model.User;

public class UserAccessChecker {

    private UserAccessChecker() {
    }

    // Trả về null nếu người dùng được phép vào app,
    // ngược lại trả về nội dung thông báo lý do bị chặn.
    public static String getDeniedMessage(User user) {
        if (user.isLocked()) {
            return "Tài khoản đã bị khoá, vui lòng liên hệ ngân hàng";
        }

        if (!user.isActive()) {
            return "Trạng thái tài khoản không hợp lệ";
        }

        if (!user.isOfficer() && !user.isCustomer()) {
            return "Tài khoản chưa được phân quyền";
        }

        return null;
    }
}