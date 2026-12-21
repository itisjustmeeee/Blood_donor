package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.BloodGroupDto;
import ru.mirea.project.android.model.BloodGroupRequest;
import ru.mirea.project.android.model.TagDto;
import ru.mirea.project.android.model.TagRequest;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.ui.adapter.DictionaryAdapter;
import ru.mirea.project.android.util.Validators;

public final class DictionaryFormActivity extends AppCompatActivity {
    private final List<Call<?>> calls = new ArrayList<>();
    private EditText codeInput;
    private EditText nameInput;
    private CheckBox enabledInput;
    private Button saveButton;
    private String type;
    private String id;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN")) {
            Toast.makeText(this, R.string.admin_access_denied, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_dictionary_form);
        codeInput = findViewById(R.id.dictionary_form_code);
        nameInput = findViewById(R.id.dictionary_form_name);
        enabledInput = findViewById(R.id.dictionary_form_enabled);
        saveButton = findViewById(R.id.dictionary_form_save);
        saveButton.setEnabled(false);

        type = getIntent().getStringExtra(DictionaryActivity.EXTRA_TYPE);
        id = getIntent().getStringExtra(DictionaryActivity.EXTRA_ID);
        if (!DictionaryActivity.TYPE_BLOOD_GROUP.equals(type)
                && !DictionaryActivity.TYPE_TAG.equals(type)) {
            Toast.makeText(this, R.string.dictionary_type_invalid, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        boolean isBloodGroup = isBloodGroup();
        codeInput.setVisibility(isBloodGroup ? View.VISIBLE : View.GONE);
        enabledInput.setVisibility(isBloodGroup ? View.VISIBLE : View.GONE);
        setTitle(id == null
                ? isBloodGroup ? R.string.dictionary_create_blood_group
                        : R.string.dictionary_create_tag
                : isBloodGroup ? R.string.dictionary_edit_blood_group
                        : R.string.dictionary_edit_tag);
        saveButton.setOnClickListener(view -> submit());
        if (id == null) {
            enabledInput.setChecked(true);
            saveButton.setEnabled(true);
        } else {
            loadExisting();
        }
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : calls) {
            call.cancel();
        }
        calls.clear();
        super.onDestroy();
    }

    private void loadExisting() {
        if (isBloodGroup()) {
            Call<List<BloodGroupDto>> call = ApiClient.getInstance(getApplicationContext())
                    .getApi().getBloodGroups(null);
            enqueue(call, new Callback<List<BloodGroupDto>>() {
                @Override
                public void onResponse(
                        @NonNull Call<List<BloodGroupDto>> call,
                        @NonNull Response<List<BloodGroupDto>> response
                ) {
                    if (!isUsable()) {
                        return;
                    }
                    if (!response.isSuccessful()) {
                        fail(NetworkErrorHandler.fromResponse(response).getMessage());
                        return;
                    }
                    BloodGroupDto group = findGroup(response.body());
                    if (group == null) {
                        fail(getString(R.string.dictionary_entry_missing));
                        return;
                    }
                    codeInput.setText(group.code);
                    nameInput.setText(group.name);
                    enabledInput.setChecked(group.enabled);
                    enableForm();
                }

                @Override
                public void onFailure(
                        @NonNull Call<List<BloodGroupDto>> call,
                        @NonNull Throwable error
                ) {
                    if (!call.isCanceled() && isUsable()) {
                        fail(NetworkErrorHandler.fromException(error).getMessage());
                    }
                }
            });
        } else {
            Call<TagDto> call = ApiClient.getInstance(getApplicationContext())
                    .getApi().getTag(null, id);
            enqueue(call, new Callback<TagDto>() {
                @Override
                public void onResponse(
                        @NonNull Call<TagDto> call,
                        @NonNull Response<TagDto> response
                ) {
                    if (!isUsable()) {
                        return;
                    }
                    if (!response.isSuccessful()) {
                        fail(NetworkErrorHandler.fromResponse(response).getMessage());
                        return;
                    }
                    TagDto tag = response.body();
                    if (tag == null) {
                        fail(getString(R.string.dictionary_entry_missing));
                        return;
                    }
                    nameInput.setText(tag.name);
                    enableForm();
                }

                @Override
                public void onFailure(@NonNull Call<TagDto> call, @NonNull Throwable error) {
                    if (!call.isCanceled() && isUsable()) {
                        fail(NetworkErrorHandler.fromException(error).getMessage());
                    }
                }
            });
        }
    }

