package ru.mirea.project.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import ru.mirea.project.android.R;
import ru.mirea.project.android.model.NoteDto;
import ru.mirea.project.android.util.Formatters;

public final class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {
    public interface Listener {
        boolean canManageNote(NoteDto note);

        void onNoteClick(NoteDto note);

        void onNoteLongClick(NoteDto note);

        void onNoteDeleteClick(NoteDto note);
    }

    private final Listener listener;
    private final List<NoteDto> notes = new ArrayList<>();

    public NoteAdapter(Listener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View item = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(item);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        holder.bind(notes.get(position));
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    public void setNotes(List<NoteDto> values) {
        notes.clear();
        if (values != null) {
            notes.addAll(values);
        }
        notes.sort(Comparator
                .comparing((NoteDto note) -> !note.pinned)
                .thenComparing((NoteDto note) ->
                                note.createdAt == null ? "" : note.createdAt,
                        Comparator.reverseOrder()));
        notifyDataSetChanged();
    }

    final class NoteViewHolder extends RecyclerView.ViewHolder {
        private final TextView author;
        private final TextView time;
        private final TextView text;
        private final TextView pinned;
        private final Button delete;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            author = itemView.findViewById(R.id.note_author);
            time = itemView.findViewById(R.id.note_time);
            text = itemView.findViewById(R.id.note_text);
            pinned = itemView.findViewById(R.id.note_pinned);
            delete = itemView.findViewById(R.id.note_delete);
        }

        void bind(NoteDto note) {
            author.setText(note.authorName == null || note.authorName.trim().isEmpty()
                    ? itemView.getContext().getString(R.string.note_author_unknown)
                    : note.authorName);
            time.setText(Formatters.formatDateTime(note.createdAt));
            text.setText(note.text == null ? "" : note.text);
            pinned.setVisibility(note.pinned ? View.VISIBLE : View.GONE);
            delete.setVisibility(listener.canManageNote(note) ? View.VISIBLE : View.GONE);
            delete.setOnClickListener(view -> listener.onNoteDeleteClick(note));
            itemView.setOnClickListener(view -> listener.onNoteClick(note));
            itemView.setOnLongClickListener(view -> {
                listener.onNoteLongClick(note);
                return true;
            });
        }
    }
}
