package com.example.finalprojectbankapp.ui.auth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.Resource;

public class SplashActivity extends AppCompatActivity {

    private static final int DELAY_TIME_MILLISECONDS = 2000;

    private Handler splashHandler;
    private Runnable checkSessionRunnable;
    private SplashViewModel splashViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        splashViewModel = new ViewModelProvider(this).get(SplashViewModel.class);
        observeCurrentUserResult();

        splashHandler = new Handler(Looper.getMainLooper());
        checkSessionRunnable = new Runnable() {
            @Override
            public void run() {
                checkSession();
            }
        };
        splashHandler.postDelayed(checkSessionRunnable, DELAY_TIME_MILLISECONDS);
    }

    private void observeCurrentUserResult() {
        splashViewModel.getCurrentUserResult().observe(this, new Observer<Resource<User>>() {
            @Override
            public void onChanged(Resource<User> resource) {
                handleCurrentUserResult(resource);
            }
        });
    }

    private void checkSession() {
        if (!splashViewModel.hasSignedInUser()) {
            ScreenNavigator.openLoginScreen(SplashActivity.this);
            return;
        }

        splashViewModel.loadCurrentUser();
    }

    private void handleCurrentUserResult(Resource<User> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.SUCCESS) {
            ScreenNavigator.openHomeScreen(SplashActivity.this, resource.getData());
            return;
        }

        if (state == Resource.State.ERROR) {
            Toast.makeText(SplashActivity.this, resource.getMessage(), Toast.LENGTH_LONG).show();
            ScreenNavigator.openLoginScreen(SplashActivity.this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Huỷ công việc hẹn giờ nếu màn hình bị đóng trước khi hết 2 giây
        if (splashHandler != null && checkSessionRunnable != null) {
            splashHandler.removeCallbacks(checkSessionRunnable);
        }
    }
}