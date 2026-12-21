package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.CreateUserRequest;
import ru.mirea.project.android.model.CreatedUserResponseDto;
import ru.mirea.project.android.model.PageDto;
import ru.mirea.project.android.model.ResetPasswordResponseDto;
import ru.mirea.project.android.model.UpdateUserRequest;
import ru.mirea.project.android.model.UserDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.ui.adapter.UserAdapter;

public final class UsersActivity extends AdminOnlyActivity implements UserAdapter.Listener {
    private static final int PAGE_SIZE = 20;
    private static final String[] ROLES = {"ROLE_DONOR", "ROLE_EDITOR", "ROLE_ADMIN"};

    private final List<Call<?>> activeCalls = new ArrayList<>();
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recycler;
    private TextView emptyView;
    private ProgressBar paginationProgress;
    private UserAdapter adapter;
    private int nextPage;
    private boolean hasMorePages;
    private boolean isLoading;
    private Call<PageDto<UserDto>> pageCall;
    private int generation;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAdmin()) {
            return;
        }
        setContentView(R.layout.activity_users);
        setTitle(R.string.menu_users);

        swipeRefresh = findViewById(R.id.users_swipe_refresh);
        recycler = findViewById(R.id.users_recycler);
        emptyView = findViewById(R.id.users_empty);
        paginationProgress = findViewById(R.id.users_pagination_progress);
        adapter = new UserAdapter(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        swipeRefresh.setOnRefreshListener(this::reload);
        findViewById(R.id.users_create).setOnClickListener(view -> showCreateDialog());
        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                if (dy <= 0 || isLoading || !hasMorePages) {
                    return;
                }
                RecyclerView.LayoutManager manager = recycler.getLayoutManager();
                if (manager instanceof LinearLayoutManager
                        && ((LinearLayoutManager) manager).findLastVisibleItemPosition()
                        >= adapter.getItemCount() - 5) {
                    loadPage(nextPage, false);
                }
            }
        });
        reload();
    }

    @Override
    protected void onDestroy() {
        if (pageCall != null) {
            pageCall.cancel();
            pageCall = null;
        }
        for (Call<?> call : activeCalls) {
            call.cancel();
        }
        activeCalls.clear();
        super.onDestroy();
    }

    @Override
    public void onEdit(UserDto user) {
        showEditDialog(user);
    }

    @Override
    public void onActiveChanged(UserDto user, boolean active) {
        UpdateUserRequest request = updateRequest(user, active, user.roles);
        if (request == null) {
            showError(getString(R.string.user_roles_missing));
            reload();
            return;
        }
        Call<UserDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi().updateUser(null, user.id, request);
        enqueue(call, new Callback<UserDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<UserDto> finished,
                    @NonNull Response<UserDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                }
                reload();
            }

            @Override
            public void onFailure(@NonNull Call<UserDto> finished, @NonNull Throwable error) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                    reload();
                }
            }
        });
    }

    @Override
    public void onResetPassword(UserDto user) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.user_reset_confirm, displayName(user)))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.user_reset_password, (dialog, which) ->
                        resetPassword(user))
                .show();
    }

    private void reload() {
        generation++;
        if (pageCall != null) {
            pageCall.cancel();
            pageCall = null;
        }
        isLoading = false;
        nextPage = 0;
        hasMorePages = false;
        loadPage(0, true);
    }

    private void loadPage(int page, boolean replace) {
        if (isLoading || !isUsable()) {
            return;
        }
        isLoading = true;
        int requestGeneration = generation;
        if (replace) {
            swipeRefresh.setRefreshing(true);
        } else {
            paginationProgress.setVisibility(View.VISIBLE);
        }
        Call<PageDto<UserDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getUsers(null, page, PAGE_SIZE);
        pageCall = call;
        call.enqueue(new Callback<PageDto<UserDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<PageDto<UserDto>> finished,
                    @NonNull Response<PageDto<UserDto>> response
            ) {
                if (pageCall == finished) {
                    pageCall = null;
                }
                if (requestGeneration != generation) {
                    return;
                }
                isLoading = false;
                swipeRefresh.setRefreshing(false);
                paginationProgress.setVisibility(View.GONE);
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                PageDto<UserDto> result = response.body();
                if (result == null) {
                    showError(getString(R.string.entity_empty_response));
                    return;
                }
                List<UserDto> users = result.content == null
                        ? Collections.emptyList()
                        : result.content;
                if (replace) {
                    adapter.replace(users);
                } else {
                    adapter.append(users);
                }
                nextPage = result.number + 1;
                hasMorePages = nextPage < result.totalPages;
                emptyView.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onFailure(
                    @NonNull Call<PageDto<UserDto>> finished,
                    @NonNull Throwable error
            ) {
                if (pageCall == finished) {
                    pageCall = null;
                }
                if (requestGeneration != generation) {
                    return;
                }
                isLoading = false;
                swipeRefresh.setRefreshing(false);
                paginationProgress.setVisibility(View.GONE);
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showCreateDialog() {
        LinearLayout form = createDialogContainer();
        EditText fullNameInput = createEditText(R.string.user_full_name, InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText usernameInput = createEditText(R.string.user_email, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                | InputType.TYPE_CLASS_TEXT);
        Spinner roleInput = createRoleSpinner(0);
        form.addView(fullNameInput);
        form.addView(usernameInput);
        form.addView(roleInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.user_create)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.user_create, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String fullName = fullNameInput.getText().toString().trim();
                    String username = usernameInput.getText().toString().trim();
                    if (!validateUserFields(fullNameInput, usernameInput, fullName, username)) {
                        return;
                    }
                    CreateUserRequest request = new CreateUserRequest();
                    request.fullName = fullName;
                    request.username = username;
                    request.role = ROLES[roleInput.getSelectedItemPosition()];
                    dialog.dismiss();
                    createUser(request);
                }));
        dialog.show();
    }

    private void showEditDialog(UserDto user) {
        LinearLayout form = createDialogContainer();
        EditText fullNameInput = createEditText(R.string.user_full_name,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        fullNameInput.setText(user.fullName);
        EditText usernameInput = createEditText(R.string.user_email,
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS | InputType.TYPE_CLASS_TEXT);
        usernameInput.setText(user.username);
        Spinner roleInput = createRoleSpinner(roleIndex(user.roles));
        Switch activeInput = new Switch(this);
        activeInput.setText(R.string.user_active);
        activeInput.setChecked(user.active);
        form.addView(fullNameInput);
        form.addView(usernameInput);
        form.addView(roleInput);
        form.addView(activeInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.user_edit)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.user_save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String fullName = fullNameInput.getText().toString().trim();
                    String username = usernameInput.getText().toString().trim();
                    if (!validateUserFields(fullNameInput, usernameInput, fullName, username)) {
                        return;
                    }
                    Set<String> roles = new HashSet<>();
                    roles.add(ROLES[roleInput.getSelectedItemPosition()]);
                    UpdateUserRequest request = updateRequest(user, activeInput.isChecked(), roles);
                    if (request == null) {
                        showError(getString(R.string.user_roles_missing));
                        return;
                    }
                    request.fullName = fullName;
                    request.username = username;
                    dialog.dismiss();
                    updateUser(user, request);
                }));
        dialog.show();
    }

    private void createUser(CreateUserRequest request) {
        Call<CreatedUserResponseDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi().createUser(null, request);
        enqueue(call, new Callback<CreatedUserResponseDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<CreatedUserResponseDto> finished,
                    @NonNull Response<CreatedUserResponseDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                CreatedUserResponseDto created = response.body();
                if (created == null) {
                    showError(getString(R.string.entity_empty_response));
                    return;
                }
                reload();
                showTemporaryPassword(created.temporaryPassword, true);
            }

            @Override
            public void onFailure(
                    @NonNull Call<CreatedUserResponseDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void updateUser(UserDto user, UpdateUserRequest request) {
        Call<UserDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi().updateUser(null, user.id, request);
        enqueue(call, new Callback<UserDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<UserDto> finished,
                    @NonNull Response<UserDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                }
                reload();
            }

            @Override
            public void onFailure(@NonNull Call<UserDto> finished, @NonNull Throwable error) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                    reload();
                }
            }
        });
    }

    private void resetPassword(UserDto user) {
        Call<ResetPasswordResponseDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi().resetUserPassword(null, user.id);
        enqueue(call, new Callback<ResetPasswordResponseDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<ResetPasswordResponseDto> finished,
                    @NonNull Response<ResetPasswordResponseDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                ResetPasswordResponseDto reset = response.body();
                if (reset == null || reset.temporaryPassword == null) {
                    showError(getString(R.string.user_reset_password_failed));
                    return;
                }
                reload();
                showTemporaryPassword(reset.temporaryPassword, false);
            }

            @Override
            public void onFailure(
                    @NonNull Call<ResetPasswordResponseDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showTemporaryPassword(@Nullable String temporaryPassword, boolean created) {
        if (temporaryPassword == null || temporaryPassword.isEmpty()) {
            showError(getString(R.string.user_reset_password_failed));
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(created ? R.string.user_created_title : R.string.user_password_reset_title)
                .setMessage(getString(R.string.user_temporary_password_value, temporaryPassword))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    @Nullable
    private UpdateUserRequest updateRequest(
            UserDto user,
            boolean active,
            @Nullable Set<String> roles
    ) {
        Set<String> safeRoles = roles == null ? user.roles : roles;
        if (safeRoles == null || safeRoles.isEmpty()) {
            return null;
        }
        UpdateUserRequest request = new UpdateUserRequest();
        request.username = user.username;
        request.fullName = user.fullName;
        request.active = active;
        request.roles = new HashSet<>(safeRoles);
        return request;
    }

    private boolean validateUserFields(
            EditText fullNameInput,
            EditText usernameInput,
            String fullName,
            String username
    ) {
        if (fullName.isEmpty() || fullName.length() > 150) {
            fullNameInput.setError(getString(R.string.user_full_name_invalid));
            return false;
        }
        if (username.length() > 100 || !Patterns.EMAIL_ADDRESS.matcher(username).matches()) {
            usernameInput.setError(getString(R.string.user_email_invalid));
            return false;
        }
        return true;
    }

    private LinearLayout createDialogContainer() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, 0);
        return layout;
    }

    private EditText createEditText(int hint, int inputType) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setSingleLine(true);
        return input;
    }

    private Spinner createRoleSpinner(int selection) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.user_role_labels,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(adapter);
        spinner.setSelection(selection);
        return spinner;
    }

    private int roleIndex(@Nullable Set<String> roles) {
        if (roles != null) {
            for (String role : roles) {
                for (int i = 0; i < ROLES.length; i++) {
                    if (ROLES[i].equals(role)) {
                        return i;
                    }
                }
            }
        }
        return 0;
    }

    private String displayName(UserDto user) {
        return user.fullName == null || user.fullName.trim().isEmpty()
                ? user.username
                : user.fullName;
    }

    private <T> void enqueue(Call<T> call, Callback<T> callback) {
        activeCalls.add(call);
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> finished, @NonNull Response<T> response) {
                activeCalls.remove(finished);
                callback.onResponse(finished, response);
            }

            @Override
            public void onFailure(@NonNull Call<T> finished, @NonNull Throwable error) {
                activeCalls.remove(finished);
                callback.onFailure(finished, error);
            }
        });
    }

    private boolean isUsable() {
        return !isFinishing() && !isDestroyed();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