    private void submit() {
        String name = nameInput.getText().toString().trim();
        String code = codeInput.getText().toString().trim();
        if (!Validators.isNonBlank(name)) {
            nameInput.setError(getString(R.string.dictionary_name_required));
            return;
        }
        if (isBloodGroup() && !Validators.isNonBlank(code)) {
            codeInput.setError(getString(R.string.dictionary_code_required));
            return;
        }
        if (!isBloodGroup() && name.length() > 50) {
            nameInput.setError(getString(R.string.dictionary_tag_too_long));
            return;
        }
        saveButton.setEnabled(false);
        if (isBloodGroup()) {
            BloodGroupRequest body = new BloodGroupRequest();
            body.code = code;
            body.name = name;
            body.enabled = enabledInput.isChecked();
            Call<BloodGroupDto> call = id == null
                    ? ApiClient.getInstance(getApplicationContext())
                            .getApi().createBloodGroup(null, body)
                    : ApiClient.getInstance(getApplicationContext())
                            .getApi().updateBloodGroup(null, id, body);
            enqueue(call, new Callback<BloodGroupDto>() {
                @Override
                public void onResponse(
                        @NonNull Call<BloodGroupDto> call,
                        @NonNull Response<BloodGroupDto> response
                ) {
                    handleSaveResponse(call, response);
                }

                @Override
                public void onFailure(
                        @NonNull Call<BloodGroupDto> call,
                        @NonNull Throwable error
                ) {
                    handleSaveFailure(call, error);
                }
            });
        } else {
            TagRequest body = new TagRequest();
            body.name = name;
            Call<TagDto> call = id == null
                    ? ApiClient.getInstance(getApplicationContext())
                            .getApi().createTag(null, body)
                    : ApiClient.getInstance(getApplicationContext())
                            .getApi().updateTag(null, id, body);
            enqueue(call, new Callback<TagDto>() {
                @Override
                public void onResponse(
                        @NonNull Call<TagDto> call,
                        @NonNull Response<TagDto> response
                ) {
                    handleSaveResponse(call, response);
                }

                @Override
                public void onFailure(
                        @NonNull Call<TagDto> call,
                        @NonNull Throwable error
                ) {
                    handleSaveFailure(call, error);
                }
            });
        }
    }

    private <T> void handleSaveResponse(Call<T> call, Response<T> response) {
        if (!isUsable()) {
            return;
        }
        if (!response.isSuccessful()) {
            saveButton.setEnabled(true);
            showError(NetworkErrorHandler.fromResponse(response).getMessage());
            return;
        }
        setResult(RESULT_OK);
        finish();
    }

    private void handleSaveFailure(Call<?> call, Throwable error) {
        if (!call.isCanceled() && isUsable()) {
            saveButton.setEnabled(true);
            showError(NetworkErrorHandler.fromException(error).getMessage());
        }
    }

    @Nullable
    private BloodGroupDto findGroup(@Nullable List<BloodGroupDto> groups) {
        if (groups == null) {
            return null;
        }
        for (BloodGroupDto group : groups) {
            if (group != null && id.equals(group.id)) {
                return group;
            }
        }
        return null;
    }

    private boolean isBloodGroup() {
        return DictionaryActivity.TYPE_BLOOD_GROUP.equals(type);
    }

    private void enableForm() {
        saveButton.setEnabled(true);
    }

    private void fail(String message) {
        showError(message);
        finish();
    }

    private <T> void enqueue(Call<T> call, Callback<T> callback) {
        calls.add(call);
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> finished, @NonNull Response<T> response) {
                calls.remove(finished);
                callback.onResponse(finished, response);
            }

            @Override
            public void onFailure(@NonNull Call<T> finished, @NonNull Throwable error) {
                calls.remove(finished);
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
