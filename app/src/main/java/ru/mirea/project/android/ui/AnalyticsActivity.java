package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.AnalyticsBloodGroupDto;
import ru.mirea.project.android.model.AnalyticsSummaryDto;
import ru.mirea.project.android.model.AnalyticsTagDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.util.Formatters;

public final class AnalyticsActivity extends AppCompatActivity {
    private SwipeRefreshLayout swipeRefreshLayout;
    private TextView totalView;
    private TextView activeArchivedView;
    private TextView urgentCountView;
    private TextView averageVolumeView;
    private LinearLayout urgencyRows;
    private LinearLayout bloodGroupRows;
    private LinearLayout tagRows;
    private LinearLayout statusRows;
    private LinearLayout priorityRows;
    private final List<Call<?>> activeCalls = new ArrayList<>();
    private int loadGeneration;
    private int pendingRequests;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        swipeRefreshLayout = findViewById(R.id.analytics_swipe_refresh);
        totalView = findViewById(R.id.analytics_total);
        activeArchivedView = findViewById(R.id.analytics_active_archived);
        urgentCountView = findViewById(R.id.analytics_urgent_count);
        averageVolumeView = findViewById(R.id.analytics_average_volume);
        urgencyRows = findViewById(R.id.analytics_urgency_rows);
        bloodGroupRows = findViewById(R.id.analytics_blood_group_rows);
        tagRows = findViewById(R.id.analytics_tag_rows);
        statusRows = findViewById(R.id.analytics_status_rows);
        priorityRows = findViewById(R.id.analytics_priority_rows);

