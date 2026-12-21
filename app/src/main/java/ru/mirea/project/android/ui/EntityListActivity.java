package ru.mirea.project.android.ui;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.BulkRequest;
import ru.mirea.project.android.model.BulkResultDto;
import ru.mirea.project.android.model.CsvApplyResponse;
import ru.mirea.project.android.model.CsvPreviewResponse;
import ru.mirea.project.android.model.DonationRequestDto;
import ru.mirea.project.android.model.PageDto;
import ru.mirea.project.android.model.TagDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.ui.adapter.DonationRequestAdapter;
import ru.mirea.project.android.util.CsvFileHelper;

public final class EntityListActivity extends AppCompatActivity
        implements DonationRequestAdapter.Listener {
    private static final String STATE_QUERY = "entity.query";
    private static final String STATE_STATUS = "entity.status";
    private static final String STATE_URGENT = "entity.urgent";
    private static final String STATE_TAG = "entity.tag";
    private static final String STATE_MIN_VOLUME = "entity.min_volume";
    private static final String STATE_MAX_VOLUME = "entity.max_volume";
    private static final int PAGE_SIZE = 20;
    private static final long SEARCH_DELAY_MS = 350;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService fileExecutor = Executors.newSingleThreadExecutor();
    private final List<Call<?>> activeCalls = new ArrayList<>();
    private final List<Call<?>> listCalls = new ArrayList<>();
    private ActivityResultLauncher<String[]> importLauncher;
    private ActivityResultLauncher<String> exportLauncher;
    private EditText searchInput;
    private EditText minVolumeInput;
    private EditText maxVolumeInput;
    private Spinner statusFilter;
    private Spinner urgentFilter;
    private Spinner tagFilter;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private TextView emptyState;
    private TextView selectedCount;
    private View bulkPanel;
    private ProgressBar paginationProgress;
    private ProgressBar bulkProgress;
    private Button createButton;
    private DonationRequestAdapter adapter;
    private boolean canEdit;
    private boolean canUseCsv;
    private boolean bulkInProgress;
    private boolean isLoading;
    private boolean hasMorePages;
    private int nextPage;
    private int loadGeneration;
    private boolean refreshOnResume;
    private String selectedTagFilter;
    private String pendingTagSelection;
    private File pendingImportFile;

    private final Runnable searchRunnable = this::reloadFirstPage;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entity_list);
        canEdit = hasEditingRole();
        canUseCsv = canEdit || SessionManager.getInstance(getApplicationContext()).hasRole("DONOR");
        bindViews();
        registerFileLaunchers();
        setupFilters(savedInstanceState);
        setupRecycler();
        setupActions();
        loadTags();
        reloadFirstPage();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(STATE_QUERY, searchInput.getText().toString());
        outState.putInt(STATE_STATUS, statusFilter.getSelectedItemPosition());
        outState.putInt(STATE_URGENT, urgentFilter.getSelectedItemPosition());
        outState.putString(STATE_TAG, selectedTagFilter);
        outState.putString(STATE_MIN_VOLUME, minVolumeInput.getText().toString());
        outState.putString(STATE_MAX_VOLUME, maxVolumeInput.getText().toString());
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (refreshOnResume) {
            refreshOnResume = false;
            reloadFirstPage();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        cancelActiveCalls();
        fileExecutor.shutdownNow();
        deletePendingImportFile();
        super.onDestroy();
    }

    private void bindViews() {
        searchInput = findViewById(R.id.entity_search);
        minVolumeInput = findViewById(R.id.entity_min_volume);
        maxVolumeInput = findViewById(R.id.entity_max_volume);
        statusFilter = findViewById(R.id.entity_status_filter);
        urgentFilter = findViewById(R.id.entity_urgent_filter);
        tagFilter = findViewById(R.id.entity_tag_filter);
        swipeRefresh = findViewById(R.id.entity_swipe_refresh);
        recyclerView = findViewById(R.id.entity_recycler);
        emptyState = findViewById(R.id.entity_empty_state);
        bulkPanel = findViewById(R.id.entity_bulk_panel);
        selectedCount = findViewById(R.id.entity_selected_count);
        paginationProgress = findViewById(R.id.entity_pagination_progress);
        bulkProgress = findViewById(R.id.entity_bulk_progress);
        createButton = findViewById(R.id.entity_create_button);
        SessionManager sessions = SessionManager.getInstance(getApplicationContext());
        boolean canSubmit = sessions.hasRole("DONOR") || sessions.hasRole("EDITOR");
        createButton.setVisibility(canSubmit ? View.VISIBLE : View.GONE);
    }

    private void registerFileLaunchers() {
        importLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                this::onImportFileSelected
        );
        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("text/csv"),
                this::onExportFileSelected
        );
    }

    private void setupFilters(@Nullable Bundle savedInstanceState) {
        ArrayAdapter<CharSequence> statuses = ArrayAdapter.createFromResource(
                this,
                R.array.entity_status_filter_labels,
                android.R.layout.simple_spinner_item
        );
        statuses.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusFilter.setAdapter(statuses);
        if (savedInstanceState == null
                && SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN")) {
            statusFilter.setSelection(1);
        }

        ArrayAdapter<CharSequence> urgency = ArrayAdapter.createFromResource(
                this,
                R.array.entity_urgent_filter_labels,
                android.R.layout.simple_spinner_item
        );
        urgency.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        urgentFilter.setAdapter(urgency);

        if (savedInstanceState != null) {
            searchInput.setText(savedInstanceState.getString(STATE_QUERY, ""));
            statusFilter.setSelection(savedInstanceState.getInt(STATE_STATUS, 0));
            urgentFilter.setSelection(savedInstanceState.getInt(STATE_URGENT, 0));
            selectedTagFilter = savedInstanceState.getString(STATE_TAG);
            pendingTagSelection = selectedTagFilter;
            minVolumeInput.setText(savedInstanceState.getString(STATE_MIN_VOLUME, ""));
            maxVolumeInput.setText(savedInstanceState.getString(STATE_MAX_VOLUME, ""));
        }

        TextWatcher debounceWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                scheduleSearch();
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        };
        searchInput.addTextChangedListener(debounceWatcher);
        minVolumeInput.addTextChangedListener(debounceWatcher);
        maxVolumeInput.addTextChangedListener(debounceWatcher);

        statusFilter.setOnItemSelectedListener(new SimpleItemSelectedListener(
                () -> scheduleSearch()
        ));
        urgentFilter.setOnItemSelectedListener(new SimpleItemSelectedListener(
                () -> scheduleSearch()
        ));
        tagFilter.setOnItemSelectedListener(new SimpleItemSelectedListener(() -> {
            Object selected = tagFilter.getSelectedItem();
            selectedTagFilter = selected == null
                    || getString(R.string.entity_all_tags).contentEquals(selected.toString())
                    ? null
                    : selected.toString();
            scheduleSearch();
        }));
    }

    private void setupRecycler() {
        adapter = new DonationRequestAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                if (dy <= 0 || isLoading || !hasMorePages) {
                    return;
                }
                RecyclerView.LayoutManager manager = recyclerView.getLayoutManager();
                if (manager instanceof LinearLayoutManager) {
                    int lastVisible = ((LinearLayoutManager) manager)
                            .findLastVisibleItemPosition();
                    if (lastVisible >= adapter.getItemCount() - 5) {
                        loadNextPage();
                    }
                }
            }
        });
    }

    private void setupActions() {
        swipeRefresh.setOnRefreshListener(this::reloadFirstPage);
        createButton.setOnClickListener(view -> {
            refreshOnResume = true;
            startActivity(new android.content.Intent(this, EntityFormActivity.class));
        });
        findViewById(R.id.entity_bulk_archive).setOnClickListener(view ->
                performBulk("archive", null, null));
        findViewById(R.id.entity_import_csv_button).setVisibility(
                canUseCsv ? View.VISIBLE : View.GONE);
        findViewById(R.id.entity_export_csv_button).setVisibility(
                canUseCsv ? View.VISIBLE : View.GONE);
        findViewById(R.id.entity_import_csv_button).setOnClickListener(view ->
                importLauncher.launch(new String[]{"text/*", "text/csv", "application/csv"}));
        findViewById(R.id.entity_export_csv_button).setOnClickListener(view ->
                exportLauncher.launch("donation-requests.csv"));
        findViewById(R.id.entity_bulk_restore).setOnClickListener(view ->
                performBulk("restore", null, null));
        findViewById(R.id.entity_bulk_change_status).setOnClickListener(view ->
                chooseBulkStatus());
        findViewById(R.id.entity_bulk_add_tag).setOnClickListener(view ->
                requestBulkTag("add_tag"));
        findViewById(R.id.entity_bulk_remove_tag).setOnClickListener(view ->
                requestBulkTag("remove_tag"));
        findViewById(R.id.entity_bulk_archive).setVisibility(canEdit ? View.VISIBLE : View.GONE);
        findViewById(R.id.entity_bulk_restore).setVisibility(canEdit ? View.VISIBLE : View.GONE);
        findViewById(R.id.entity_bulk_change_status).setVisibility(
                SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN")
                        ? View.VISIBLE
                        : View.GONE);
        findViewById(R.id.entity_bulk_add_tag).setVisibility(canEdit ? View.VISIBLE : View.GONE);
        findViewById(R.id.entity_bulk_remove_tag).setVisibility(canEdit ? View.VISIBLE : View.GONE);
        findViewById(R.id.entity_clear_selection).setOnClickListener(view ->
                adapter.clearSelection());
    }

    private void loadTags() {
        Call<List<TagDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .getTags(null);
        activeCalls.add(call);
        call.enqueue(new Callback<List<TagDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<TagDto>> call,
                    @NonNull Response<List<TagDto>> response
            ) {
                activeCalls.remove(call);
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                List<String> names = new ArrayList<>();
                names.add(getString(R.string.entity_all_tags));
                if (response.body() != null) {
                    for (TagDto tag : response.body()) {
                        if (tag != null && tag.name != null && !tag.name.trim().isEmpty()) {
                            names.add(tag.name);
                        }
                    }
                }
                ArrayAdapter<String> tagAdapter = new ArrayAdapter<>(
                        EntityListActivity.this,
                        android.R.layout.simple_spinner_item,
                        names
                );
                tagAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                tagFilter.setAdapter(tagAdapter);
                String selection = pendingTagSelection == null
                        ? selectedTagFilter
                        : pendingTagSelection;
                pendingTagSelection = null;
                if (selection != null) {
                    int index = names.indexOf(selection);
                    if (index >= 0) {
                        selectedTagFilter = selection;
                        tagFilter.setSelection(index);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<TagDto>> call, @NonNull Throwable error) {
                activeCalls.remove(call);
                if (!call.isCanceled() && !isFinishing() && !isDestroyed()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void scheduleSearch() {
        handler.removeCallbacks(searchRunnable);
        handler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
    }

    private void reloadFirstPage() {
        handler.removeCallbacks(searchRunnable);
        Integer minVolume = parseVolume(minVolumeInput.getText().toString());
        Integer maxVolume = parseVolume(maxVolumeInput.getText().toString());
        if (minVolumeInput.length() > 0 && minVolume == null
                || maxVolumeInput.length() > 0 && maxVolume == null) {
            swipeRefresh.setRefreshing(false);
            showError(getString(R.string.entity_volume_invalid));
            return;
        }
        if (minVolume != null && maxVolume != null && minVolume > maxVolume) {
            swipeRefresh.setRefreshing(false);
            showError(getString(R.string.entity_volume_range_invalid));
            return;
        }

        cancelListCalls();
        loadGeneration++;
        nextPage = 0;
        hasMorePages = true;
        adapter.replaceItems(new ArrayList<>());
        emptyState.setVisibility(View.GONE);
        loadPage(0, true);
    }

    private void loadNextPage() {
        if (isLoading || !hasMorePages) {
            return;
        }
        loadPage(nextPage, false);
    }

    private void loadPage(int page, boolean firstPage) {
        isLoading = true;
        paginationProgress.setVisibility(firstPage ? View.GONE : View.VISIBLE);
        if (firstPage) {
            swipeRefresh.setRefreshing(true);
        }
        int generation = loadGeneration;
        Integer minVolume = parseVolume(minVolumeInput.getText().toString());
        Integer maxVolume = parseVolume(maxVolumeInput.getText().toString());
        String status = selectedStatus();
        Boolean urgent = selectedUrgency();

        Call<PageDto<DonationRequestDto>> call = ApiClient
                .getInstance(getApplicationContext())
                .getApi()
                .getDonationRequests(
                        null,
                        emptyToNull(searchInput.getText().toString()),
                        status,
                        urgent,
                        null,
                        null,
                        selectedTagFilter,
                        minVolume,
                        maxVolume,
                        "createdAt,desc",
                        page,
                        PAGE_SIZE
                );
        activeCalls.add(call);
        listCalls.add(call);
        call.enqueue(new Callback<PageDto<DonationRequestDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<PageDto<DonationRequestDto>> call,
                    @NonNull Response<PageDto<DonationRequestDto>> response
            ) {
                activeCalls.remove(call);
                listCalls.remove(call);
                if (generation != loadGeneration || isFinishing() || isDestroyed()) {
                    return;
                }
                isLoading = false;
                swipeRefresh.setRefreshing(false);
                paginationProgress.setVisibility(View.GONE);
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    updateEmptyState();
                    return;
                }
                PageDto<DonationRequestDto> result = response.body();
                if (result == null) {
                    showError(getString(R.string.entity_empty_response));
                    updateEmptyState();
                    return;
                }
                if (firstPage) {
                    adapter.replaceItems(result.content);
                } else {
                    adapter.appendItems(result.content);
                }
                int responsePage = Math.max(0, result.number);
                nextPage = responsePage + 1;
                hasMorePages = nextPage < result.totalPages
                        && result.content != null
                        && !result.content.isEmpty();
                updateEmptyState();
            }

            @Override
            public void onFailure(
                    @NonNull Call<PageDto<DonationRequestDto>> call,
                    @NonNull Throwable error
            ) {
                activeCalls.remove(call);
                listCalls.remove(call);
                if (call.isCanceled() || generation != loadGeneration
                        || isFinishing() || isDestroyed()) {
                    return;
                }
                isLoading = false;
                swipeRefresh.setRefreshing(false);
                paginationProgress.setVisibility(View.GONE);
                showError(NetworkErrorHandler.fromException(error).getMessage());
                updateEmptyState();
            }
        });
    }

    private void updateEmptyState() {
        emptyState.setVisibility(adapter.getItemCount() == 0
                ? View.VISIBLE
                : View.GONE);
    }

    private Integer parseVolume(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String selectedStatus() {
        switch (statusFilter.getSelectedItemPosition()) {
            case 1:
                return "created";
            case 2:
                return "confirmed";
            case 3:
                return "completed";
            case 4:
                return "cancelled";
            default:
                return null;
        }
    }

    private Boolean selectedUrgency() {
        switch (urgentFilter.getSelectedItemPosition()) {
            case 1:
                return Boolean.TRUE;
            case 2:
                return Boolean.FALSE;
            default:
                return null;
        }
    }

    private String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private boolean hasEditingRole() {
        SessionManager sessions = SessionManager.getInstance(getApplicationContext());
        return sessions.hasRole("ADMIN") || sessions.hasRole("EDITOR");
    }

    private void cancelListCalls() {
        for (Call<?> call : new ArrayList<>(listCalls)) {
            call.cancel();
            activeCalls.remove(call);
        }
        listCalls.clear();
        isLoading = false;
    }

    private void cancelActiveCalls() {
        for (Call<?> call : activeCalls) {
            call.cancel();
        }
        activeCalls.clear();
    }

    @Override
    public void onItemClick(DonationRequestDto item) {
        android.content.Intent intent = new android.content.Intent(this, EntityDetailActivity.class);
        intent.putExtra(EntityDetailActivity.EXTRA_ID, item.id);
        refreshOnResume = true;
        startActivity(intent);
    }

    @Override
    public void onSelectionChanged(Set<String> selectedIds) {
        bulkPanel.setVisibility(canEdit && !selectedIds.isEmpty() ? View.VISIBLE : View.GONE);
        selectedCount.setText(getString(R.string.entity_selected_count, selectedIds.size()));
    }

    private void chooseBulkStatus() {
        if (!canEdit || bulkInProgress || adapter.getSelectedIds().isEmpty()) {
            return;
        }
        boolean admin = SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN");
        String[] labels = admin
                ? new String[]{
                        getString(R.string.entity_status_confirmed),
                        getString(R.string.entity_status_cancelled)
                }
                : getResources().getStringArray(R.array.entity_form_status_labels);
        String[] values = admin
                ? new String[]{"confirmed", "cancelled"}
                : getResources().getStringArray(R.array.entity_status_values);
        new AlertDialog.Builder(this)
                .setTitle(R.string.entity_bulk_change_status)
                .setItems(labels, (dialog, which) ->
                        performBulk("status", values[which], null))
                .show();
    }

    private void requestBulkTag(String operation) {
        if (!canEdit || bulkInProgress || adapter.getSelectedIds().isEmpty()) {
            return;
        }
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(R.string.entity_tag_hint);
        input.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(50)
        });
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(operation.equals("add_tag")
                        ? R.string.entity_bulk_add_tag
                        : R.string.entity_bulk_remove_tag)
                .setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String tag = input.getText().toString().trim();
                    if (tag.isEmpty()) {
                        input.setError(getString(R.string.entity_tag_required));
                        return;
                    }
                    performBulk(operation, null, tag);
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private void performBulk(String operation, @Nullable String status, @Nullable String tag) {
        if (!canEdit || bulkInProgress) {
            return;
        }
        Set<String> selectedIds = adapter.getSelectedIds();
        if (selectedIds.isEmpty()) {
            showError(getString(R.string.entity_bulk_nothing_selected));
            return;
        }
        if (selectedIds.size() > 500) {
            showError(getString(R.string.entity_bulk_limit));
            return;
        }
        BulkRequest request = new BulkRequest();
        request.ids = selectedIds;
        request.operation = operation;
        request.status = status;
        request.tag = tag;

        Call<BulkResultDto> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .performBulkOperation(null, request);
        setBulkInProgress(true);
        activeCalls.add(call);
        call.enqueue(new Callback<BulkResultDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<BulkResultDto> call,
                    @NonNull Response<BulkResultDto> response
            ) {
                activeCalls.remove(call);
                setBulkInProgress(false);
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                BulkResultDto result = response.body();
                if (result == null) {
                    showError(getString(R.string.entity_empty_response));
                    return;
                }
                int errorCount = result.errors == null ? 0 : result.errors.size();
                adapter.clearSelection();
                reloadFirstPage();
                showBulkResult(result, selectedIds.size(), errorCount);
            }

            @Override
            public void onFailure(@NonNull Call<BulkResultDto> call, @NonNull Throwable error) {
                activeCalls.remove(call);
                setBulkInProgress(false);
                if (!call.isCanceled() && !isFinishing() && !isDestroyed()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void setBulkInProgress(boolean inProgress) {
        bulkInProgress = inProgress;
        bulkProgress.setVisibility(inProgress ? View.VISIBLE : View.GONE);
        int[] buttonIds = {
                R.id.entity_bulk_archive,
                R.id.entity_bulk_restore,
                R.id.entity_bulk_change_status,
                R.id.entity_bulk_add_tag,
                R.id.entity_bulk_remove_tag,
                R.id.entity_clear_selection
        };
        for (int buttonId : buttonIds) {
            findViewById(buttonId).setEnabled(!inProgress);
        }
    }

    private void showBulkResult(
            BulkResultDto result,
            int requestedCount,
            int errorCount
    ) {
        StringBuilder message = new StringBuilder(getString(
                R.string.entity_bulk_result,
                result.successful,
                errorCount
        ));
        if (result.errors != null && !result.errors.isEmpty()) {
            message.append("\n\n").append(getString(R.string.entity_bulk_error_list_title));
            for (java.util.Map.Entry<String, String> error : result.errors.entrySet()) {
                message.append("\n\n")
                        .append(error.getKey())
                        .append(": ")
                        .append(error.getValue() == null || error.getValue().trim().isEmpty()
                                ? getString(R.string.error_generic)
                                : error.getValue());
            }
        } else if (result.successful < requestedCount) {
            message.append("\n\n").append(getString(R.string.entity_bulk_unreported_errors));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.entity_bulk_result_title)
                .setMessage(message.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.entity_list_menu, menu);
        menu.findItem(R.id.action_import_csv).setVisible(canUseCsv);
        menu.findItem(R.id.action_export_csv).setVisible(canUseCsv);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_import_csv) {
            if (canUseCsv) {
                importLauncher.launch(new String[]{"text/*", "text/csv", "application/csv"});
            }
            return true;
        }
        if (item.getItemId() == R.id.action_export_csv) {
            if (canUseCsv) {
                exportLauncher.launch("donation-requests.csv");
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void onImportFileSelected(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        if (!canUseCsv) {
            return;
        }
        try {
            fileExecutor.execute(() -> {
                File copiedFile = null;
                try {
                    copiedFile = CsvFileHelper.copyUriToCache(this, uri);
                    File readyFile = copiedFile;
                    runOnUiThread(() -> {
                        if (!isUsable()) {
                            deleteFile(readyFile);
                            return;
                        }
                        deletePendingImportFile();
                        pendingImportFile = readyFile;
                        previewImport(readyFile);
                    });
                } catch (IOException | SecurityException exception) {
                    boolean cleanupSucceeded = deleteFile(copiedFile);
                    runOnUiThread(() -> {
                        if (isUsable()) {
                            String detail = exception
                                    instanceof CsvFileHelper.ImportTooLargeException
                                    ? getString(R.string.entity_import_too_large)
                                    : exception instanceof IOException
                                    ? exception.getMessage()
                                    : null;
                            showError(detail == null || detail.trim().isEmpty()
                                    ? getString(R.string.entity_import_read_error)
                                    : detail);
                            if (!cleanupSucceeded) {
                                showError(getString(R.string.entity_import_cleanup_error));
                            }
                        }
                    });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException exception) {
            showError(getString(R.string.entity_import_read_error));
        }
    }

    private void previewImport(File file) {
        if (isFinishing() || isDestroyed()) {
            deletePendingImportFile();
            return;
        }
        Call<CsvPreviewResponse> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .previewDonationRequestImport(null, filePart(file), modePart());
        activeCalls.add(call);
        call.enqueue(new Callback<CsvPreviewResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<CsvPreviewResponse> call,
                    @NonNull Response<CsvPreviewResponse> response
            ) {
                activeCalls.remove(call);
                if (!isUsable()) {
                    deletePendingImportFile();
                    return;
                }
                if (!response.isSuccessful()) {
                    deletePendingImportFile();
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                CsvPreviewResponse preview = response.body();
                if (preview == null) {
                    deletePendingImportFile();
                    showError(getString(R.string.entity_empty_response));
                    return;
                }
                showImportPreview(file, preview);
            }

            @Override
            public void onFailure(
                    @NonNull Call<CsvPreviewResponse> call,
                    @NonNull Throwable error
            ) {
                activeCalls.remove(call);
                deletePendingImportFile();
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void showImportPreview(File file, CsvPreviewResponse preview) {
        int validRows = Math.max(0, preview.validRows);
        int invalidRows = Math.max(0, preview.invalidRows);
        StringBuilder message = new StringBuilder(getString(
                R.string.entity_import_preview_message,
                validRows,
                invalidRows
        ));
        message.append("\n\n").append(getString(R.string.entity_import_format_hint));
        if (preview.errors != null && !preview.errors.isEmpty()) {
            message.append("\n\n").append(getString(R.string.entity_import_errors_title));
            for (com.google.gson.JsonElement error : preview.errors) {
                message.append("\n• ").append(formatImportError(error));
            }
        } else if (invalidRows > 0) {
            message.append("\n\n").append(getString(R.string.entity_import_errors_unavailable));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(R.string.entity_import_preview_title)
                .setMessage(message.toString())
                .setNegativeButton(android.R.string.cancel, (dialog, which) ->
                        deletePendingImportFile())
                .setOnCancelListener(dialog -> deletePendingImportFile());
        if (invalidRows == 0) {
            builder.setPositiveButton(R.string.entity_import_confirm, (dialog, which) -> {
                if (pendingImportFile == file) {
                    applyImport(file);
                } else {
                    showError(getString(R.string.entity_import_file_unavailable));
                }
            });
        } else {
            builder.setPositiveButton(android.R.string.ok, (dialog, which) ->
                    deletePendingImportFile());
        }
        builder.show();
    }

    private String formatImportError(@Nullable com.google.gson.JsonElement error) {
        if (error == null || error.isJsonNull()) {
            return getString(R.string.entity_import_error_unknown);
        }
        if (error.isJsonPrimitive()) {
            return error.getAsString();
        }
        if (error.isJsonObject()) {
            com.google.gson.JsonObject object = error.getAsJsonObject();
            String row = firstJsonString(object, "row", "line", "rowNumber", "lineNumber");
            String message = firstJsonString(object, "message", "error", "reason", "detail");
            if (row != null && message != null) {
                return getString(R.string.entity_import_error_at_row, row, message);
            }
            if (message != null) {
                return message;
            }
        }
        return error.toString();
    }

    @Nullable
    private String firstJsonString(
            com.google.gson.JsonObject object,
            String... keys
    ) {
        for (String key : keys) {
            com.google.gson.JsonElement value = object.get(key);
            if (value != null && value.isJsonPrimitive()) {
                return value.getAsString();
            }
        }
        return null;
    }

    private void applyImport(File file) {
        Call<CsvApplyResponse> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .applyDonationRequestImport(null, filePart(file), modePart());
        activeCalls.add(call);
        call.enqueue(new Callback<CsvApplyResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<CsvApplyResponse> call,
                    @NonNull Response<CsvApplyResponse> response
            ) {
                activeCalls.remove(call);
                if (pendingImportFile == file) {
                    deletePendingImportFile();
                }
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                CsvApplyResponse result = response.body();
                if (result == null) {
                    showError(getString(R.string.entity_empty_response));
                    return;
                }
                StringBuilder message = new StringBuilder(getString(
                        R.string.entity_import_result,
                        result.applied,
                        result.skipped
                ));
                if (result.errors != null && !result.errors.isEmpty()) {
                    for (com.google.gson.JsonElement error : result.errors) {
                        message.append("\n\n").append(formatImportError(error));
                    }
                    new AlertDialog.Builder(EntityListActivity.this)
                            .setTitle(R.string.entity_import_preview_title)
                            .setMessage(message.toString())
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                } else {
                    Toast.makeText(
                            EntityListActivity.this,
                            message.toString(),
                            Toast.LENGTH_LONG
                    ).show();
                }
                reloadFirstPage();
            }

            @Override
            public void onFailure(
                    @NonNull Call<CsvApplyResponse> call,
                    @NonNull Throwable error
            ) {
                activeCalls.remove(call);
                if (pendingImportFile == file) {
                    deletePendingImportFile();
                }
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private MultipartBody.Part filePart(File file) {
        return CsvFileHelper.createMultipartPart(file);
    }

    private RequestBody modePart() {
        return RequestBody.create(MediaType.parse("text/plain"), "create");
    }

    private void onExportFileSelected(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        if (!canUseCsv) {
            return;
        }
        Call<okhttp3.ResponseBody> call = ApiClient.getInstance(getApplicationContext())
                .getApi()
                .exportDonationRequests(null);
        activeCalls.add(call);
        call.enqueue(new Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(
                    @NonNull Call<okhttp3.ResponseBody> call,
                    @NonNull Response<okhttp3.ResponseBody> response
            ) {
                activeCalls.remove(call);
                if (!isUsable()) {
                    if (response.body() != null) {
                        response.body().close();
                    }
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    showError(response.isSuccessful()
                            ? getString(R.string.entity_empty_response)
                            : NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                okhttp3.ResponseBody body = response.body();
                try {
                    fileExecutor.execute(() -> {
                        try (okhttp3.ResponseBody closeableBody = body) {
                            CsvFileHelper.writeResponseBodyToUri(
                                    EntityListActivity.this,
                                    closeableBody,
                                    uri
                            );
                            runOnUiThread(() -> {
                                if (isUsable()) {
                                    Toast.makeText(
                                            EntityListActivity.this,
                                            R.string.entity_export_success,
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }
                            });
                        } catch (IOException | SecurityException exception) {
                            runOnUiThread(() -> {
                                if (isUsable()) {
                                    showError(getString(R.string.entity_export_error));
                                }
                            });
                        }
                    });
                } catch (java.util.concurrent.RejectedExecutionException exception) {
                    body.close();
                    showError(getString(R.string.entity_export_error));
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<okhttp3.ResponseBody> call,
                    @NonNull Throwable error
            ) {
                activeCalls.remove(call);
                if (!call.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                }
            }
        });
    }

    private void deletePendingImportFile() {
        boolean deleted = deleteFile(pendingImportFile);
        pendingImportFile = null;
        if (!deleted && isUsable()) {
            showError(getString(R.string.entity_import_cleanup_error));
        }
    }

    private boolean deleteFile(@Nullable File file) {
        return file == null || !file.exists() || file.delete();
    }

    private boolean isUsable() {
        return !isFinishing() && !isDestroyed();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
