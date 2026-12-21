package ru.mirea.project.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import ru.mirea.project.android.R;
import ru.mirea.project.android.util.Validators;

public class ChangePasswordActivity extends AppCompatActivity {
    private EditText oldPasswordInput;
    private EditText newPasswordInput;
    private Button changePasswordButton;
    private ProgressBar progressBar;
    private TextView errorText;
    private AuthViewModel viewModel;
    private boolean navigated;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        oldPasswordInput = findViewById(R.id.old_password_input);
        newPasswordInput = findViewById(R.id.new_password_input);
        changePasswordButton = findViewById(R.id.change_password_button);
        progressBar = findViewById(R.id.change_password_progress);
        errorText = findViewById(R.id.change_password_error);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(this, this::renderState);
        changePasswordButton.setOnClickListener(view -> submitPasswordChange());
    }

    private void submitPasswordChange() {
        String oldPassword = oldPasswordInput.getText().toString();
        String newPassword = newPasswordInput.getText().toString();

        if (TextUtils.isEmpty(oldPassword) || TextUtils.isEmpty(newPassword)) {
            showError(getString(R.string.password_validation_required));
            return;
        }
        if (!Validators.isValidPassword(newPassword)) {
            showError(getString(R.string.password_validation_rules));
            return;
        }
        if (oldPassword.equals(newPassword)) {
            showError(getString(R.string.password_validation_same));
            return;
        }

        errorText.setVisibility(View.GONE);
        viewModel.changePassword(oldPassword, newPassword);
    }

    private void renderState(AuthViewModel.State state) {
        boolean loading = state.status == AuthViewModel.Status.LOADING;
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        changePasswordButton.setEnabled(!loading);

        if (state.status == AuthViewModel.Status.ERROR) {
            showError(state.message);
        } else if (state.status == AuthViewModel.Status.IDLE) {
            errorText.setVisibility(View.GONE);
        } else if (state.status == AuthViewModel.Status.AUTHENTICATED) {
            oldPasswordInput.setText("");
            newPasswordInput.setText("");
            openMain();
        }
    }

    private void showError(String message) {
        errorText.setText(message == null
                ? getString(R.string.error_generic)
                : message);
        errorText.setVisibility(View.VISIBLE);
    }

    private void openMain() {
        if (navigated || isFinishing()) {
            return;
        }
        navigated = true;
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
