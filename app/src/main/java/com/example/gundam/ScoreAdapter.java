package com.example.gundam;

import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.gundam.data.ScoreRecord;

import java.util.ArrayList;
import java.util.List;

/** Turns ScoreRecord rows into leaderboard views for the RecyclerView (Lab 9). */
public class ScoreAdapter extends RecyclerView.Adapter<ScoreAdapter.RowHolder> {

    /** The activity is told which record was long-pressed, before its context menu opens. */
    public interface OnRecordPressedListener {
        void onRecordPressed(ScoreRecord record);
    }

    private static final int[] RANK_COLORS = {0xFFFFC23D, 0xFFD9E3EE, 0xFFE09A5B};

    private final List<ScoreRecord> records = new ArrayList<>();
    private final OnRecordPressedListener listener;

    public ScoreAdapter(OnRecordPressedListener listener) {
        this.listener = listener;
    }

    public void setRecords(List<ScoreRecord> newRecords) {
        records.clear();
        records.addAll(newRecords);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_score, parent, false);
        return new RowHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull RowHolder holder, int position) {
        ScoreRecord record = records.get(position);
        holder.rank.setText(String.valueOf(position + 1));
        holder.rank.setTextColor(position < RANK_COLORS.length ? RANK_COLORS[position] : 0xFFA7B6D6);
        holder.name.setText(record.playerName);
        holder.details.setText(holder.itemView.getContext().getString(
                R.string.record_details, record.levelReached, record.difficulty, record.playedAt));
        holder.score.setText(String.valueOf(record.score));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onRecordPressed(record);
            return false; // false lets Android open the context menu as well
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class RowHolder extends RecyclerView.ViewHolder implements View.OnCreateContextMenuListener {
        final TextView rank;
        final TextView name;
        final TextView details;
        final TextView score;

        RowHolder(View row) {
            super(row);
            rank = row.findViewById(R.id.text_rank);
            name = row.findViewById(R.id.text_name);
            details = row.findViewById(R.id.text_details);
            score = row.findViewById(R.id.text_score);
            row.setOnCreateContextMenuListener(this);
        }

        @Override
        public void onCreateContextMenu(ContextMenu menu, View view, ContextMenu.ContextMenuInfo info) {
            menu.add(0, R.id.action_share_record, 0, R.string.menu_share_record);
            menu.add(0, R.id.action_delete_record, 1, R.string.menu_delete_record);
        }
    }
}
