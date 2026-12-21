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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.MedicalExaminationAppointmentRequestDto;
import ru.mirea.project.android.model.MedicalExaminationDto;
import ru.mirea.project.android.model.MedicalExaminationRecordRequest;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.util.Validators;

public final class MedicalExaminationsActivity extends AppCompatActivity {
    private final List<Call<?>> calls = new ArrayList<>();
    private final List<MedicalExaminationAppointmentRequestDto> appointmentRequests =
            new ArrayList<>();
    private List<MedicalExaminationDto> examinations = new ArrayList<>();
    private LinearLayout records;
    private TextView empty;
    private ProgressBar progress;
    private Button createButton;
    private boolean isAdmin;
    private boolean appointmentsLoaded;
    private boolean examinationsLoaded;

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

        setContentView(R.layout.activity_medical_examinations);
        setTitle(R.string.medical_exam_title);
        records = findViewById(R.id.medical_exam_records);
        empty = findViewById(R.id.medical_exam_empty);
        progress = findViewById(R.id.medical_exam_progress);
        createButton = findViewById(R.id.medical_exam_create_button);
        isAdmin = sessions.hasRole("ADMIN");
        createButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        createButton.setEnabled(false);
        createButton.setOnClickListener(view -> showCreateForm());
        progress.setVisibility(View.VISIBLE);
        loadAppointments();
        loadExaminations();
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : calls) {
            call.cancel();
        }
        calls.clear();
        super.onDestroy();
    }

    private void loadAppointments() {
        Call<List<MedicalExaminationAppointmentRequestDto>> call =
                ApiClient.getInstance(getApplicationContext()).getApi()
                        .getMedicalExaminationRequests(null);
        enqueue(call, new Callback<List<MedicalExaminationAppointmentRequestDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<MedicalExaminationAppointmentRequestDto>> finished,
                    @NonNull Response<List<MedicalExaminationAppointmentRequestDto>> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                appointmentRequests.clear();
                if (response.body() != null) {
                    appointmentRequests.addAll(response.body());
                }
                appointmentsLoaded = true;
                updateLoadedState();
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<MedicalExaminationAppointmentRequestDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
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
                progress.setVisibility(View.GONE);
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                examinations = response.body() == null
                        ? new ArrayList<>()
                        : response.body();
                examinationsLoaded = true;
                renderRecords();
                updateLoadedState();
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<MedicalExaminationDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    progress.setVisibility(View.GONE);
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showCreateForm() {
        if (!appointmentsLoaded || !examinationsLoaded) {
            return;
        }
        Set<String> recordedAppointmentIds = new HashSet<>();
        for (MedicalExaminationDto examination : examinations) {
            if (examination != null && examination.appointmentRequestId != null) {
                recordedAppointmentIds.add(examination.appointmentRequestId);
            }
        }
        List<MedicalExaminationAppointmentRequestDto> approved = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (MedicalExaminationAppointmentRequestDto request : appointmentRequests) {
            if (request != null && "approved".equals(request.status)
                    && request.id != null && !recordedAppointmentIds.contains(request.id)) {
                approved.add(request);
                labels.add(nullToEmpty(request.donorName) + " · "
                        + nullToEmpty(request.requestedDate));
            }
        }
        if (approved.isEmpty()) {
            showError(getString(R.string.medical_exam_no_requests));
            return;
        }

        LinearLayout form = createForm();
        Spinner appointmentSpinner = addSpinner(form, labels);
        EditText date = addField(form, R.string.exam_record_date,
                InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE);
        date.setText(approved.get(0).requestedDate);
        EditText hemoglobin = addField(form, R.string.exam_record_hemoglobin,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText pressure = addField(form, R.string.exam_record_pressure, InputType.TYPE_CLASS_TEXT);
        EditText conclusion = addField(form, R.string.exam_record_conclusion, InputType.TYPE_CLASS_TEXT);
        EditText result = addField(form, R.string.exam_record_status, InputType.TYPE_CLASS_TEXT);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.medical_exam_title)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.user_save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String examDate = date.getText().toString().trim();
                    String admissionStatus = result.getText().toString().trim().toLowerCase();
                    if (!Validators.isValidIsoDate(examDate)
                            || !("accepted".equals(admissionStatus)
                            || "rejected".equals(admissionStatus))) {
                        result.setError(getString(R.string.exam_record_status));
                        return;
                    }
                    String hbText = hemoglobin.getText().toString().trim();
                    if (!hbText.isEmpty()) {
                        try {
                            if (new java.math.BigDecimal(hbText).signum() <= 0) {
                                throw new NumberFormatException();
                            }
                        } catch (NumberFormatException exception) {
                            hemoglobin.setError(getString(R.string.form_required_invalid));
                            return;
                        }
                    }
                    MedicalExaminationRecordRequest request =
                            new MedicalExaminationRecordRequest();
                    request.appointmentRequestId =
                            approved.get(appointmentSpinner.getSelectedItemPosition()).id;
                    request.examinationDate = examDate;
                    request.hemoglobin = hbText.isEmpty() ? null : hbText;
                    request.bloodPressure = nullableText(pressure);
                    request.conclusion = nullableText(conclusion);
                    request.admissionStatus = admissionStatus;
                    dialog.dismiss();
                    createExamination(request);
                }));
        dialog.show();
    }

    private void createExamination(MedicalExaminationRecordRequest request) {
        progress.setVisibility(View.VISIBLE);
        Call<MedicalExaminationDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi().createMedicalExamination(null, request);
        enqueue(call, new Callback<MedicalExaminationDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<MedicalExaminationDto> finished,
                    @NonNull Response<MedicalExaminationDto> response
            ) {
                if (!usable()) {
                    return;
                }
                progress.setVisibility(View.GONE);
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                Toast.makeText(MedicalExaminationsActivity.this,
                        R.string.exam_record_created, Toast.LENGTH_SHORT).show();
                loadExaminations();
            }

            @Override
            public void onFailure(
                    @NonNull Call<MedicalExaminationDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    progress.setVisibility(View.GONE);
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void renderRecords() {
        records.removeAllViews();
        for (MedicalExaminationDto examination : examinations) {
            if (examination == null) {
                continue;
            }
            StringBuilder description = new StringBuilder(nullToEmpty(examination.donorName));
            append(description, "Дата", examination.examinationDate);
            append(description, "Врач", examination.doctorName);
            append(description, "Заявка на донацию", examination.requestCode);
            append(description, "Гемоглобин", examination.hemoglobin);
            append(description, "Давление", examination.bloodPressure);
            append(description, "Заключение", examination.conclusion);
            append(description, "Допуск", examination.admissionStatus);
            addRecordText(records, description.toString());
        }
        empty.setVisibility(examinations.isEmpty() ? View.VISIBLE : View.GONE);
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
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        parent.addView(spinner);
        return spinner;
    }

    private EditText addField(LinearLayout parent, int hint, int inputType) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(inputType);
        field.setSingleLine(true);
        parent.addView(field);
        return field;
    }

    private String nullableText(EditText field) {
        String value = field.getText().toString().trim();
        return value.isEmpty() ? null : value;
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

    private void updateLoadedState() {
        if (appointmentsLoaded && examinationsLoaded) {
            progress.setVisibility(View.GONE);
            createButton.setEnabled(isAdmin);
        }
    }

    private String nullToEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private boolean usable() {
        return !isFinishing() && !isDestroyed();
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
