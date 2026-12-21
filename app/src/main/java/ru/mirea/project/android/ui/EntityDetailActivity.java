package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.DonationRequestDto;
import ru.mirea.project.android.model.NoteDto;
import ru.mirea.project.android.model.NoteRequest;
import ru.mirea.project.android.model.UserDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.ui.adapter.NoteAdapter;
import ru.mirea.project.android.util.Formatters;

public final class EntityDetailActivity extends AppCompatActivity
        implements NoteAdapter.Listener {
    public static final String EXTRA_ID = "donation_request_id";

    private final List<Call<?>> calls = new ArrayList<>();
    private String entityId;
    private DonationRequestDto request;
    private TextView titleView;
    private TextView externalCodeView;
    private TextView donorView;
    private TextView dateView;
    private TextView statusView;
    private TextView bloodGroupView;
    private TextView volumeView;
    private TextView priorityScoreView;
    private TextView urgentView;
    private TextView tagsView;
    private TextView calculatedPriorityView;
    private TextView descriptionView;
    private TextView archivedView;
    private TextView notesEmpty;
    private View editButton;
    private View archiveButton;
    private View restoreButton;
    private View permanentDeleteButton;
    private View createNoteButton;
    private View reviewActions;
    private View approveButton;
    private View rejectButton;
    private NoteAdapter noteAdapter;
    private boolean refreshOnResume;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        entityId = getIntent().getStringExtra(EXTRA_ID);
        if (entityId == null || entityId.trim().isEmpty()) {
            showError(getString(R.string.entity_detail_missing_id));
            finish();
            return;
        }
        setContentView(R.layout.activity_entity_detail);
        bindViews();
        setupNotes();
        setupActions();
        loadRequest();
        loadNotes();
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : calls) {
            call.cancel();
        }
        calls.clear();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (refreshOnResume) {
            refreshOnResume = false;
            loadRequest();
        }
    }

    private void bindViews() {
        titleView = findViewById(R.id.detail_title);
        externalCodeView = findViewById(R.id.detail_external_code);
        donorView = findViewById(R.id.detail_donor);
        dateView = findViewById(R.id.detail_date);
        statusView = findViewById(R.id.detail_status);
        bloodGroupView = findViewById(R.id.detail_blood_group);
        volumeView = findViewById(R.id.detail_volume);
        priorityScoreView = findViewById(R.id.detail_priority_score);
        urgentView = findViewById(R.id.detail_urgent);
        tagsView = findViewById(R.id.detail_tags);
        calculatedPriorityView = findViewById(R.id.detail_calculated_priority);
        descriptionView = findViewById(R.id.detail_description);
        archivedView = findViewById(R.id.detail_archived);
        notesEmpty = findViewById(R.id.notes_empty);
        editButton = findViewById(R.id.detail_edit);
        archiveButton = findViewById(R.id.detail_archive);
        restoreButton = findViewById(R.id.detail_restore);
        permanentDeleteButton = findViewById(R.id.detail_permanent_delete);
        createNoteButton = findViewById(R.id.note_create);
        reviewActions = findViewById(R.id.detail_review_actions);
        approveButton = findViewById(R.id.detail_approve);
        rejectButton = findViewById(R.id.detail_reject);
    }

    private void setupNotes() {
        RecyclerView recycler = findViewById(R.id.notes_recycler);
        noteAdapter = new NoteAdapter(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(noteAdapter);
    }

    private void setupActions() {
        SessionManager sessions = SessionManager.getInstance(getApplicationContext());
        boolean canEdit = sessions.hasRole("EDITOR");
        editButton.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        editButton.setOnClickListener(view -> {
            android.content.Intent intent = new android.content.Intent(
                    this,
                    EntityFormActivity.class
            );
            intent.putExtra(EntityFormActivity.EXTRA_ID, entityId);
            refreshOnResume = true;
            startActivity(intent);
        });
        archiveButton.setOnClickListener(view -> confirmArchive());
        restoreButton.setOnClickListener(view -> performRecordAction(RecordAction.RESTORE));
        permanentDeleteButton.setOnClickListener(view -> confirmPermanentDelete());
        createNoteButton.setOnClickListener(view -> showNoteDialog(null));
        approveButton.setOnClickListener(view -> reviewRequest(true));
        rejectButton.setOnClickListener(view -> reviewRequest(false));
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
                request = response.body();
                if (request == null) {
                    showError(getString(R.string.entity_empty_response));
                    finish();
                    return;
                }
                renderRequest();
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

    private void renderRequest() {
        titleView.setText(request.externalCode == null || request.externalCode.trim().isEmpty()
                ? getString(R.string.entity_title_unknown)
                : request.externalCode);
        externalCodeView.setText(getString(
                R.string.detail_external_code_value,
                displayValue(request.externalCode)
        ));
        donorView.setText(getString(
                R.string.detail_donor_value,
                displayValue(request.donorName),
                displayValue(request.donorId)
        ));
        dateView.setText(getString(
                R.string.detail_date_value,
                Formatters.formatDate(request.donationDate)
        ));
        statusView.setText(getString(
                R.string.entity_status_value,
                Formatters.formatStatus(request.status)
        ));
        boolean canReview = SessionManager.getInstance(getApplicationContext())
                .hasRole("ADMIN") && "created".equals(request.status);
        reviewActions.setVisibility(canReview ? View.VISIBLE : View.GONE);
        editButton.setVisibility(
                SessionManager.getInstance(getApplicationContext()).hasRole("EDITOR")
                        ? View.VISIBLE
                        : View.GONE
        );
        bloodGroupView.setText(getString(
                R.string.entity_blood_group_value,
                displayValue(request.donorBloodGroup)
        ));
        volumeView.setText(getString(
                R.string.entity_volume_value,
                Formatters.formatNumber(request.bloodVolumeGoal)
        ));
        priorityScoreView.setText(getString(
                R.string.detail_priority_score_value,
                Formatters.formatNumber(request.priorityScore)
        ));
        urgentView.setText(getString(
                R.string.entity_urgent_value,
                request.urgent ? getString(R.string.entity_yes) : getString(R.string.entity_no)
        ));
        tagsView.setText(getString(
                R.string.entity_tags_value,
                request.tags == null || request.tags.isEmpty()
                        ? getString(R.string.entity_value_unknown)
                        : String.join(", ", request.tags)
        ));
        calculatedPriorityView.setText(getString(
                R.string.entity_priority_value,
                Formatters.formatStatus(request.calculatedPriority)
        ));
        descriptionView.setText(getString(
                R.string.detail_description_value,
                displayValue(request.description)
        ));
        archivedView.setText(request.archived
                ? R.string.detail_archived
                : R.string.detail_not_archived);

        archiveButton.setVisibility(request.archived ? View.GONE : View.VISIBLE);
        restoreButton.setVisibility(request.archived ? View.VISIBLE : View.GONE);
        boolean canPermanentlyDelete = request.archived
                && SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN");
        permanentDeleteButton.setVisibility(
                canPermanentlyDelete ? View.VISIBLE : View.GONE
        );
    }

    private void reviewRequest(boolean approve) {
        Call<DonationRequestDto> call = approve
                ? ApiClient.getInstance(getApplicationContext()).getApi()
                        .approveDonationRequest(null, entityId)
                : ApiClient.getInstance(getApplicationContext()).getApi()
                        .rejectDonationRequest(null, entityId);
        enqueue(call, new Callback<DonationRequestDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<DonationRequestDto> finished,
                    @NonNull Response<DonationRequestDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                Toast.makeText(
                        EntityDetailActivity.this,
                        approve ? R.string.donation_request_approved
                                : R.string.donation_request_rejected,
                        Toast.LENGTH_SHORT
                ).show();
                loadRequest();
                setResult(RESULT_OK);
            }

            @Override
            public void onFailure(
                    @NonNull Call<DonationRequestDto> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void loadNotes() {
        Call<List<NoteDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getNotes(null, entityId);
        enqueue(call, new Callback<List<NoteDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<NoteDto>> call,
                    @NonNull Response<List<NoteDto>> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                List<NoteDto> notes = response.body();
                noteAdapter.setNotes(notes);
                notesEmpty.setVisibility(notes == null || notes.isEmpty()
                        ? View.VISIBLE
                        : View.GONE);
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<NoteDto>> call,
                    @NonNull Throwable error
            ) {
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void confirmArchive() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.entity_archive_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.entity_archive, (dialog, which) ->
                        performRecordAction(RecordAction.ARCHIVE))
                .show();
    }

    private void confirmPermanentDelete() {
        if (request == null || !request.archived
                || !SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN")) {
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.entity_permanent_delete_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.entity_permanent_delete, (dialog, which) ->
                        performRecordAction(RecordAction.DELETE))
                .show();
    }

    private void performRecordAction(RecordAction action) {
        if (action == RecordAction.DELETE && (request == null || !request.archived
                || !SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN"))) {
            return;
        }
        Call<Void> call;
        if (action == RecordAction.ARCHIVE) {
            call = ApiClient.getInstance(getApplicationContext())
                    .getApi().archiveDonationRequest(null, entityId);
        } else if (action == RecordAction.RESTORE) {
            call = ApiClient.getInstance(getApplicationContext())
                    .getApi().restoreDonationRequest(null, entityId);
        } else {
            call = ApiClient.getInstance(getApplicationContext())
                    .getApi().permanentlyDeleteDonationRequest(null, entityId);
        }
        enqueue(call, new Callback<Void>() {
            @Override
            public void onResponse(
                    @NonNull Call<Void> call,
                    @NonNull Response<Void> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable error) {
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    @Override
    public void onNoteClick(NoteDto note) {
        if (canManageNote(note)) {
            showNoteDialog(note);
        } else {
            Toast.makeText(this, R.string.note_edit_denied, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onNoteLongClick(NoteDto note) {
        onNoteDeleteClick(note);
    }

    @Override
    public void onNoteDeleteClick(NoteDto note) {
        if (!canManageNote(note)) {
            Toast.makeText(this, R.string.note_edit_denied, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.note_delete_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.note_delete, (dialog, which) -> deleteNote(note))
                .show();
    }

    private void showNoteDialog(@Nullable NoteDto note) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding, padding, 0);

        EditText textInput = new EditText(this);
        textInput.setHint(R.string.note_text_hint);
        textInput.setMinLines(3);
        textInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1000)});
        if (note != null) {
            textInput.setText(note.text);
        }
        CheckBox pinnedInput = new CheckBox(this);
        pinnedInput.setText(R.string.note_pinned);
        pinnedInput.setChecked(note != null && note.pinned);
        content.addView(textInput);
        content.addView(pinnedInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(note == null ? R.string.note_create : R.string.note_edit)
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String text = textInput.getText().toString().trim();
                    if (text.isEmpty()) {
                        textInput.setError(getString(R.string.note_text_required));
                        return;
                    }
                    saveNote(note, text, pinnedInput.isChecked());
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private void saveNote(@Nullable NoteDto existing, String text, boolean pinnedValue) {
        NoteRequest body = new NoteRequest();
        body.text = text;
        body.pinned = pinnedValue;
        Call<NoteDto> call = existing == null
                ? ApiClient.getInstance(getApplicationContext())
                        .getApi().createNote(null, entityId, body)
                : ApiClient.getInstance(getApplicationContext())
                        .getApi().updateNote(null, entityId, existing.id, body);
        enqueue(call, new Callback<NoteDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<NoteDto> call,
                    @NonNull Response<NoteDto> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                loadNotes();
            }

            @Override
            public void onFailure(@NonNull Call<NoteDto> call, @NonNull Throwable error) {
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void deleteNote(NoteDto note) {
        Call<Void> call = ApiClient.getInstance(getApplicationContext())
                .getApi().deleteNote(null, entityId, note.id);
        enqueue(call, new Callback<Void>() {
            @Override
            public void onResponse(
                    @NonNull Call<Void> call,
                    @NonNull Response<Void> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                loadNotes();
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable error) {
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    @Override
    public boolean canManageNote(NoteDto note) {
        SessionManager sessions = SessionManager.getInstance(getApplicationContext());
        if (sessions.hasRole("ADMIN") || sessions.hasRole("EDITOR")) {
            return true;
        }
        UserDto user = sessions.getCurrentUser();
        return user != null && user.id != null && user.id.equals(note.authorId);
    }

    private String displayValue(@Nullable String value) {
        return value == null || value.trim().isEmpty()
                ? getString(R.string.entity_value_unknown)
                : value;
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

    private enum RecordAction {
        ARCHIVE,
        RESTORE,
        DELETE
    }
}
