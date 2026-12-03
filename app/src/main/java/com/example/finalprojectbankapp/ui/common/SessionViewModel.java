package com.example.finalprojectbankapp.ui.common;

import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.repository.AuthRepository;

public class SessionViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();

    public void signOut() {
        authRepository.signOut();
    }
}