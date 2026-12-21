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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.BloodBatchDto;
import ru.mirea.project.android.model.DonationDto;
import ru.mirea.project.android.model.DonationRecordRequest;
import ru.mirea.project.android.model.DonationRequestDto;
import ru.mirea.project.android.model.MedicalExaminationDto;
import ru.mirea.project.android.model.PageDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.util.Validators;

public final class DonationsActivity extends AppCompatActivity {
    private final List<Call<?>> calls = new ArrayList<>();
    private final List<MedicalExaminationDto> examinations = new ArrayList<>();
    private final List<BloodBatchDto> batches = new ArrayList<>();
    private final List<DonationRequestDto> donationRequests = new ArrayList<>();
    private List<DonationDto> donations = new ArrayList<>();
    private LinearLayout records;
    private TextView empty;
    private ProgressBar progress;
    private Button createButton;
    private boolean isAdmin;
    private int loadedResponses;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager sessions = SessionManager.getInstance(getApplicationContext());
        if (!sessions.hasRole("DONOR") && !sessions.hasRole("EDITOR")
                && !sessions.hasRole("ADMIN")) {
            Toast.makeText(this, R.string.workflow_access_denied, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_donations);
        setTitle(R.string.donation_records_title);
        records = findViewById(R.id.donation_records);
        empty = findViewById(R.id.donation_empty);
        progress = findViewById(R.id.donation_progress);
        createButton = findViewById(R.id.donation_create_button);
        isAdmin = sessions.hasRole("ADMIN");
        createButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        createButton.setEnabled(false);
        createButton.setOnClickListener(view -> showCreateForm());
        progress.setVisibility(View.VISIBLE);

        if (isAdmin) {
            loadExaminations();
            loadBatches();
            loadDonationRequests();
        }
        loadDonations();
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : calls) {
            call.cancel();
        }
        calls.clear();
        super.onDestroy();
    }

    private void loadExaminations() {
        Call<List<MedicalExaminationDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getMedicalExaminations(null);
        enqueue(call, new Callback<List<MedicalExaminationDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<MedicalExaminationDto>> finished,
                    @NonNull Response<List<MedicalExaminationDto>> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    handleError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                examinations.clear();
                if (response.body() != null) {
                    examinations.addAll(response.body());
                }
                responseLoaded();
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<MedicalExaminationDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    handleError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadBatches() {
        Call<List<BloodBatchDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getBloodBatches(null);
        enqueue(call, new Callback<List<BloodBatchDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<BloodBatchDto>> finished,
                    @NonNull Response<List<BloodBatchDto>> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    handleError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                batches.clear();
                if (response.body() != null) {
                    batches.addAll(response.body());
                }
                responseLoaded();
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<BloodBatchDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    handleError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadDonationRequests() {
        Call<PageDto<DonationRequestDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getDonationRequests(
                        null, null, "confirmed", null, false,
                        null, null, null, null, null, 0, 100
                );
        enqueue(call, new Callback<PageDto<DonationRequestDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<PageDto<DonationRequestDto>> finished,
                    @NonNull Response<PageDto<DonationRequestDto>> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    handleError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                donationRequests.clear();
                if (response.body() != null && response.body().content != null) {
                    donationRequests.addAll(response.body().content);
                }
                responseLoaded();
            }

            @Override
            public void onFailure(
                    @NonNull Call<PageDto<DonationRequestDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    handleError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadDonations() {
        Call<List<DonationDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getDonations(null);
        enqueue(call, new Callback<List<DonationDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<DonationDto>> finished,
                    @NonNull Response<List<DonationDto>> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    handleError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                donations = response.body() == null
                        ? new ArrayList<>()
                        : response.body();
                renderRecords();
                if (!isAdmin) {
                    progress.setVisibility(View.GONE);
                } else {
                    responseLoaded();
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<DonationDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    handleError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showCreateForm() {
        Set<String> usedRequestIds = new HashSet<>();
        Set<String> usedExaminationIds = new HashSet<>();
        for (DonationDto donation : donations) {
            if (donation != null) {
                if (donation.donationRequestId != null) {
                    usedRequestIds.add(donation.donationRequestId);
                }
                if (donation.examinationId != null) {
                    usedExaminationIds.add(donation.examinationId);
                }
            }
        }

        List<DonationRequestDto> availableRequests = new ArrayList<>();
        List<String> requestLabels = new ArrayList<>();
        for (DonationRequestDto request : donationRequests) {
            if (request != null && request.id != null
                    && "confirmed".equals(request.status)
                    && !usedRequestIds.contains(request.id)) {
                availableRequests.add(request);
                requestLabels.add(request.externalCode + " · " + nullToEmpty(request.donorName));
            }
        }

        if (availableRequests.isEmpty()) {
            showError(getString(R.string.donation_record_no_options));
            return;
        }

        LinearLayout form = createForm();
        Spinner requestSpinner = addSpinner(form, requestLabels);
        List<MedicalExaminationDto> availableExaminations =
                matchingExaminations(availableRequests.get(0), usedExaminationIds);
        List<String> examinationLabels = examinationLabels(availableExaminations);
        Spinner examinationSpinner = addSpinner(form, examinationLabels);
        List<BloodBatchDto> selectedBatches =
                matchingBatches(availableRequests.get(0));
        Spinner batchSpinner = addSpinner(form, batchLabels(selectedBatches));
        EditText date = addField(form, R.string.donation_record_date,
                InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE);
        date.setText(availableRequests.get(0).donationDate);
        EditText volume = addField(form, R.string.donation_record_volume, InputType.TYPE_CLASS_NUMBER);
        volume.setText(String.valueOf(availableRequests.get(0).bloodVolumeGoal));
        EditText type = addField(form, R.string.donation_record_type, InputType.TYPE_CLASS_TEXT);
        EditText result = addField(form, R.string.donation_record_result, InputType.TYPE_CLASS_TEXT);
        requestSpinner.setOnItemSelectedListener(new SimpleItemSelectedListener(() -> {
            int position = requestSpinner.getSelectedItemPosition();
            if (position < 0 || position >= availableRequests.size()) {
                selectedBatches.clear();
                batchSpinner.setAdapter(adapterFor(new ArrayList<>()));
                examinationSpinner.setAdapter(adapterFor(new ArrayList<>()));
                return;
            }
            DonationRequestDto selected = availableRequests.get(position);
            List<MedicalExaminationDto> matched =
                    matchingExaminations(selected, usedExaminationIds);
            examinationSpinner.setAdapter(adapterFor(examinationLabels(matched)));
            selectedBatches.clear();
            selectedBatches.addAll(matchingBatches(selected));
            batchSpinner.setAdapter(adapterFor(batchLabels(selectedBatches)));
            date.setText(selected.donationDate);
            volume.setText(String.valueOf(selected.bloodVolumeGoal));
        }));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.donation_record_create)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.user_save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    int requestPosition = requestSpinner.getSelectedItemPosition();
                    DonationRequestDto selectedRequest = availableRequests.get(requestPosition);
                    List<MedicalExaminationDto> matched =
                            matchingExaminations(selectedRequest, usedExaminationIds);
                    int examPosition = examinationSpinner.getSelectedItemPosition();
                    String donationDate = date.getText().toString().trim();
                    Integer bloodVolume = parseInteger(volume.getText().toString().trim());
                    String donationType = type.getText().toString().trim();
                    String donationResult = result.getText().toString().trim();
                    int batchPosition = batchSpinner.getSelectedItemPosition();
                    if (matched.isEmpty() || examPosition < 0
                            || batchPosition < 0 || batchPosition >= selectedBatches.size()
                            || !Validators.isValidIsoDate(donationDate)
                            || bloodVolume == null || !Validators.isInRange(bloodVolume, 1, 450)
                            || !Validators.isNonBlank(donationType)
                            || !Validators.isNonBlank(donationResult)) {
                        showError(getString(R.string.donation_record_required_fields));
                        return;
                    }
                    DonationRecordRequest request = new DonationRecordRequest();
                    request.donationRequestId = selectedRequest.id;
                    request.examinationId = matched.get(examPosition).id;
                    request.batchId = selectedBatches.get(batchPosition).id;
                    request.donationDate = donationDate;
                    request.bloodVolume = bloodVolume;
                    request.donationType = donationType;
                    request.result = donationResult;
                    dialog.dismiss();
                    createDonation(request);
                }));
        dialog.show();
    }

    private void createDonation(DonationRecordRequest request) {
        progress.setVisibility(View.VISIBLE);
        Call<DonationDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi().createDonationRecord(null, request);
        enqueue(call, new Callback<DonationDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<DonationDto> finished,
                    @NonNull Response<DonationDto> response
            ) {
                if (!usable()) {
                    return;
                }
                progress.setVisibility(View.GONE);
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                Toast.makeText(DonationsActivity.this,
                        R.string.donation_record_created, Toast.LENGTH_SHORT).show();
                loadDonations();
            }

            @Override
            public void onFailure(
                    @NonNull Call<DonationDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    progress.setVisibility(View.GONE);
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private List<MedicalExaminationDto> matchingExaminations(
            DonationRequestDto request,
            Set<String> usedExaminationIds
    ) {
        List<MedicalExaminationDto> result = new ArrayList<>();
        for (MedicalExaminationDto examination : examinations) {
            if (examination != null
                    && "accepted".equalsIgnoreCase(examination.admissionStatus)
                    && examination.id != null
                    && !usedExaminationIds.contains(examination.id)
                    && request.donorId != null
                    && request.donorId.equals(examination.donorId)) {
                result.add(examination);
            }
        }
        return result;
    }

    private List<String> examinationLabels(List<MedicalExaminationDto> rows) {
        List<String> labels = new ArrayList<>();
        for (MedicalExaminationDto examination : rows) {
            labels.add(nullToEmpty(examination.donorName) + " · "
                    + nullToEmpty(examination.examinationDate) + " · "
                    + nullToEmpty(examination.admissionStatus));
        }
        return labels;
    }

    private List<BloodBatchDto> matchingBatches(DonationRequestDto request) {
        List<BloodBatchDto> result = new ArrayList<>();
        if (request.donorBloodGroup == null) {
            return result;
        }
        for (BloodBatchDto batch : batches) {
            String groupCode = batch == null ? null : bloodGroupCode(batch);
            if (batch != null && batch.active && batch.id != null
                    && request.donorBloodGroup.equalsIgnoreCase(nullToEmpty(groupCode))) {
                result.add(batch);
            }
        }
        return result;
    }

    private List<String> batchLabels(List<BloodBatchDto> rows) {
        List<String> labels = new ArrayList<>();
        for (BloodBatchDto batch : rows) {
            labels.add(nullToEmpty(batch.batchNumber) + " · "
                    + batch.totalVolume + " мл");
        }
        return labels;
    }

    private String bloodGroupCode(BloodBatchDto batch) {
        JsonObject group = batch.bloodGroup;
        return group != null && group.has("code") && !group.get("code").isJsonNull()
                ? group.get("code").getAsString()
                : null;
    }

    private void renderRecords() {
        records.removeAllViews();
        for (DonationDto donation : donations) {
            if (donation == null || !donation.active) {
                continue;
            }
            StringBuilder description = new StringBuilder(nullToEmpty(donation.donorName));
            append(description, "Дата", donation.donationDate);
            append(description, "Заявка", donation.donationRequestId);
            append(description, "Объём", donation.bloodVolume + " мл");
            append(description, "Тип", donation.donationType);
            append(description, "Результат", donation.result);
            append(description, "Партия", donation.batchNumber);
            addRecordText(records, description.toString());
        }
        empty.setVisibility(records.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private LinearLayout createForm() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        form.setPadding(padding, padding, padding, 0);
        return form;
    }

    private Spinner addSpinner(LinearLayout parent, List<String> options) {
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(adapterFor(options));
        parent.addView(spinner);
        return spinner;
    }

    private ArrayAdapter<String> adapterFor(List<String> options) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private EditText addField(LinearLayout parent, int hint, int inputType) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(inputType);
        field.setSingleLine(true);
        parent.addView(field);
        return field;
    }

    private Integer parseInteger(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void append(StringBuilder builder, String label, @Nullable String value) {
        if (value != null && !value.trim().isEmpty()) {
            builder.append("\n").append(label).append(": ").append(value);
        }
    }

    private void addRecordText(LinearLayout parent, String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16);
        int padding = dp(12);
        view.setPadding(padding, padding, padding, padding);
        parent.addView(view);
    }

    private void responseLoaded() {
        loadedResponses++;
        if (loadedResponses == 4) {
            progress.setVisibility(View.GONE);
            createButton.setEnabled(true);
        }
    }

    private void handleError(String message) {
        progress.setVisibility(View.GONE);
        createButton.setEnabled(false);
        showError(message);
    }

    private String nullToEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private boolean usable() {
        return !isFinishing() && !isDestroyed();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
}
