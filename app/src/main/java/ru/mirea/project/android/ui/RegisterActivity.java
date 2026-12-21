package ru.mirea.project.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import ru.mirea.project.android.R;
import ru.mirea.project.android.model.RegisterRequest;
import ru.mirea.project.android.util.Validators;

public class RegisterActivity extends AppCompatActivity {
    public static final String EXTRA_EMAIL =
            "ru.mirea.project.android.ui.RegisterActivity.EXTRA_EMAIL";

    private EditText fullNameInput;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText confirmPasswordInput;
    private EditText ageInput;
    private RadioGroup genderInput;
    private EditText weightInput;
    private Button registerButton;
    private ProgressBar progressBar;
    private TextView errorText;
    private RegisterViewModel viewModel;
    private boolean resultSent;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        fullNameInput = findViewById(R.id.register_full_name);
        emailInput = findViewById(R.id.register_email);
        passwordInput = findViewById(R.id.register_password);
        confirmPasswordInput = findViewById(R.id.register_confirm_password);
        ageInput = findViewById(R.id.register_age);
        genderInput = findViewById(R.id.register_gender);
        weightInput = findViewById(R.id.register_weight);
        registerButton = findViewById(R.id.register_submit_button);
        progressBar = findViewById(R.id.register_progress);
        errorText = findViewById(R.id.register_error);

        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);
        viewModel.getState().observe(this, this::renderState);
        registerButton.setOnClickListener(view -> submitRegistration());
    }

    private void submitRegistration() {
        clearFieldErrors();

        String fullName = fullNameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String confirmPassword = confirmPasswordInput.getText().toString();
        String ageValue = ageInput.getText().toString().trim();
        int selectedGenderId = genderInput.getCheckedRadioButtonId();
        String weightValue = weightInput.getText().toString().trim();

        boolean valid = true;
        if (TextUtils.isEmpty(fullName) || fullName.length() > 150) {
            fullNameInput.setError(getString(R.string.register_full_name_invalid));
            valid = false;
        }
        if (email.length() > 100 || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError(getString(R.string.register_email_invalid));
            valid = false;
        }
        if (!Validators.isValidRegistrationPassword(password)) {
            passwordInput.setError(getString(R.string.register_password_invalid));
            valid = false;
        }
        if (!password.equals(confirmPassword)) {
            confirmPasswordInput.setError(getString(R.string.register_password_mismatch));
            valid = false;
        }
        Integer age = parseInteger(ageValue);
        if (age == null || !Validators.isInRange(age, 18, 120)) {
            ageInput.setError(getString(R.string.register_age_invalid));
            valid = false;
        }
        if (selectedGenderId == -1) {
            errorText.setText(R.string.register_gender_required);
            errorText.setVisibility(View.VISIBLE);
            valid = false;
        }
        Integer weight = parseInteger(weightValue);
        if (weight == null || !Validators.isInRange(weight, 50, 300)) {
            weightInput.setError(getString(R.string.register_weight_invalid));
            valid = false;
        }
        if (!valid) {
            return;
        }

        errorText.setVisibility(View.GONE);
        RegisterRequest request = new RegisterRequest();
        request.username = email;
        request.password = password;
        request.fullName = fullName;
        request.age = age;
        request.gender = selectedGenderId == R.id.register_gender_male
                ? "male"
                : "female";
        request.weight = weight;
        viewModel.register(request);
        passwordInput.setText("");
        confirmPasswordInput.setText("");
    }

    private Integer parseInteger(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void clearFieldErrors() {
        fullNameInput.setError(null);
        emailInput.setError(null);
        passwordInput.setError(null);
        confirmPasswordInput.setError(null);
        ageInput.setError(null);
        weightInput.setError(null);
    }

    private void renderState(RegisterViewModel.State state) {
        boolean loading = state.status == RegisterViewModel.Status.LOADING;
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        setFormEnabled(!loading);

        if (state.status == RegisterViewModel.Status.ERROR) {
            errorText.setText(state.message == null
                    ? getString(R.string.error_generic)
                    : state.message);
            errorText.setVisibility(View.VISIBLE);
        } else if (state.status == RegisterViewModel.Status.IDLE) {
            errorText.setVisibility(View.GONE);
        } else if (state.status == RegisterViewModel.Status.SUCCESS && !resultSent) {
            resultSent = true;
            Intent result = new Intent();
            result.putExtra(EXTRA_EMAIL, emailInput.getText().toString().trim());
            setResult(RESULT_OK, result);
            finish();
        }
    }

    private void setFormEnabled(boolean enabled) {
        fullNameInput.setEnabled(enabled);
        emailInput.setEnabled(enabled);
        passwordInput.setEnabled(enabled);
        confirmPasswordInput.setEnabled(enabled);
        ageInput.setEnabled(enabled);
        for (int i = 0; i < genderInput.getChildCount(); i++) {
            genderInput.getChildAt(i).setEnabled(enabled);
        }
        weightInput.setEnabled(enabled);
        registerButton.setEnabled(enabled);
    }
}
