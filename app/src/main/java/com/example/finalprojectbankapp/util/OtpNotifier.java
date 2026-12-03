package com.example.finalprojectbankapp.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

// Hiển thị mã OTP bằng thông báo hệ thống để giả lập tin nhắn SMS.
public class OtpNotifier {

    public static final String CHANNEL_ID = "otp_channel";
    private static final String CHANNEL_NAME = "OTP";
    private static final int NOTIFICATION_ID = 1001;

    private OtpNotifier() {
    }

    // Android 13+ cần quyền POST_NOTIFICATIONS; các bản thấp hơn luôn được phép.
    public static boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    }

    public static boolean hasNotificationPermission(Context context) {
        if (!needsNotificationPermission()) {
            return true;
        }
        return ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    // Trả về true nếu đã đăng thông báo, false nếu không có quyền hoặc người dùng tắt thông báo.
    public static boolean showOtp(Context context, String code) {
        if (!hasNotificationPermission(context)) {
            return false;
        }

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        if (!notificationManager.areNotificationsEnabled()) {
            return false;
        }

        createChannelIfNeeded(context);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Mã OTP giao dịch")
                .setContentText("Mã của bạn là " + code + ". Hiệu lực 60 giây, không chia sẻ cho ai.")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Mã của bạn là " + code + ". Hiệu lực 60 giây, không chia sẻ cho ai."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        notificationManager.notify(NOTIFICATION_ID, builder.build());
        return true;
    }

    private static void createChannelIfNeeded(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Mã xác thực giao dịch (giả lập SMS)");
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }
}
