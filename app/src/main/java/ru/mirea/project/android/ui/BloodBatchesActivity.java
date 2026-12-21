package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.BloodBatchDto;
import ru.mirea.project.android.model.BloodBatchRequest;
import ru.mirea.project.android.model.BloodGroupDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.util.Validators;

public final class BloodBatchesActivity extends AppCompatActivity {
    private final List<Call<?>> calls = new ArrayList<>();
    private final List<BloodGroupDto> groups = new ArrayList<>();
    private List<BloodBatchDto> batches = new ArrayList<>();
    private LinearLayout records;
    private TextView empty;
    private ProgressBar progress;
    private Button createButton;
    private int responsesLoaded;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN")) {
            Toast.makeText(this, R.string.blood_batch_access_denied, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_blood_batches);
        setTitle(R.string.blood_batches_title);
        records = findViewById(R.id.blood_batch_records);
        empty = findViewById(R.id.blood_batch_empty);
        progress = findViewById(R.id.blood_batch_progress);
        createButton = findViewById(R.id.blood_batch_create_button);
        createButton.setEnabled(false);
        createButton.setOnClickListener(view -> showCreateForm());
        progress.setVisibility(View.VISIBLE);
        loadGroups();
        loadBatches();
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : calls) {
            call.cancel();
        }
        calls.clear();
        super.onDestroy();
    }

    private void loadGroups() {
        Call<List<BloodGroupDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getBloodGroups(null);
        calls.add(call);
        call.enqueue(new Callback<List<BloodGroupDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<BloodGroupDto>> finished,
                    @NonNull Response<List<BloodGroupDto>> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                groups.clear();
                if (response.body() != null) {
                    for (BloodGroupDto group : response.body()) {
                        if (group != null && group.enabled
                                && group.id != null && group.code != null) {
                            groups.add(group);
                        }
                    }
                }
                responseLoaded();
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<BloodGroupDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadBatches() {
        Call<List<BloodBatchDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getBloodBatches(null);
        calls.add(call);
        call.enqueue(new Callback<List<BloodBatchDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<BloodBatchDto>> finished,
                    @NonNull Response<List<BloodBatchDto>> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                batches = response.body() == null ? new ArrayList<>() : response.body();
                renderBatches();
                responseLoaded();
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<BloodBatchDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showCreateForm() {
        if (groups.isEmpty()) {
            showError(getString(R.string.blood_batch_no_groups));
            return;
        }
        LinearLayout form = createForm();
        EditText number = addField(form, R.string.blood_batch_number, InputType.TYPE_CLASS_TEXT);
        List<String> groupLabels = new ArrayList<>();
        for (BloodGroupDto group : groups) {
            groupLabels.add(group.code + " · " + group.name);
        }
        Spinner groupSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, groupLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        groupSpinner.setAdapter(adapter);
        form.addView(groupSpinner);
        EditText preparationDate = addField(
                form, R.string.blood_batch_preparation_date, InputType.TYPE_CLASS_DATETIME);
        preparationDate.setText(LocalDate.now().toString());
        EditText expirationDate = addField(
                form, R.string.blood_batch_expiration_date, InputType.TYPE_CLASS_DATETIME);
        EditText volume = addField(form, R.string.blood_batch_volume, InputType.TYPE_CLASS_NUMBER);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.blood_batch_create)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.user_save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String batchNumber = number.getText().toString().trim();
                    String prepared = preparationDate.getText().toString().trim();
                    String expires = expirationDate.getText().toString().trim();
                    Integer totalVolume = parseInteger(volume.getText().toString().trim());
                    if (!Validators.isNonBlank(batchNumber) || batchNumber.length() > 255
                            || groupSpinner.getSelectedItemPosition() < 0
                            || !Validators.isValidIsoDate(prepared)
                            || !Validators.isValidIsoDate(expires)
                            || expires.compareTo(prepared) <= 0
                            || totalVolume == null || totalVolume <= 0) {
                        showError(getString(R.string.blood_batch_invalid));
                        return;
                    }
                    BloodBatchRequest request = new BloodBatchRequest();
                    request.batchNumber = batchNumber;
                    request.bloodGroupId =
                            groups.get(groupSpinner.getSelectedItemPosition()).id;
                    request.preparationDate = prepared;
                    request.expirationDate = expires;
                    request.totalVolume = totalVolume;
                    request.status = "available";
                    request.active = true;
                    dialog.dismiss();
                    createBatch(request);
                }));
        dialog.show();
    }

    private void createBatch(BloodBatchRequest request) {
        progress.setVisibility(View.VISIBLE);
        Call<BloodBatchDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi().createBloodBatch(null, request);
        calls.add(call);
        call.enqueue(new Callback<BloodBatchDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<BloodBatchDto> finished,
                    @NonNull Response<BloodBatchDto> response
            ) {
                if (!usable()) {
                    return;
                }
                progress.setVisibility(View.GONE);
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                Toast.makeText(BloodBatchesActivity.this,
                        R.string.blood_batch_created, Toast.LENGTH_SHORT).show();
                loadBatches();
            }

            @Override
            public void onFailure(
                    @NonNull Call<BloodBatchDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    progress.setVisibility(View.GONE);
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void renderBatches() {
        records.removeAllViews();
        for (BloodBatchDto batch : batches) {
            if (batch == null) {
                continue;
            }
            TextView item = new TextView(this);
            String groupCode = bloodGroupCode(batch);
            item.setText(batch.batchNumber + " · " + nullToEmpty(groupCode)
                    + "\nОбъём: " + batch.totalVolume + " мл"
                    + "\nСрок: " + nullToEmpty(batch.expirationDate)
                    + "\nСтатус: " + (batch.active ? "активна" : "неактивна"));
            int padding = dp(12);
            item.setPadding(padding, padding, padding, padding);
            records.addView(item);
        }
        empty.setVisibility(records.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private String bloodGroupCode(BloodBatchDto batch) {
        JsonObject group = batch.bloodGroup;
        return group != null && group.has("code") && !group.get("code").isJsonNull()
                ? group.get("code").getAsString()
                : null;
    }

    private LinearLayout createForm() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        form.setPadding(padding, padding, padding, 0);
        return form;
    }

    private EditText addField(LinearLayout parent, int hint, int inputType) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(inputType);
        field.setSingleLine(true);
        parent.addView(field);
        return field;
    }

    private void responseLoaded() {
        responsesLoaded++;
        if (responsesLoaded >= 2) {
            progress.setVisibility(View.GONE);
            createButton.setEnabled(true);
        }
    }

    private Integer parseInteger(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String nullToEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showError(String message) {
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private boolean usable() {
        return !isFinishing() && !isDestroyed();
    }
}
