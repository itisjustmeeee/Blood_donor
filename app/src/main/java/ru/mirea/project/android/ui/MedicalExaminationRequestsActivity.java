package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.MedicalExaminationAppointmentCreateRequest;
import ru.mirea.project.android.model.MedicalExaminationAppointmentRequestDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.util.Validators;

public final class MedicalExaminationRequestsActivity extends AppCompatActivity {
    private final List<Call<?>> calls = new ArrayList<>();
    private LinearLayout records;
    private TextView empty;
    private ProgressBar progress;
    private Button createButton;
    private boolean isAdmin;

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

        setContentView(R.layout.activity_medical_examination_requests);
        setTitle(R.string.exam_request_title);
        records = findViewById(R.id.exam_request_records);
        empty = findViewById(R.id.exam_request_empty);
        progress = findViewById(R.id.exam_request_progress);
        createButton = findViewById(R.id.exam_request_create_button);
        isAdmin = sessions.hasRole("ADMIN");
        createButton.setVisibility(sessions.hasRole("DONOR") ? View.VISIBLE : View.GONE);
        createButton.setOnClickListener(view -> showCreateForm());
        loadRequests();
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : calls) {
            call.cancel();
        }
        calls.clear();
        super.onDestroy();
    }

    private void loadRequests() {
        progress.setVisibility(View.VISIBLE);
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
                progress.setVisibility(View.GONE);
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                render(response.body());
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<MedicalExaminationAppointmentRequestDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    progress.setVisibility(View.GONE);
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void render(@Nullable List<MedicalExaminationAppointmentRequestDto> requests) {
        records.removeAllViews();
        if (requests != null) {
            for (MedicalExaminationAppointmentRequestDto request : requests) {
                if (request == null) {
                    continue;
                }
                LinearLayout item = new LinearLayout(this);
                item.setOrientation(LinearLayout.VERTICAL);
                int padding = dp(12);
                item.setPadding(padding, padding, padding, padding);
                TextView text = new TextView(this);
                String message = nullToEmpty(request.donorName)
                        + "\nДата: " + nullToEmpty(request.requestedDate)
                        + "\nСтатус: " + statusLabel(request.status);
                if (request.note != null && !request.note.isEmpty()) {
                    message += "\nКомментарий: " + request.note;
                }
                if (request.reviewComment != null && !request.reviewComment.isEmpty()) {
                    message += "\nОтвет: " + request.reviewComment;
                }
                text.setText(message);
                item.addView(text);
                if (isAdmin && "pending".equals(request.status)) {
                    LinearLayout actions = new LinearLayout(this);
                    actions.setOrientation(LinearLayout.HORIZONTAL);
                    Button approve = new Button(this);
                    approve.setText(R.string.donation_request_approve);
                    approve.setOnClickListener(view -> review(request.id, true));
                    Button reject = new Button(this);
                    reject.setText(R.string.donation_request_reject);
                    reject.setOnClickListener(view -> review(request.id, false));
                    actions.addView(approve, new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                    actions.addView(reject, new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                    item.addView(actions);
                }
                records.addView(item);
            }
        }
        empty.setVisibility(records.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void review(String id, boolean approve) {
        Call<MedicalExaminationAppointmentRequestDto> call = approve
                ? ApiClient.getInstance(getApplicationContext()).getApi()
                        .approveMedicalExaminationRequest(null, id)
                : ApiClient.getInstance(getApplicationContext()).getApi()
                        .rejectMedicalExaminationRequest(null, id);
        enqueue(call, new Callback<MedicalExaminationAppointmentRequestDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<MedicalExaminationAppointmentRequestDto> finished,
                    @NonNull Response<MedicalExaminationAppointmentRequestDto> response
            ) {
                if (!usable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                Toast.makeText(
                        MedicalExaminationRequestsActivity.this,
                        approve ? R.string.exam_request_approved : R.string.exam_request_rejected,
                        Toast.LENGTH_SHORT
                ).show();
                loadRequests();
            }

            @Override
            public void onFailure(
                    @NonNull Call<MedicalExaminationAppointmentRequestDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showCreateForm() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        form.setPadding(padding, padding, padding, 0);
        EditText date = new EditText(this);
        date.setHint(R.string.exam_request_date);
        date.setInputType(InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE);
        date.setText(java.time.LocalDate.now().toString());
        form.addView(date);
        EditText note = new EditText(this);
        note.setHint(R.string.exam_request_note);
        note.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setMaxLines(3);
        form.addView(note);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.exam_request_create)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.user_save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String requestedDate = date.getText().toString().trim();
                    String noteText = note.getText().toString().trim();
                    if (!Validators.isValidIsoDate(requestedDate) || noteText.length() > 500) {
                        date.setError(getString(R.string.exam_request_required));
                        return;
                    }
                    MedicalExaminationAppointmentCreateRequest request =
                            new MedicalExaminationAppointmentCreateRequest();
                    request.requestedDate = requestedDate;
                    request.note = noteText.isEmpty() ? null : noteText;
                    dialog.dismiss();
                    createRequest(request);
                }));
        dialog.show();
    }

    private void createRequest(MedicalExaminationAppointmentCreateRequest request) {
        progress.setVisibility(View.VISIBLE);
        Call<MedicalExaminationAppointmentRequestDto> call =
                ApiClient.getInstance(getApplicationContext()).getApi()
                        .createMedicalExaminationRequest(null, request);
        enqueue(call, new Callback<MedicalExaminationAppointmentRequestDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<MedicalExaminationAppointmentRequestDto> finished,
                    @NonNull Response<MedicalExaminationAppointmentRequestDto> response
            ) {
                if (!usable()) {
                    return;
                }
                progress.setVisibility(View.GONE);
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                loadRequests();
            }

            @Override
            public void onFailure(
                    @NonNull Call<MedicalExaminationAppointmentRequestDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && usable()) {
                    progress.setVisibility(View.GONE);
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private String statusLabel(String status) {
        if ("pending".equals(status)) {
            return "Ожидает рассмотрения";
        }
        if ("approved".equals(status)) {
            return "Одобрена";
        }
        if ("rejected".equals(status)) {
            return "Отклонена";
        }
        return nullToEmpty(status);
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
