package ru.mirea.project.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.UserDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;

public class MainActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private TextView userNameView;
    private TextView userRoleView;
    private LinearLayout menuItems;
    private Call<UserDto> currentUserCall;
    private final SessionManager.AuthStateListener authStateListener =
            this::returnToLogin;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = SessionManager.getInstance(getApplicationContext());
        if (!sessionManager.isLoggedIn()) {
            returnToLogin();
            return;
        }

        setContentView(R.layout.activity_main);
        userNameView = findViewById(R.id.current_user_name);
        userRoleView = findViewById(R.id.current_user_role);
        menuItems = findViewById(R.id.main_menu_items);

        renderCurrentUser(sessionManager.getCurrentUser());
        populateMenu();
        loadCurrentUser();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (sessionManager != null) {
            sessionManager.addAuthStateListener(authStateListener);
        }
    }

    @Override
    protected void onStop() {
        if (sessionManager != null) {
            sessionManager.removeAuthStateListener(authStateListener);
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (currentUserCall != null) {
            currentUserCall.cancel();
        }
        super.onDestroy();
    }

    private void populateMenu() {
        menuItems.removeAllViews();
        addMenuItem(R.string.menu_analytics,
                () -> startActivity(new Intent(this, AnalyticsActivity.class)));
        addMenuItem(R.string.menu_donation_requests,
                () -> startActivity(new Intent(this, EntityListActivity.class)));
        addMenuItem(R.string.menu_reference, () ->
                startActivity(new Intent(this, DictionaryActivity.class)));

        addMenuItem(R.string.menu_examination_requests, () ->
                startActivity(new Intent(this, MedicalExaminationRequestsActivity.class)));
        addMenuItem(R.string.menu_medical_examinations, () ->
                startActivity(new Intent(this, MedicalExaminationsActivity.class)));
        addMenuItem(R.string.menu_donations, () ->
                startActivity(new Intent(this, DonationsActivity.class)));

        if (sessionManager.hasRole("ADMIN")) {
            addMenuItem(R.string.menu_blood_batches, () ->
                    startActivity(new Intent(this, BloodBatchesActivity.class)));
            addMenuItem(R.string.menu_users, () ->
                    startActivity(new Intent(this, UsersActivity.class)));
            addMenuItem(R.string.menu_audit, () ->
                    startActivity(new Intent(this, AuditActivity.class)));
        }

        addMenuItem(R.string.menu_change_password, () ->
                startActivity(new Intent(this, ChangePasswordActivity.class)));
        addMenuItem(R.string.menu_logout, this::logout);
    }

    private void addMenuItem(int titleResource, Runnable action) {
        Button button = new Button(this);
        button.setText(titleResource);
        button.setAllCaps(false);
        button.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = getResources().getDimensionPixelSize(
                R.dimen.menu_item_spacing
        );
        menuItems.addView(button, params);
    }

    private void renderCurrentUser(@Nullable UserDto user) {
        if (user != null && user.fullName != null && !user.fullName.trim().isEmpty()) {
            userNameView.setText(user.fullName);
        } else if (user != null && user.username != null && !user.username.trim().isEmpty()) {
            userNameView.setText(user.username);
        } else {
            userNameView.setText(R.string.user_loading);
        }
        userRoleView.setText(formatRoles(sessionManager.getRoles()));
    }

    private CharSequence formatRoles(Set<String> roles) {
        if (roles == null || roles.isEmpty()) {
            return getString(R.string.role_unknown);
        }
        List<String> labels = new ArrayList<>();
        for (String role : roles) {
            if ("ROLE_ADMIN".equals(role)) {
                labels.add(getString(R.string.role_admin));
            } else if ("ROLE_EDITOR".equals(role)) {
                labels.add(getString(R.string.role_editor));
            } else if ("ROLE_DONOR".equals(role)) {
                labels.add(getString(R.string.role_donor));
            } else {
                labels.add(role);
            }
        }
        return String.join(", ", labels);
    }

    private void loadCurrentUser() {
        currentUserCall = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getCurrentUser(null);
        currentUserCall.enqueue(new Callback<UserDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<UserDto> call,
                    @NonNull Response<UserDto> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    String message = NetworkErrorHandler.fromResponse(response).getMessage();
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                    return;
                }

                UserDto user = response.body();
                if (user == null) {
                    Toast.makeText(
                            MainActivity.this,
                            R.string.user_load_failed,
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }
                sessionManager.updateCurrentUser(user);
                renderCurrentUser(user);
                populateMenu();
            }

            @Override
            public void onFailure(@NonNull Call<UserDto> call, @NonNull Throwable throwable) {
                if (!call.isCanceled() && !isFinishing() && !isDestroyed()) {
                    Toast.makeText(
                            MainActivity.this,
                            NetworkErrorHandler.fromException(throwable).getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        });
    }

    private void logout() {
        try {
            sessionManager.clear();
        } catch (IOException exception) {
            Toast.makeText(this, R.string.logout_storage_error, Toast.LENGTH_LONG).show();
        }
        returnToLogin();
    }

    private void returnToLogin() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void openPlaceholder(int titleResource) {
        Intent intent = new Intent(this, SectionPlaceholderActivity.class);
        intent.putExtra(SectionPlaceholderActivity.EXTRA_TITLE, getString(titleResource));
        startActivity(intent);
    }
}
