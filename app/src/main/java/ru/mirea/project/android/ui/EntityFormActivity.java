package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.DonationRequestDto;
import ru.mirea.project.android.model.DonationRequestRequest;
import ru.mirea.project.android.model.DonorDto;
import ru.mirea.project.android.model.MedicalExaminationDto;
import ru.mirea.project.android.model.TagDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.util.Validators;

public final class EntityFormActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "donation_request_id";
    private static final String[] STATUSES = {"created", "confirmed", "completed", "cancelled"};

    private final List<Call<?>> calls = new ArrayList<>();
    private final List<DonorDto> donors = new ArrayList<>();
    private EditText externalCodeInput;
    private EditText dateInput;
    private EditText volumeInput;
    private EditText priorityInput;
    private EditText tagsInput;
    private EditText descriptionInput;
    private Spinner donorSpinner;
    private Spinner statusSpinner;
    private CheckBox urgentCheckBox;
    private Button saveButton;
    private String entityId;
    private DonationRequestDto loadedRequest;
    private boolean donorsLoaded;
    private boolean requestLoaded;
    private boolean donorSelfService;
    private boolean examinationCheckComplete;
    private boolean hasAcceptedExamination;
    private DonorDto currentDonor;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        entityId = getIntent().getStringExtra(EXTRA_ID);
        if (!hasEditingPermission(entityId)) {
            Toast.makeText(this, R.string.entity_edit_denied, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        donorSelfService = SessionManager.getInstance(getApplicationContext())
                .hasRole("DONOR");
        setContentView(R.layout.activity_entity_form);
        bindViews();
        setupStatusSpinner();
        setTitle(entityId == null ? R.string.entity_create : R.string.entity_edit);
        if (donorSelfService) {
            externalCodeInput.setVisibility(View.GONE);
            externalCodeInput.setText("REQ-" + java.util.UUID.randomUUID());
            dateInput.setText(java.time.LocalDate.now().toString());
            donorSpinner.setVisibility(View.GONE);
            findViewById(R.id.form_donor_label).setVisibility(View.GONE);
            statusSpinner.setVisibility(View.GONE);
            findViewById(R.id.form_status_label).setVisibility(View.GONE);
            findViewById(R.id.form_urgent).setVisibility(View.GONE);
            priorityInput.setVisibility(View.GONE);
            tagsInput.setVisibility(View.GONE);
        }
        saveButton.setOnClickListener(view -> submitForm());
        if (donorSelfService) {
            loadCurrentDonor();
        } else {
            loadDonors();
        }
        loadTags();
        if (entityId != null) {
            loadRequest();
        } else {
            requestLoaded = true;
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

    private void bindViews() {
        externalCodeInput = findViewById(R.id.form_external_code);
        dateInput = findViewById(R.id.form_donation_date);
        volumeInput = findViewById(R.id.form_blood_volume);
        priorityInput = findViewById(R.id.form_priority_score);
        tagsInput = findViewById(R.id.form_tags);
        descriptionInput = findViewById(R.id.form_description);
        donorSpinner = findViewById(R.id.form_donor);
        statusSpinner = findViewById(R.id.form_status);
        urgentCheckBox = findViewById(R.id.form_urgent);
        saveButton = findViewById(R.id.form_save);
        saveButton.setEnabled(false);
    }

    private void setupStatusSpinner() {
        ArrayAdapter<CharSequence> statuses = ArrayAdapter.createFromResource(
                this,
                R.array.entity_form_status_labels,
                android.R.layout.simple_spinner_item
        );
        statuses.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusSpinner.setAdapter(statuses);
    }

    private boolean hasEditingPermission(@Nullable String id) {
        SessionManager sessions = SessionManager.getInstance(getApplicationContext());
        if (sessions.hasRole("ADMIN")) {
            return false;
        }
        if (sessions.hasRole("EDITOR")) {
            return true;
        }
        return id == null && sessions.hasRole("DONOR");
    }

    private void loadDonors() {
        Call<List<DonorDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getDonors(null);
        enqueue(call, new Callback<List<DonorDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<DonorDto>> call,
                    @NonNull Response<List<DonorDto>> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                donors.clear();
                if (response.body() != null) {
                    for (DonorDto donor : response.body()) {
                        if (donor != null && donor.active) {
                            donors.add(donor);
                        }
                    }
                }
                if (donors.isEmpty()) {
                    showError(getString(R.string.form_no_donors));
                }
                List<String> labels = new ArrayList<>();
                for (DonorDto donor : donors) {
                    String label = donor.fullName == null
                            ? getString(R.string.form_unknown_donor)
                            : donor.fullName;
                    if (donor.bloodGroupCode != null) {
                        label += " · " + donor.bloodGroupCode;
                    }
                    labels.add(label);
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        EntityFormActivity.this,
                        android.R.layout.simple_spinner_item,
                        labels
                );
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                donorSpinner.setAdapter(adapter);
                donorsLoaded = true;
                applyLoadedRequest();
                updateSaveButton();
            }

            @Override
            public void onFailure(@NonNull Call<List<DonorDto>> call, @NonNull Throwable error) {
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadCurrentDonor() {
        Call<DonorDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getCurrentDonor(null);
        enqueue(call, new Callback<DonorDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<DonorDto> finished,
                    @NonNull Response<DonorDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    showError(response.isSuccessful()
                            ? getString(R.string.user_load_failed)
                            : NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                currentDonor = response.body();
                if (!currentDonor.active || currentDonor.id == null) {
                    showError(getString(R.string.form_no_donors));
                    return;
                }
                donors.clear();
                donors.add(currentDonor);
                donorsLoaded = true;
                requestLoaded = true;
                checkAcceptedExamination();
                updateSaveButton();
            }

            @Override
            public void onFailure(@NonNull Call<DonorDto> finished, @NonNull Throwable error) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadTags() {
        Call<List<TagDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getTags(null);
        enqueue(call, new Callback<List<TagDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<TagDto>> call,
                    @NonNull Response<List<TagDto>> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                if (response.body() != null && tagsInput.length() == 0) {
                    List<String> names = new ArrayList<>();
                    for (TagDto tag : response.body()) {
                        if (tag != null && tag.name != null) {
                            names.add(tag.name);
                        }
                    }
                    tagsInput.setHint(names.isEmpty()
                            ? getString(R.string.form_tags_hint)
                            : getString(R.string.form_tags_available, String.join(", ", names)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<TagDto>> call, @NonNull Throwable error) {
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadRequest() {
        Call<DonationRequestDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getDonationRequest(null, entityId);
        enqueue(call, new Callback<DonationRequestDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<DonationRequestDto> call,
                    @NonNull Response<DonationRequestDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    finish();
                    return;
                }
                loadedRequest = response.body();
                if (loadedRequest == null) {
                    showError(getString(R.string.entity_empty_response));
                    finish();
                    return;
                }
                requestLoaded = true;
                applyLoadedRequest();
                updateSaveButton();
            }

            @Override
            public void onFailure(
                    @NonNull Call<DonationRequestDto> call,
                    @NonNull Throwable error
            ) {
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                    finish();
                }
            }
        });
    }

    private void applyLoadedRequest() {
        if (loadedRequest == null || !requestLoaded || donorSelfService) {
            return;
        }
        externalCodeInput.setText(loadedRequest.externalCode);
        dateInput.setText(loadedRequest.donationDate);
        volumeInput.setText(String.valueOf(loadedRequest.bloodVolumeGoal));
        priorityInput.setText(String.valueOf(loadedRequest.priorityScore));
        urgentCheckBox.setChecked(loadedRequest.urgent);
        descriptionInput.setText(loadedRequest.description);
        tagsInput.setText(loadedRequest.tags == null
                ? ""
                : String.join(", ", loadedRequest.tags));
        for (int i = 0; i < STATUSES.length; i++) {
            if (STATUSES[i].equals(loadedRequest.status)) {
                statusSpinner.setSelection(i);
                break;
            }
        }
        if (donorsLoaded) {
            for (int i = 0; i < donors.size(); i++) {
                if (donors.get(i).id != null
                        && donors.get(i).id.equals(loadedRequest.donorId)) {
                    donorSpinner.setSelection(i);
                    break;
                }
            }
        }
    }

    private void updateSaveButton() {
        saveButton.setEnabled(donorsLoaded && requestLoaded && !donors.isEmpty()
                && (!donorSelfService
                || examinationCheckComplete && hasAcceptedExamination));
    }

    private void checkAcceptedExamination() {
        Call<List<MedicalExaminationDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getMedicalExaminations(null);
        enqueue(call, new Callback<List<MedicalExaminationDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<MedicalExaminationDto>> finished,
                    @NonNull Response<List<MedicalExaminationDto>> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                List<MedicalExaminationDto> examinations = response.body();
                hasAcceptedExamination = examinations != null && examinations.stream()
                        .anyMatch(examination -> examination != null
                                && currentDonor.id.equals(examination.donorId)
                                && "accepted".equalsIgnoreCase(examination.admissionStatus));
                examinationCheckComplete = true;
                if (!hasAcceptedExamination) {
                    showError(getString(R.string.form_exam_required));
                }
                updateSaveButton();
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<MedicalExaminationDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void submitForm() {
        if (donorSelfService && (!examinationCheckComplete || !hasAcceptedExamination)) {
            showError(getString(R.string.form_exam_required));
            return;
        }
        String externalCode = externalCodeInput.getText().toString().trim();
        String donationDate = dateInput.getText().toString().trim();
        String volumeText = volumeInput.getText().toString().trim();
        String priorityText = priorityInput.getText().toString().trim();
        if (!Validators.isNonBlank(externalCode)
                || !Validators.isValidIsoDate(donationDate)
                || (!donorSelfService && donorSpinner.getSelectedItemPosition() < 0)
                || (!donorSelfService && statusSpinner.getSelectedItemPosition() < 0)) {
            showError(getString(R.string.form_required_invalid));
            return;
        }
        if (externalCode.length() > 50) {
            showError(getString(R.string.form_code_too_long));
            return;
        }

        Integer volume = parseInteger(volumeText);
        Integer priorityScore = donorSelfService ? 0 : parseInteger(priorityText);
        if (volume == null || !Validators.isInRange(volume, 1, 450)) {
            showError(getString(R.string.form_volume_invalid));
            return;
        }
        if (priorityScore == null || !Validators.isInRange(priorityScore, 0, 100)) {
            showError(getString(R.string.form_priority_invalid));
            return;
        }
        String description = descriptionInput.getText().toString().trim();
        if (description.length() > 500) {
            showError(getString(R.string.form_description_too_long));
            return;
        }

        Set<String> tags = parseTags(tagsInput.getText().toString());
        if (tags.size() > 20) {
            showError(getString(R.string.form_too_many_tags));
            return;
        }
        for (String tag : tags) {
            if (tag.length() > 50) {
                showError(getString(R.string.form_tag_too_long));
                return;
            }
        }

        DonorDto donor = donorSelfService
                ? currentDonor
                : donors.get(donorSpinner.getSelectedItemPosition());
        if (donor == null) {
            showError(getString(R.string.form_no_donors));
            return;
        }
        DonationRequestRequest request = new DonationRequestRequest();
        request.externalCode = externalCode;
        request.donorId = donor.id;
        request.donationDate = donationDate;
        request.status = donorSelfService
                ? "created"
                : STATUSES[statusSpinner.getSelectedItemPosition()];
        request.urgent = !donorSelfService && urgentCheckBox.isChecked();
        request.priorityScore = priorityScore;
        request.bloodVolumeGoal = volume;
        request.description = description.isEmpty() ? null : description;
        request.tags = donorSelfService ? java.util.Collections.emptySet() : tags;
        request.version = loadedRequest == null ? null : loadedRequest.version;

        Call<DonationRequestDto> call = entityId == null
                ? ApiClient.getInstance(getApplicationContext())
                        .getApi().createDonationRequest(null, request)
                : ApiClient.getInstance(getApplicationContext())
                        .getApi().updateDonationRequest(null, entityId, request);
        saveButton.setEnabled(false);
        enqueue(call, new Callback<DonationRequestDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<DonationRequestDto> call,
                    @NonNull Response<DonationRequestDto> response
            ) {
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

            @Override
            public void onFailure(
                    @NonNull Call<DonationRequestDto> call,
                    @NonNull Throwable error
            ) {
                if (!call.isCanceled() && isUsable()) {
                    saveButton.setEnabled(true);
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private Set<String> parseTags(String input) {
        Set<String> result = new LinkedHashSet<>();
        for (String raw : input.split(",")) {
            String value = raw.trim();
            if (!value.isEmpty()) {
                result.add(value);
            }
        }
        return result;
    }

    @Nullable
    private Integer parseInteger(String value) {
        try {
            return value.isEmpty() ? null : Integer.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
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
