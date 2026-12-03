package com.example.finalprojectbankapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.finalprojectbankapp.R;

public class SplashActivity extends AppCompatActivity {
    private static final int DELAY_TIME = 2000;

    private Handler splashHander; // Handler là hàm hẹn giờ để chạy 1 hàm nào đó trên luồn giao diện
    private Runnable aopenloginRunnable; // Là khối code để Handler chạy

    @Override
    protected void onCreate (Bundle saveInstanceState) {
        super.onCreate(saveInstanceState);
        setContentView(R.layout.activity_splash);

        splashHander = new Handler(Looper.getMainLooper());
        //Tạo obj Handler, nó là đứa đặt công việc vào hàng đợi, Looper là thằng chứa các hàm liên quan đến loop trong đó có getMainLooper là hàm lấy ra cái looper main của chương trình
        aopenloginRunnable = new Runnable() {
            @Override
            public void run() {
                openLoginScreen();
            }
        };
        // Một obj Runnable là nới chứa khối code cho Handler chạy, bắt buộc bên trong phải có hàm run() và nhưng việc cần thực hiện sẽ nằm bên trong hàm này
        splashHander.postDelayed(aopenloginRunnable,DELAY_TIME);
    }

    private void openLoginScreen() {
        Intent loginIntent = new Intent(SplashActivity.this, LoginActivity.class);
        // Đây như là tấm phiếp cho phép đối tượng đi từ SplashAcitivity sang LoginActiity
        startActivity(loginIntent); // Đưa cái fileeus cho Android đẻ nó mở màng Login lên
        finish(); // dùng đề đóng màn hình splash lại nếu không người dùng có thể dùng nút back để trờ về màn hình trước
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (splashHander != null && aopenloginRunnable != null) { // Dòng này kiểm tra xem 2 đứa này đã tạo chưa nếu chưa thì có thể app bị crash
            splashHander.removeCallbacks(aopenloginRunnable); // Thằng hẹn giờ lấy món hàng ra khỏi băng truyền vì nếu không trường hợp người dùng mở ứng dụng rồi thoát ra sau 1s thì 1s sau loginActivity mở lên
            // Chung quy lại là cái hàm Destroy này sẽ chạy khi màn hình này tắt mà khi màn này tát thì có 2 trường hợp 1 là đã vào được LoginActivity tức là openLoginRunnable đã dược Lopper sử dụng tức là khi sử dụng xong hàng không còn trên băng truyền nữa nên khong còn việc gì bận tâm, trường hợp 2 khi ng dùng thoát app trước khi mở LoginActivity thì openLoginRunnable chauw được dùng, mình phải bỏ nó đi không thì nặng trương trình
        }
    }

}
