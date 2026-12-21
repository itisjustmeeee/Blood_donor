package ru.mirea.project.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.R;
import ru.mirea.project.android.model.BloodGroupDto;
import ru.mirea.project.android.model.BloodGroupRequest;
import ru.mirea.project.android.model.TagDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;
import ru.mirea.project.android.ui.adapter.DictionaryAdapter;

public final class DictionaryActivity extends AppCompatActivity
        implements DictionaryAdapter.Listener {
    static final String EXTRA_TYPE = "dictionary.type";
    static final String EXTRA_ID = "dictionary.id";
    static final String TYPE_BLOOD_GROUP = "blood_group";
    static final String TYPE_TAG = "tag";

    private Spinner typeSpinner;
    private Button createButton;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recycler;
    private TextView emptyView;
    private DictionaryAdapter adapter;
    private boolean isAdmin;
    private boolean refreshOnResume;
    private Call<?> activeCall;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dictionary);
        isAdmin = SessionManager.getInstance(getApplicationContext()).hasRole("ADMIN");
        typeSpinner = findViewById(R.id.dictionary_type);
        createButton = findViewById(R.id.dictionary_create);
        swipeRefresh = findViewById(R.id.dictionary_swipe_refresh);
        recycler = findViewById(R.id.dictionary_recycler);
        emptyView = findViewById(R.id.dictionary_empty);
        createButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);

        adapter = new DictionaryAdapter(this, isAdmin);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        swipeRefresh.setOnRefreshListener(this::loadEntries);
        createButton.setOnClickListener(view -> openForm(null));
        typeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(
                    AdapterView<?> parent,
                    View view,
                    int position,
                    long id
            ) {
                loadEntries();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                adapter.setEntries(new ArrayList<>());
                emptyView.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (refreshOnResume) {
            refreshOnResume = false;
            loadEntries();
        }
    }

    @Override
    protected void onDestroy() {
        if (activeCall != null) {
            activeCall.cancel();
            activeCall = null;
        }
        super.onDestroy();
    }

    @Override
    public void onEdit(DictionaryAdapter.Entry entry) {
        if (!isAdmin) {
            return;
        }
        openForm(entry.id);
    }

    @Override
    public void onEnabledChanged(DictionaryAdapter.Entry entry, boolean enabled) {
        if (!isAdmin || entry.type != DictionaryAdapter.EntryType.BLOOD_GROUP) {
            loadEntries();
            return;
        }
        Call<List<BloodGroupDto>> call = ApiClient.getInstance(getApplicationContext())
                .getApi().getBloodGroups(null);
        execute(call, new Callback<List<BloodGroupDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<List<BloodGroupDto>> finished,
                    @NonNull Response<List<BloodGroupDto>> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                    loadEntries();
                    return;
                }
                BloodGroupDto current = findBloodGroup(response.body(), entry.id);
                if (current == null) {
                    showError(getString(R.string.dictionary_entry_missing));
                    loadEntries();
                    return;
                }
                BloodGroupRequest update = new BloodGroupRequest();
                update.code = current.code;
                update.name = current.name;
                update.enabled = enabled;
                Call<BloodGroupDto> updateCall = ApiClient.getInstance(getApplicationContext())
                        .getApi().updateBloodGroup(null, current.id, update);
                execute(updateCall, new Callback<BloodGroupDto>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<BloodGroupDto> updateFinished,
                            @NonNull Response<BloodGroupDto> updateResponse
                    ) {
                        if (!isUsable()) {
                            return;
                        }
                        if (!updateResponse.isSuccessful()) {
                            showError(NetworkErrorHandler.fromResponse(updateResponse)
                                    .getMessage());
                        }
                        loadEntries();
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<BloodGroupDto> updateFinished,
                            @NonNull Throwable error
                    ) {
                        if (!updateFinished.isCanceled() && isUsable()) {
                            showError(NetworkErrorHandler.fromException(error).getMessage());
                            loadEntries();
                        }
                    }
                });
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<BloodGroupDto>> finished,
                    @NonNull Throwable error
            ) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                    loadEntries();
                }
            }
        });
    }

    @Override
    public void onDelete(DictionaryAdapter.Entry entry) {
        if (!isAdmin || entry.type != DictionaryAdapter.EntryType.TAG) {
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.dictionary_delete_confirm, entry.title))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.dictionary_delete, (dialog, which) -> deleteTag(entry))
                .show();
    }

    private void openForm(@Nullable String id) {
        if (!isAdmin) {
            return;
        }
        Intent intent = new Intent(this, DictionaryFormActivity.class);
        intent.putExtra(EXTRA_TYPE, selectedType());
        if (id != null) {
            intent.putExtra(EXTRA_ID, id);
        }
        refreshOnResume = true;
        startActivity(intent);
    }

    private void loadEntries() {
        if (!isUsable()) {
            return;
        }
        if (activeCall != null) {
            activeCall.cancel();
        }
        swipeRefresh.setRefreshing(true);
        if (TYPE_BLOOD_GROUP.equals(selectedType())) {
            Call<List<BloodGroupDto>> call = ApiClient.getInstance(getApplicationContext())
                    .getApi().getBloodGroups(null);
            execute(call, new Callback<List<BloodGroupDto>>() {
                @Override
                public void onResponse(
                        @NonNull Call<List<BloodGroupDto>> finished,
                        @NonNull Response<List<BloodGroupDto>> response
                ) {
                    if (!isUsable()) {
                        return;
                    }
                    stopRefreshing();
                    if (!response.isSuccessful()) {
                        showError(NetworkErrorHandler.fromResponse(response).getMessage());
                        return;
                    }
                    List<DictionaryAdapter.Entry> entries = new ArrayList<>();
                    if (response.body() != null) {
                        for (BloodGroupDto group : response.body()) {
                            if (group != null) {
                                entries.add(new DictionaryAdapter.Entry(
                                        DictionaryAdapter.EntryType.BLOOD_GROUP,
                                        group.id,
                                        group.code,
                                        getString(
                                                R.string.dictionary_group_description,
                                                group.name,
                                                group.enabled
                                                        ? getString(R.string.dictionary_enabled_state)
                                                        : getString(R.string.dictionary_disabled_state)
                                        ),
                                        group.enabled
                                ));
                            }
                        }
                    }
                    renderEntries(entries);
                }

                @Override
                public void onFailure(
                        @NonNull Call<List<BloodGroupDto>> finished,
                        @NonNull Throwable error
                ) {
                    if (!finished.isCanceled() && isUsable()) {
                        stopRefreshing();
                        showError(NetworkErrorHandler.fromException(error).getMessage());
                    }
                }
            });
        } else {
            Call<List<TagDto>> call = ApiClient.getInstance(getApplicationContext())
                    .getApi().getTags(null);
            execute(call, new Callback<List<TagDto>>() {
                @Override
                public void onResponse(
                        @NonNull Call<List<TagDto>> finished,
                        @NonNull Response<List<TagDto>> response
                ) {
                    if (!isUsable()) {
                        return;
                    }
                    stopRefreshing();
                    if (!response.isSuccessful()) {
                        showError(NetworkErrorHandler.fromResponse(response).getMessage());
                        return;
                    }
                    List<DictionaryAdapter.Entry> entries = new ArrayList<>();
                    if (response.body() != null) {
                        for (TagDto tag : response.body()) {
                            if (tag != null) {
                                entries.add(new DictionaryAdapter.Entry(
                                        DictionaryAdapter.EntryType.TAG,
                                        tag.id,
                                        tag.name,
                                        getString(R.string.dictionary_tag_description),
                                        true
                                ));
                            }
                        }
                    }
                    renderEntries(entries);
                }

                @Override
                public void onFailure(
                        @NonNull Call<List<TagDto>> finished,
                        @NonNull Throwable error
                ) {
                    if (!finished.isCanceled() && isUsable()) {
                        stopRefreshing();
                        showError(NetworkErrorHandler.fromException(error).getMessage());
                    }
                }
            });
        }
    }

    private void deleteTag(DictionaryAdapter.Entry entry) {
        Call<Void> call = ApiClient.getInstance(getApplicationContext())
                .getApi().deleteTag(null, entry.id);
        execute(call, new Callback<Void>() {
            @Override
            public void onResponse(
                    @NonNull Call<Void> finished,
                    @NonNull Response<Void> response
            ) {
                if (!isUsable()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    showError(NetworkErrorHandler.fromResponse(response).getMessage());
                }
                loadEntries();
            }

            @Override
            public void onFailure(@NonNull Call<Void> finished, @NonNull Throwable error) {
                if (!finished.isCanceled() && isUsable()) {
                    showError(NetworkErrorHandler.fromException(error).getMessage());
                    loadEntries();
                }
            }
        });
    }

    @Nullable
    private BloodGroupDto findBloodGroup(
            @Nullable List<BloodGroupDto> groups,
            @Nullable String id
    ) {
        if (groups == null || id == null) {
            return null;
        }
        for (BloodGroupDto group : groups) {
            if (group != null && id.equals(group.id)) {
                return group;
            }
        }
        return null;
    }

    private void renderEntries(List<DictionaryAdapter.Entry> entries) {
        adapter.setEntries(entries);
        emptyView.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String selectedType() {
        return typeSpinner.getSelectedItemPosition() == 0
                ? TYPE_BLOOD_GROUP
                : TYPE_TAG;
    }

    private <T> void execute(Call<T> call, Callback<T> callback) {
        activeCall = call;
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> finished, @NonNull Response<T> response) {
                if (activeCall == finished) {
                    activeCall = null;
                }
                callback.onResponse(finished, response);
            }

            @Override
            public void onFailure(@NonNull Call<T> finished, @NonNull Throwable error) {
                if (activeCall == finished) {
                    activeCall = null;
                }
                callback.onFailure(finished, error);
            }
        });
    }

    private void stopRefreshing() {
        swipeRefresh.setRefreshing(false);
    }

    private boolean isUsable() {
        return !isFinishing() && !isDestroyed();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
