package com.example.finalprojectbankapp.ui.officer;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.InterestRate;
import com.example.finalprojectbankapp.data.model.InterestRateHistory;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.DateTimeUtil;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InterestRateActivity extends AppCompatActivity {

    private static final double INVALID_NUMBER = -1.0;
    private static final double MAXIMUM_INTEREST_RATE = 30.0;

    private TextView textViewRates;
    private TextView textViewHistory;
    private TextView textViewError;
    private TextView textViewSuccess;
    private Spinner spinnerTerm;
    private TextInputLayout textInputLayoutRate;
    private TextInputEditText editTextRate;
    private MaterialButton buttonSaveRate;
    private MaterialButton buttonInitializeDefaults;
    private ProgressBar progressBarRate;

    private InterestRateViewModel interestRateViewModel;
    private Map<Long, InterestRate> currentRates = new HashMap<Long, InterestRate>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String userRole = getIntent().getStringExtra(ScreenNavigator.EXTRA_USER_ROLE);
        if (!User.ROLE_OFFICER.equals(userRole)) {
            finish();
            return;
        }

        setContentView(R.layout.activity_interest_rate);
        setTitle("Lãi suất tiết kiệm");
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();

        interestRateViewModel = new ViewModelProvider(this).get(InterestRateViewModel.class);
        observeRates();
        observeHistory();
        observeSaveResult();

        setupTermSpinner();

        if (interestRateViewModel.getRatesResult().getValue() == null) {
            interestRateViewModel.loadRates();
        }

        buttonSaveRate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                handleSaveClick();
            }
        });

        buttonInitializeDefaults.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                interestRateViewModel.initializeDefaultRates();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        textViewRates = findViewById(R.id.textViewRates);
        textViewHistory = findViewById(R.id.textViewHistory);
        textViewError = findViewById(R.id.textViewError);
        textViewSuccess = findViewById(R.id.textViewSuccess);
        spinnerTerm = findViewById(R.id.spinnerTerm);
        textInputLayoutRate = findViewById(R.id.textInputLayoutRate);
        editTextRate = findViewById(R.id.editTextRate);
        buttonSaveRate = findViewById(R.id.buttonSaveRate);
        buttonInitializeDefaults = findViewById(R.id.buttonInitializeDefaults);
        progressBarRate = findViewById(R.id.progressBarRate);
    }

    private void setupTermSpinner() {
        String[] termLabels = new String[InterestRate.TERM_MONTHS_OPTIONS.length];
        for (int index = 0; index < termLabels.length; index++) {
            termLabels[index] = InterestRate.getTermLabel(InterestRate.TERM_MONTHS_OPTIONS[index]);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, termLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTerm.setAdapter(adapter);

        spinnerTerm.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                textInputLayoutRate.setError(null);
                fillCurrentRate();
                interestRateViewModel.loadHistory(InterestRate.TERM_MONTHS_OPTIONS[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void observeRates() {
        interestRateViewModel.getRatesResult().observe(this,
                new Observer<Resource<Map<Long, InterestRate>>>() {
                    @Override
                    public void onChanged(Resource<Map<Long, InterestRate>> resource) {
                        showRatesResult(resource);
                    }
                });
    }

    private void observeHistory() {
        interestRateViewModel.getHistoryResult().observe(this,
                new Observer<Resource<List<InterestRateHistory>>>() {
                    @Override
                    public void onChanged(Resource<List<InterestRateHistory>> resource) {
                        showHistoryResult(resource);
                    }
                });
    }

    private void observeSaveResult() {
        interestRateViewModel.getSaveResult().observe(this, new Observer<Resource<String>>() {
            @Override
            public void onChanged(Resource<String> resource) {
                showSaveResult(resource);
            }
        });
    }

    private void showRatesResult(Resource<Map<Long, InterestRate>> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarRate.setVisibility(View.VISIBLE);
            return;
        }

        progressBarRate.setVisibility(View.GONE);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        currentRates = resource.getData();
        renderRates();
        fillCurrentRate();

        boolean isAnyTermMissing = false;
        for (int index = 0; index < InterestRate.TERM_MONTHS_OPTIONS.length; index++) {
            Long termMonths = Long.valueOf(InterestRate.TERM_MONTHS_OPTIONS[index]);
            if (!currentRates.containsKey(termMonths)) {
                isAnyTermMissing = true;
            }
        }
        if (isAnyTermMissing) {
            buttonInitializeDefaults.setVisibility(View.VISIBLE);
        } else {
            buttonInitializeDefaults.setVisibility(View.GONE);
        }
    }

    private void renderRates() {
        StringBuilder stringBuilder = new StringBuilder();
        for (int index = 0; index < InterestRate.TERM_MONTHS_OPTIONS.length; index++) {
            long termMonths = InterestRate.TERM_MONTHS_OPTIONS[index];
            InterestRate rate = currentRates.get(Long.valueOf(termMonths));

            stringBuilder.append(InterestRate.getTermLabel(termMonths)).append(": ");
            if (rate == null || rate.getAnnualRate() == null) {
                stringBuilder.append("chưa thiết lập");
            } else {
                stringBuilder.append(rate.getAnnualRate()).append(" %/năm");
            }
            stringBuilder.append("\n");
        }
        textViewRates.setText(stringBuilder.toString().trim());
    }

    // Điền sẵn lãi suất hiện hành của kỳ hạn đang chọn vào ô nhập.
    private void fillCurrentRate() {
        int position = spinnerTerm.getSelectedItemPosition();
        if (position < 0) {
            return;
        }

        long termMonths = InterestRate.TERM_MONTHS_OPTIONS[position];
        InterestRate rate = currentRates.get(Long.valueOf(termMonths));
        if (rate != null && rate.getAnnualRate() != null) {
            editTextRate.setText(String.valueOf(rate.getAnnualRate()));
        } else {
            editTextRate.setText("");
        }
    }

    private void showHistoryResult(Resource<List<InterestRateHistory>> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            textViewHistory.setText("Đang tải lịch sử...");
            return;
        }

        if (state == Resource.State.ERROR) {
            textViewHistory.setText("Không tải được lịch sử: " + resource.getMessage());
            return;
        }

        List<InterestRateHistory> historyList = resource.getData();
        if (historyList.isEmpty()) {
            textViewHistory.setText("Chưa có lần đổi nào");
            return;
        }

        StringBuilder stringBuilder = new StringBuilder();
        for (int index = 0; index < historyList.size(); index++) {
            InterestRateHistory history = historyList.get(index);

            String changedTime = "";
            if (history.getChangedAt() != null) {
                changedTime = DateTimeUtil.formatDateTime(history.getChangedAt().toDate());
            }

            String oldRateText = "(chưa có)";
            if (history.getOldRate() != null) {
                oldRateText = history.getOldRate() + "%";
            }

            stringBuilder.append(changedTime).append(":  ")
                    .append(oldRateText).append("  →  ")
                    .append(history.getNewRate()).append("%\n");
        }
        textViewHistory.setText(stringBuilder.toString().trim());
    }

    private void showSaveResult(Resource<String> resource) {
        if (resource == null) {
            return;
        }

        textViewError.setVisibility(View.GONE);
        textViewSuccess.setVisibility(View.GONE);

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarRate.setVisibility(View.VISIBLE);
            buttonSaveRate.setEnabled(false);
            buttonInitializeDefaults.setEnabled(false);
            return;
        }

        progressBarRate.setVisibility(View.GONE);
        buttonSaveRate.setEnabled(true);
        buttonInitializeDefaults.setEnabled(true);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        if (state == Resource.State.SUCCESS) {
            textViewSuccess.setText(resource.getData());
            textViewSuccess.setVisibility(View.VISIBLE);
        }
    }

    private void handleSaveClick() {
        textInputLayoutRate.setError(null);

        int position = spinnerTerm.getSelectedItemPosition();
        if (position < 0) {
            return;
        }
        long termMonths = InterestRate.TERM_MONTHS_OPTIONS[position];

        double rate = parseDecimal(readText(editTextRate));
        boolean isInvalidNumber = Double.isNaN(rate) || Double.isInfinite(rate);
        if (isInvalidNumber || rate < 0 || rate > MAXIMUM_INTEREST_RATE) {
            textInputLayoutRate.setError("Lãi suất phải từ 0 đến 30 (%/năm)");
            editTextRate.requestFocus();
            return;
        }

        // Làm tròn tối đa 2 chữ số thập phân.
        double roundedRate = Math.round(rate * 100.0) / 100.0;
        interestRateViewModel.saveRate(termMonths, roundedRate);
    }

    // Đọc số thập phân, chấp nhận cả dấu phẩy. Trả về INVALID_NUMBER (-1) nếu sai.
    private double parseDecimal(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException exception) {
            return INVALID_NUMBER;
        }
    }

    private String readText(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }
}