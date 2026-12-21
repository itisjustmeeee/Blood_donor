package ru.mirea.project.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.BloodGroupDto;
import ru.mirea.project.android.model.RegisterRequest;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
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
    private RadioGroup roleInput;
    private EditText weightInput;
    private Spinner bloodGroupInput;
    private Button registerButton;
    private ProgressBar progressBar;
    private TextView errorText;
    private RegisterViewModel viewModel;
    private boolean resultSent;
    private boolean bloodGroupsLoaded;
    private Call<List<BloodGroupDto>> bloodGroupsCall;
    private final List<BloodGroupDto> bloodGroups = new ArrayList<>();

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
        roleInput = findViewById(R.id.register_role);
        weightInput = findViewById(R.id.register_weight);
        bloodGroupInput = findViewById(R.id.register_blood_group);
        registerButton = findViewById(R.id.register_submit_button);
        progressBar = findViewById(R.id.register_progress);
        errorText = findViewById(R.id.register_error);

        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);
        viewModel.getState().observe(this, this::renderState);
        registerButton.setOnClickListener(view -> submitRegistration());
        roleInput.setOnCheckedChangeListener((group, checkedId) -> {
            boolean donor = checkedId == R.id.register_role_donor;
            setDonorFieldsVisible(donor);
            if (donor) {
                loadBloodGroups();
            } else {
                errorText.setVisibility(View.GONE);
                updateRegisterButton(true);
            }
        });
        setDonorFieldsVisible(roleInput.getCheckedRadioButtonId() == R.id.register_role_donor);
        loadBloodGroups();
    }

    @Override
    protected void onDestroy() {
        if (bloodGroupsCall != null) {
            bloodGroupsCall.cancel();
        }
        super.onDestroy();
    }

    private void loadBloodGroups() {
        if (bloodGroupsLoaded || bloodGroupsCall != null) {
            return;
        }
        bloodGroupsCall = ApiClient.getInstance(getApplicationContext())
                .getApi().getBloodGroups(null);
        bloodGroupsCall.enqueue(new Callback<List<BloodGroupDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<BloodGroupDto>> call,
                    @NonNull Response<List<BloodGroupDto>> response
            ) {
                bloodGroupsCall = null;
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showBloodGroupError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                bloodGroups.clear();
                if (response.body() != null) {
                    for (BloodGroupDto group : response.body()) {
                        if (group != null && group.enabled
                                && group.id != null && group.code != null) {
                            bloodGroups.add(group);
                        }
                    }
                }
                bloodGroupsLoaded = !bloodGroups.isEmpty();
                List<String> labels = new ArrayList<>();
                for (BloodGroupDto group : bloodGroups) {
                    labels.add(group.code + " · " + group.name);
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        RegisterActivity.this,
                        android.R.layout.simple_spinner_item,
                        labels);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                bloodGroupInput.setAdapter(adapter);
                if (bloodGroups.isEmpty()) {
                    showBloodGroupError(getString(R.string.register_blood_groups_unavailable));
                } else {
                    errorText.setVisibility(View.GONE);
                }
                updateRegisterButton(!labels.isEmpty());
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<BloodGroupDto>> call,
                    @NonNull Throwable error
            ) {
                bloodGroupsCall = null;
                if (!call.isCanceled() && !isFinishing() && !isDestroyed()) {
                    showBloodGroupError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showBloodGroupError(String message) {
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
        updateRegisterButton(false);
    }

    private void submitRegistration() {
        clearFieldErrors();

        String fullName = fullNameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String confirmPassword = confirmPasswordInput.getText().toString();
        String ageValue = ageInput.getText().toString().trim();
        int selectedGenderId = genderInput.getCheckedRadioButtonId();
        int selectedRoleId = roleInput.getCheckedRadioButtonId();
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
        if (selectedRoleId == -1) {
            errorText.setText(R.string.register_role_required);
            errorText.setVisibility(View.VISIBLE);
            valid = false;
        }
        boolean donor = selectedRoleId == R.id.register_role_donor;
        Integer age = donor ? parseInteger(ageValue) : null;
        Integer weight = donor ? parseInteger(weightValue) : null;
        int selectedBloodGroupPosition = bloodGroupInput.getSelectedItemPosition();
        BloodGroupDto selectedBloodGroup = donor && selectedBloodGroupPosition >= 0
                && selectedBloodGroupPosition < bloodGroups.size()
                ? bloodGroups.get(selectedBloodGroupPosition)
                : null;
        if (donor) {
            if (age == null || !Validators.isInRange(age, 18, 120)) {
                ageInput.setError(getString(R.string.register_age_invalid));
                valid = false;
            }
            if (selectedGenderId == -1) {
                errorText.setText(R.string.register_gender_required);
                errorText.setVisibility(View.VISIBLE);
                valid = false;
            }
            if (weight == null || !Validators.isInRange(weight, 50, 300)) {
                weightInput.setError(getString(R.string.register_weight_invalid));
                valid = false;
            }
            if (selectedBloodGroup == null || !bloodGroupsLoaded) {
                errorText.setText(R.string.register_blood_group_required);
                errorText.setVisibility(View.VISIBLE);
                valid = false;
            }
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
        request.gender = donor
                ? selectedGenderId == R.id.register_gender_male ? "male" : "female"
                : null;
        request.weight = weight;
        request.role = !donor
                ? "ROLE_ADMIN"
                : "ROLE_DONOR";
        request.bloodGroupId = donor ? selectedBloodGroup.id : null;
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

    private void setDonorFieldsVisible(boolean visible) {
        int visibility = visible ? View.VISIBLE : View.GONE;
        ageInput.setVisibility(visibility);
        findViewById(R.id.register_gender_label).setVisibility(visibility);
        genderInput.setVisibility(visibility);
        weightInput.setVisibility(visibility);
        findViewById(R.id.register_blood_group_hint).setVisibility(visibility);
        bloodGroupInput.setVisibility(visibility);
        if (bloodGroupInput != null) {
            bloodGroupInput.setEnabled(!visible || bloodGroupsLoaded);
        }
        updateRegisterButton(!visible || bloodGroupsLoaded);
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
        for (int i = 0; i < roleInput.getChildCount(); i++) {
            roleInput.getChildAt(i).setEnabled(enabled);
        }
        weightInput.setEnabled(enabled);
        bloodGroupInput.setEnabled(enabled && bloodGroupsLoaded);
        updateRegisterButton(enabled);
    }

    private void updateRegisterButton(boolean enabled) {
        boolean donor = roleInput != null
                && roleInput.getCheckedRadioButtonId() == R.id.register_role_donor;
        registerButton.setEnabled(enabled && (!donor || bloodGroupsLoaded));
    }
}