        swipeRefreshLayout.setOnRefreshListener(this::loadAnalytics);
        loadAnalytics();
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : activeCalls) {
            call.cancel();
        }
        activeCalls.clear();
        super.onDestroy();
    }

    private void loadAnalytics() {
        cancelActiveCalls();
        int generation = ++loadGeneration;
        pendingRequests = 3;
        swipeRefreshLayout.setRefreshing(true);

        Call<AnalyticsSummaryDto> summaryCall = ApiClient
                .getInstance(getApplicationContext())
                .getApi()
                .getAnalyticsSummary(null);
        activeCalls.add(summaryCall);
        summaryCall.enqueue(new Callback<AnalyticsSummaryDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<AnalyticsSummaryDto> call,
                    @NonNull Response<AnalyticsSummaryDto> response
            ) {
                if (!isCurrentLoad(generation)) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                } else if (response.body() == null) {
                    showError(getString(R.string.analytics_empty_response));
                } else {
                    renderSummary(response.body());
                }
                finishRequest(generation);
            }

            @Override
            public void onFailure(
                    @NonNull Call<AnalyticsSummaryDto> call,
                    @NonNull Throwable throwable
            ) {
                if (!call.isCanceled() && isCurrentLoad(generation)) {
                    showError(NetworkErrorHandler.fromException(throwable).getMessage());
                    finishRequest(generation);
                }
            }
        });

        Call<List<AnalyticsBloodGroupDto>> bloodGroupsCall = ApiClient
                .getInstance(getApplicationContext())
                .getApi()
                .getAnalyticsByBloodGroup(null);
        activeCalls.add(bloodGroupsCall);
        bloodGroupsCall.enqueue(new Callback<List<AnalyticsBloodGroupDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<AnalyticsBloodGroupDto>> call,
                    @NonNull Response<List<AnalyticsBloodGroupDto>> response
            ) {
                if (!isCurrentLoad(generation)) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                } else if (response.body() == null) {
                    showError(getString(R.string.analytics_empty_response));
                } else {
                    renderBloodGroups(response.body());
                }
                finishRequest(generation);
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<AnalyticsBloodGroupDto>> call,
                    @NonNull Throwable throwable
            ) {
                if (!call.isCanceled() && isCurrentLoad(generation)) {
                    showError(NetworkErrorHandler.fromException(throwable).getMessage());
                    finishRequest(generation);
                }
            }
        });

        Call<List<AnalyticsTagDto>> tagsCall = ApiClient
                .getInstance(getApplicationContext())
                .getApi()
                .getAnalyticsByTag(null);
        activeCalls.add(tagsCall);
        tagsCall.enqueue(new Callback<List<AnalyticsTagDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<AnalyticsTagDto>> call,
                    @NonNull Response<List<AnalyticsTagDto>> response
            ) {
                if (!isCurrentLoad(generation)) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                } else if (response.body() == null) {
                    showError(getString(R.string.analytics_empty_response));
                } else {
                    renderTags(response.body());
                }
                finishRequest(generation);
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<AnalyticsTagDto>> call,
                    @NonNull Throwable throwable
            ) {
                if (!call.isCanceled() && isCurrentLoad(generation)) {
                    showError(NetworkErrorHandler.fromException(throwable).getMessage());
                    finishRequest(generation);
                }
            }
        });
    }

    private boolean isCurrentLoad(int generation) {
        return generation == loadGeneration && !isFinishing() && !isDestroyed();
    }

    private void cancelActiveCalls() {
        for (Call<?> call : activeCalls) {
            call.cancel();
        }
        activeCalls.clear();
    }

    private void finishRequest(int generation) {
        if (generation == loadGeneration && --pendingRequests == 0) {
            swipeRefreshLayout.setRefreshing(false);
            activeCalls.clear();
        }
    }

    private void renderSummary(AnalyticsSummaryDto summary) {
        totalView.setText(Formatters.formatNumber(summary.total));
        activeArchivedView.setText(getString(
                R.string.analytics_active_archived_value,
                Formatters.formatNumber(summary.active),
                Formatters.formatNumber(summary.archived)
        ));
        urgentCountView.setText(getString(
                R.string.analytics_urgent_count_value,
                Formatters.formatNumber(summary.urgentCount)
        ));
        averageVolumeView.setText(getString(
                R.string.analytics_average_volume_value,
                Formatters.formatNumber(summary.averageBloodVolumeGoal)
        ));
        renderMap(urgencyRows, summary.byUrgency, MapKind.URGENCY);
        renderMap(statusRows, summary.byStatus, MapKind.STATUS);
        renderMap(priorityRows, summary.byCalculatedPriority, MapKind.PRIORITY);
    }

    private void renderBloodGroups(List<AnalyticsBloodGroupDto> groups) {
        bloodGroupRows.removeAllViews();
        if (groups.isEmpty()) {
            addEmptyRow(bloodGroupRows);
            return;
        }
        for (AnalyticsBloodGroupDto group : groups) {
            String label = group.code == null ? "" : group.code;
            if (group.name != null && !group.name.trim().isEmpty()) {
                label = label.isEmpty() ? group.name : label + " — " + group.name;
            }
            addRow(bloodGroupRows, label, Formatters.formatNumber(group.requestCount));
        }
    }

    private void renderTags(List<AnalyticsTagDto> tags) {
        tagRows.removeAllViews();
        if (tags.isEmpty()) {
            addEmptyRow(tagRows);
            return;
        }
        for (AnalyticsTagDto tag : tags) {
            addRow(tagRows, tag.tag, Formatters.formatNumber(tag.requestCount));
        }
    }

    private void renderMap(LinearLayout container, Map<String, Long> values, MapKind kind) {
        container.removeAllViews();
        if (values == null || values.isEmpty()) {
            addEmptyRow(container);
            return;
        }

        List<Map.Entry<String, Long>> rows = new ArrayList<>(values.entrySet());
        Collections.sort(rows, Comparator.comparing(entry ->
                entry.getKey() == null ? "" : entry.getKey()
        ));
        for (Map.Entry<String, Long> entry : rows) {
            String label = entry.getKey();
            if (kind == MapKind.URGENCY || kind == MapKind.STATUS || kind == MapKind.PRIORITY) {
                label = Formatters.formatStatus(label);
            }
            addRow(container, label, Formatters.formatNumber(entry.getValue()));
        }
    }

    private void addEmptyRow(LinearLayout container) {
        TextView empty = new TextView(this);
        empty.setText(R.string.analytics_no_data);
        empty.setPadding(0, 8, 0, 4);
        container.addView(empty);
    }

    private void addRow(LinearLayout container, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView labelView = new TextView(this);
        labelView.setText(label == null || label.trim().isEmpty()
                ? getString(R.string.analytics_unknown_value)
                : label);
        labelView.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));
        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setGravity(Gravity.END);

        row.addView(labelView);
        row.addView(valueView);
        container.addView(row);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private enum MapKind {
        URGENCY,
        STATUS,
        PRIORITY
    }
}
