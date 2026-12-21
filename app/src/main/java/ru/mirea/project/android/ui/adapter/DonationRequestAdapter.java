package ru.mirea.project.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import ru.mirea.project.android.R;
import ru.mirea.project.android.model.DonationRequestDto;
import ru.mirea.project.android.util.Formatters;

public final class DonationRequestAdapter
        extends RecyclerView.Adapter<DonationRequestAdapter.ViewHolder> {
    public interface Listener {
        void onItemClick(DonationRequestDto item);

        void onSelectionChanged(Set<String> selectedIds);
    }

    private final Listener listener;
    private final List<DonationRequestDto> items = new ArrayList<>();
    private final Set<String> knownIds = new HashSet<>();
    private final Set<String> selectedIds = new LinkedHashSet<>();

    public DonationRequestAdapter(Listener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_donation_request, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DonationRequestDto item = items.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void replaceItems(List<DonationRequestDto> page) {
        items.clear();
        knownIds.clear();
        selectedIds.clear();
        if (page != null) {
            items.addAll(page);
            for (DonationRequestDto item : page) {
                if (item.id != null) {
                    knownIds.add(item.id);
                }
            }
        }
        notifyDataSetChanged();
        listener.onSelectionChanged(getSelectedIds());
    }

    public void appendItems(List<DonationRequestDto> page) {
        if (page == null || page.isEmpty()) {
            return;
        }
        int firstAdded = items.size();
        for (DonationRequestDto incoming : page) {
            if (incoming.id == null || knownIds.add(incoming.id)) {
                items.add(incoming);
            }
        }
        if (items.size() > firstAdded) {
            notifyItemRangeInserted(firstAdded, items.size() - firstAdded);
        }
    }

    public Set<String> getSelectedIds() {
        return new LinkedHashSet<>(selectedIds);
    }

    public void clearSelection() {
        selectedIds.clear();
        notifyDataSetChanged();
        listener.onSelectionChanged(getSelectedIds());
    }

    private void toggleSelection(DonationRequestDto item) {
        if (item.id == null) {
            return;
        }
        if (!selectedIds.add(item.id)) {
            selectedIds.remove(item.id);
        }
        notifyDataSetChanged();
        listener.onSelectionChanged(getSelectedIds());
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final TextView status;
        private final TextView bloodGroup;
        private final TextView volume;
        private final TextView urgent;
        private final TextView tags;
        private final TextView priority;
        private final CheckBox selected;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.donation_request_title);
            status = itemView.findViewById(R.id.donation_request_status);
            bloodGroup = itemView.findViewById(R.id.donation_request_blood_group);
            volume = itemView.findViewById(R.id.donation_request_volume);
            urgent = itemView.findViewById(R.id.donation_request_urgent);
            tags = itemView.findViewById(R.id.donation_request_tags);
            priority = itemView.findViewById(R.id.donation_request_priority);
            selected = itemView.findViewById(R.id.donation_request_selected);
        }

        void bind(DonationRequestDto item) {
            String heading = nonBlank(item.externalCode)
                    ? item.externalCode
                    : nonBlank(item.donorName) ? item.donorName : item.description;
            title.setText(nonBlank(heading)
                    ? heading
                    : itemView.getContext().getString(R.string.entity_title_unknown));
            status.setText(itemView.getContext().getString(
                    R.string.entity_status_value,
                    Formatters.formatStatus(item.status)
            ));
            bloodGroup.setText(itemView.getContext().getString(
                    R.string.entity_blood_group_value,
                    nonBlank(item.donorBloodGroup)
                            ? item.donorBloodGroup
                            : itemView.getContext().getString(R.string.entity_value_unknown)
            ));
            volume.setText(itemView.getContext().getString(
                    R.string.entity_volume_value,
                    Formatters.formatNumber(item.bloodVolumeGoal)
            ));
            urgent.setText(itemView.getContext().getString(
                    R.string.entity_urgent_value,
                    item.urgent
                            ? itemView.getContext().getString(R.string.entity_yes)
                            : itemView.getContext().getString(R.string.entity_no)
            ));
            tags.setText(itemView.getContext().getString(
                    R.string.entity_tags_value,
                    item.tags == null || item.tags.isEmpty()
                            ? itemView.getContext().getString(R.string.entity_value_unknown)
                            : String.join(", ", item.tags)
            ));
            priority.setText(itemView.getContext().getString(
                    R.string.entity_priority_value,
                    Formatters.formatStatus(item.calculatedPriority)
            ));

            selected.setOnCheckedChangeListener(null);
            selected.setChecked(item.id != null && selectedIds.contains(item.id));
            selected.setVisibility(selectedIds.isEmpty() ? View.GONE : View.VISIBLE);
            selected.setOnCheckedChangeListener((button, checked) -> {
                if (checked != selectedIds.contains(item.id)) {
                    toggleSelection(item);
                }
            });

            itemView.setOnClickListener(view -> {
                if (!selectedIds.isEmpty()) {
                    toggleSelection(item);
                } else {
                    listener.onItemClick(item);
                }
            });
            itemView.setOnLongClickListener(view -> {
                if (selectedIds.isEmpty() && item.id != null) {
                    selectedIds.add(item.id);
                    notifyDataSetChanged();
                    listener.onSelectionChanged(getSelectedIds());
                }
                return true;
            });
        }

        private boolean nonBlank(String value) {
            return value != null && !value.trim().isEmpty();
        }
    }
}
