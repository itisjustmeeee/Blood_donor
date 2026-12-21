package ru.mirea.project.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import ru.mirea.project.android.R;

public class LoginActivity extends AppCompatActivity {
    private static final String KEY_LOGIN = "login";

    private EditText loginInput;
    private EditText passwordInput;
    private Button loginButton;
    private ProgressBar progressBar;
    private TextView errorText;
    private AuthViewModel viewModel;
    private boolean navigated;
    private ActivityResultLauncher<Intent> registerLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        loginInput = findViewById(R.id.login_input);
        passwordInput = findViewById(R.id.password_input);
        loginButton = findViewById(R.id.login_button);
        progressBar = findViewById(R.id.login_progress);
        errorText = findViewById(R.id.login_error);

        registerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        String email = result.getData().getStringExtra(RegisterActivity.EXTRA_EMAIL);
                        if (email != null) {
                            loginInput.setText(email);
                        }
                        passwordInput.setText("");
                        android.widget.Toast.makeText(
                                this,
                                R.string.register_success,
                                android.widget.Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );

        if (savedInstanceState != null) {
            loginInput.setText(savedInstanceState.getString(KEY_LOGIN, ""));
        }

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(this, this::renderState);
        loginButton.setOnClickListener(view -> submitLogin());
        findViewById(R.id.register_button).setOnClickListener(view ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class)));
        viewModel.restoreSessionIfAvailable();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(KEY_LOGIN, loginInput.getText().toString());
        super.onSaveInstanceState(outState);
    }

    private void submitLogin() {
        String login = loginInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        if (TextUtils.isEmpty(login) || TextUtils.isEmpty(password)) {
            showError(getString(R.string.login_validation_required));
            return;
        }

        errorText.setVisibility(View.GONE);
        viewModel.login(login, password);
        passwordInput.setText("");
    }

    private void renderState(AuthViewModel.State state) {
        boolean loading = state.status == AuthViewModel.Status.LOADING;
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);

        if (state.status == AuthViewModel.Status.ERROR) {
            showError(state.message);
        } else if (state.status == AuthViewModel.Status.IDLE) {
            errorText.setVisibility(View.GONE);
        } else if (state.status == AuthViewModel.Status.MUST_CHANGE_PASSWORD) {
            openChangePassword();
        } else if (state.status == AuthViewModel.Status.AUTHENTICATED) {
            openMain();
        }
    }

    private void showError(String message) {
        errorText.setText(message == null
                ? getString(R.string.error_generic)
                : message);
        errorText.setVisibility(View.VISIBLE);
    }

    private void openChangePassword() {
        if (navigated || isFinishing()) {
            return;
        }
        navigated = true;
        startActivity(new Intent(this, ChangePasswordActivity.class));
        finish();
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
