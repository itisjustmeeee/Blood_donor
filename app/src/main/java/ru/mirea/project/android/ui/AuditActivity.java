package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.AuditDto;
import ru.mirea.project.android.model.PageDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.ui.adapter.AuditAdapter;

public final class AuditActivity extends AdminOnlyActivity {
    private static final int PAGE_SIZE = 20;
    private static final long SEARCH_DELAY_MS = 300;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Call<?>> activeCalls = new ArrayList<>();
    private final Runnable searchRunnable = this::applySearch;
    private EditText searchInput;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recycler;
    private TextView emptyView;
    private Button loadMoreButton;
    private ProgressBar paginationProgress;
    private AuditAdapter adapter;
    private int nextPage;
    private boolean hasMorePages;
    private boolean isLoading;
    private int generation;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAdmin()) {
            return;
        }
        setContentView(R.layout.activity_audit);
        setTitle(R.string.menu_audit);
        searchInput = findViewById(R.id.audit_search);
        swipeRefresh = findViewById(R.id.audit_swipe_refresh);
        recycler = findViewById(R.id.audit_recycler);
        emptyView = findViewById(R.id.audit_empty);
        loadMoreButton = findViewById(R.id.audit_load_more);
        paginationProgress = findViewById(R.id.audit_pagination_progress);

        adapter = new AuditAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        swipeRefresh.setOnRefreshListener(this::reload);
        loadMoreButton.setOnClickListener(view -> {
            if (!isLoading && hasMorePages) {
                loadPage(nextPage, false);
            }
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                handler.removeCallbacks(searchRunnable);
                handler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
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
        if (savedInstanceState != null) {
            searchInput.setText(savedInstanceState.getString("audit.query", ""));
        }
        reload();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        if (searchInput != null) {
            outState.putString("audit.query", searchInput.getText().toString());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        for (Call<?> call : activeCalls) {
            call.cancel();
        }
        activeCalls.clear();
        super.onDestroy();
    }

    private void applySearch() {
        if (!isUsable()) {
            return;
        }
        adapter.setQuery(searchInput.getText().toString());
        updateEmptyState();
    }

    private void reload() {
        generation++;
        cancelCalls();
        nextPage = 0;
        hasMorePages = false;
        isLoading = false;
        adapter.replace(Collections.emptyList(), searchInput.getText().toString());
        loadPage(0, true);
    }

    private void loadPage(int page, boolean firstPage) {
        if (isLoading || !isUsable()) {
            return;
        }
        isLoading = true;
        final int requestGeneration = generation;
        if (firstPage) {
            swipeRefresh.setRefreshing(true);
        } else {
            paginationProgress.setVisibility(View.VISIBLE);
        }
        Call<PageDto<AuditDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getAuditLog(null, page, PAGE_SIZE, "createdAt,desc");
        activeCalls.add(call);
        call.enqueue(new Callback<PageDto<AuditDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<PageDto<AuditDto>> finished,
                    @NonNull Response<PageDto<AuditDto>> response
            ) {
                activeCalls.remove(finished);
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
                PageDto<AuditDto> result = response.body();
                if (result == null) {
                    showError(getString(R.string.entity_empty_response));
                    return;
                }
                List<AuditDto> events = result.content == null
                        ? Collections.emptyList()
                        : result.content;
                if (firstPage) {
                    adapter.replace(events, searchInput.getText().toString());
                } else {
                    adapter.append(events);
                }
                nextPage = result.number + 1;
                hasMorePages = nextPage < result.totalPages;
                updateEmptyState();
            }

            @Override
            public void onFailure(
                    @NonNull Call<PageDto<AuditDto>> finished,
                    @NonNull Throwable error
            ) {
                activeCalls.remove(finished);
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

    private void updateEmptyState() {
        boolean searching = !searchInput.getText().toString().trim().isEmpty();
        if (adapter.getItemCount() > 0) {
            emptyView.setVisibility(View.GONE);
        } else {
            emptyView.setText(!searching
                    ? R.string.audit_empty
                    : R.string.audit_no_search_results);
            emptyView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        }
        loadMoreButton.setVisibility(searching && adapter.getItemCount() == 0
                && hasMorePages && !isLoading
                ? View.VISIBLE
                : View.GONE);
    }

    private void cancelCalls() {
        for (Call<?> call : new ArrayList<>(activeCalls)) {
            call.cancel();
        }
        activeCalls.clear();
    }

    private boolean isUsable() {
        return !isFinishing() && !isDestroyed();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
