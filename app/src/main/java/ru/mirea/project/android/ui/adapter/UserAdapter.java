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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ru.mirea.project.android.R;
import ru.mirea.project.android.model.UserDto;

public final class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
    public interface Listener {
        void onEdit(UserDto user);

        void onActiveChanged(UserDto user, boolean active);

        void onResetPassword(UserDto user);
    }

    private final Listener listener;
    private final List<UserDto> users = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();

    public UserAdapter(Listener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View item = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(item);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        holder.bind(users.get(position));
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    public void replace(List<UserDto> values) {
        users.clear();
        ids.clear();
        append(values);
        notifyDataSetChanged();
    }

    public void append(List<UserDto> values) {
        if (values == null) {
            return;
        }
        for (UserDto user : values) {
            if (user != null && (user.id == null || ids.add(user.id))) {
                users.add(user);
            }
        }
        notifyDataSetChanged();
    }

    public void updateUser(UserDto updated) {
        if (updated == null) {
            return;
        }
        for (int i = 0; i < users.size(); i++) {
            if (updated.id != null && updated.id.equals(users.get(i).id)) {
                users.set(i, updated);
                notifyItemChanged(i);
                return;
            }
        }
    }

    final class UserViewHolder extends RecyclerView.ViewHolder {
        private final TextView name;
        private final TextView username;
        private final TextView roles;
        private final TextView temporaryPassword;
        private final Switch active;
        private final Button edit;
        private final Button resetPassword;

        UserViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.user_name);
            username = itemView.findViewById(R.id.user_username);
            roles = itemView.findViewById(R.id.user_roles);
            temporaryPassword = itemView.findViewById(R.id.user_temporary_password);
            active = itemView.findViewById(R.id.user_active);
            edit = itemView.findViewById(R.id.user_edit);
            resetPassword = itemView.findViewById(R.id.user_reset_password);
        }

        void bind(UserDto user) {
            name.setText(user.fullName == null || user.fullName.trim().isEmpty()
                    ? itemView.getContext().getString(R.string.user_unknown_name)
                    : user.fullName);
            username.setText(user.username == null ? "" : user.username);
            roles.setText(formatRoles(user.roles));
            temporaryPassword.setVisibility(user.temporaryPassword ? View.VISIBLE : View.GONE);
            active.setOnCheckedChangeListener(null);
            active.setChecked(user.active);
            active.setOnCheckedChangeListener((button, checked) -> {
                if (checked != user.active) {
                    listener.onActiveChanged(user, checked);
                }
            });
            edit.setOnClickListener(view -> listener.onEdit(user));
            resetPassword.setOnClickListener(view -> listener.onResetPassword(user));
        }

        private String formatRoles(Set<String> values) {
            if (values == null || values.isEmpty()) {
                return itemView.getContext().getString(R.string.role_unknown);
            }
            List<String> labels = new ArrayList<>();
            for (String role : values) {
                if ("ROLE_ADMIN".equals(role)) {
                    labels.add(itemView.getContext().getString(R.string.role_admin));
                } else if ("ROLE_EDITOR".equals(role)) {
                    labels.add(itemView.getContext().getString(R.string.role_editor));
                } else if ("ROLE_DONOR".equals(role)) {
                    labels.add(itemView.getContext().getString(R.string.role_donor));
                } else {
                    labels.add(role);
                }
            }
            return String.join(", ", labels);
        }
    }
}
