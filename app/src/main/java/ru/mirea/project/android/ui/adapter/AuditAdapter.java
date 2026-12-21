package ru.mirea.project.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ru.mirea.project.android.R;
import ru.mirea.project.android.model.AuditDto;
import ru.mirea.project.android.util.Formatters;

public final class AuditAdapter extends RecyclerView.Adapter<AuditAdapter.AuditViewHolder> {
    private final List<AuditDto> allEvents = new ArrayList<>();
    private final List<AuditDto> visibleEvents = new ArrayList<>();
    private String query = "";

    @NonNull
    @Override
    public AuditViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View item = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_audit, parent, false);
        return new AuditViewHolder(item);
    }

    @Override
    public void onBindViewHolder(@NonNull AuditViewHolder holder, int position) {
        holder.bind(visibleEvents.get(position));
    }

    @Override
    public int getItemCount() {
        return visibleEvents.size();
    }

    public void replace(List<AuditDto> events, @Nullable String searchQuery) {
        allEvents.clear();
        if (events != null) {
            allEvents.addAll(events);
        }
        setQuery(searchQuery);
    }

    public void append(List<AuditDto> events) {
        if (events == null || events.isEmpty()) {
            return;
        }
        allEvents.addAll(events);
        filter();
    }

    public void setQuery(@Nullable String value) {
        query = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        filter();
    }

    public int getLoadedCount() {
        return allEvents.size();
    }

    private void filter() {
        visibleEvents.clear();
        for (AuditDto event : allEvents) {
            if (matches(event)) {
                visibleEvents.add(event);
            }
        }
        notifyDataSetChanged();
    }

    private boolean matches(AuditDto event) {
        if (query.isEmpty()) {
            return true;
        }
        return includes(event.createdAt)
                || includes(event.userId)
                || includes(event.eventType)
                || includes(event.entityType)
                || includes(event.entityUuid)
                || includes(event.description)
                || includes(event.correlationId);
    }

    private boolean includes(@Nullable String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    final class AuditViewHolder extends RecyclerView.ViewHolder {
        private final TextView time;
        private final TextView user;
        private final TextView action;
        private final TextView entity;
        private final TextView description;

        AuditViewHolder(@NonNull View itemView) {
            super(itemView);
            time = itemView.findViewById(R.id.audit_time);
            user = itemView.findViewById(R.id.audit_user);
            action = itemView.findViewById(R.id.audit_action);
            entity = itemView.findViewById(R.id.audit_entity);
            description = itemView.findViewById(R.id.audit_description);
        }

        void bind(AuditDto event) {
            time.setText(itemView.getContext().getString(
                    R.string.audit_time_value,
                    Formatters.formatDateTime(event.createdAt)
            ));
            user.setText(itemView.getContext().getString(
                    R.string.audit_user_value,
                    valueOrUnknown(event.userId)
            ));
            action.setText(itemView.getContext().getString(
                    R.string.audit_action_value,
                    valueOrUnknown(event.eventType)
            ));
            entity.setText(itemView.getContext().getString(
                    R.string.audit_entity_value,
                    valueOrUnknown(event.entityType),
                    valueOrUnknown(event.entityUuid)
            ));
            description.setText(valueOrUnknown(event.description));
            description.setVisibility(event.description == null
                    || event.description.trim().isEmpty()
                    ? View.GONE
                    : View.VISIBLE);
        }

        private String valueOrUnknown(@Nullable String value) {
            return value == null || value.trim().isEmpty()
                    ? itemView.getContext().getString(R.string.entity_value_unknown)
                    : value;
        }
    }
}
