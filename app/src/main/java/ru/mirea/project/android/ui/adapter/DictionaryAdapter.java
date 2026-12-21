package ru.mirea.project.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.project.android.R;

public final class DictionaryAdapter
        extends RecyclerView.Adapter<DictionaryAdapter.EntryViewHolder> {
    public enum EntryType {
        BLOOD_GROUP,
        TAG
    }

    public static final class Entry {
        public final EntryType type;
        public final String id;
        public final String title;
        public final String subtitle;
        public final boolean enabled;

        public Entry(
                EntryType type,
                String id,
                String title,
                String subtitle,
                boolean enabled
        ) {
            this.type = type;
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.enabled = enabled;
        }
    }

    public interface Listener {
        void onEdit(Entry entry);

        void onEnabledChanged(Entry entry, boolean enabled);

        void onDelete(Entry entry);
    }

    private final Listener listener;
    private final boolean admin;
    private final List<Entry> entries = new ArrayList<>();

    public DictionaryAdapter(Listener listener, boolean admin) {
        this.listener = listener;
        this.admin = admin;
    }

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View item = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_dictionary, parent, false);
        return new EntryViewHolder(item);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {
        holder.bind(entries.get(position));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    public void setEntries(List<Entry> values) {
        entries.clear();
        if (values != null) {
            entries.addAll(values);
        }
        notifyDataSetChanged();
    }

    final class EntryViewHolder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final TextView subtitle;
        private final Switch enabled;
        private final Button edit;
        private final Button delete;

        EntryViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.dictionary_entry_title);
            subtitle = itemView.findViewById(R.id.dictionary_entry_subtitle);
            enabled = itemView.findViewById(R.id.dictionary_entry_enabled);
            edit = itemView.findViewById(R.id.dictionary_entry_edit);
            delete = itemView.findViewById(R.id.dictionary_entry_delete);
        }

        void bind(Entry entry) {
            title.setText(entry.title);
            subtitle.setText(entry.subtitle);
            boolean isBloodGroup = entry.type == EntryType.BLOOD_GROUP;
            enabled.setVisibility(admin && isBloodGroup ? View.VISIBLE : View.GONE);
            enabled.setOnCheckedChangeListener(null);
            enabled.setChecked(entry.enabled);
            enabled.setOnCheckedChangeListener((button, checked) -> {
                if (checked != entry.enabled) {
                    listener.onEnabledChanged(entry, checked);
                }
            });
            edit.setVisibility(admin ? View.VISIBLE : View.GONE);
            edit.setOnClickListener(view -> listener.onEdit(entry));
            delete.setVisibility(admin && entry.type == EntryType.TAG
                    ? View.VISIBLE
                    : View.GONE);
            delete.setOnClickListener(view -> listener.onDelete(entry));
        }
    }
}
