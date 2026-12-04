package com.example.gundam;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.gundam.data.ScoreDao;
import com.example.gundam.data.ScoreDatabase;
import com.example.gundam.data.ScoreRecord;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Local leaderboard from the Room database, shown in a RecyclerView (Lab 9).
 * A popup menu filters by difficulty; a context menu shares or deletes a row (Lab 6).
 */
public class LeaderboardActivity extends AppCompatActivity {

    private static final String STATE_FILTER = "filter";

    private final ExecutorService databaseThread = Executors.newSingleThreadExecutor();
    private final Handler mainThread = new Handler(Looper.getMainLooper());
    private ScoreAdapter adapter;
    private View emptyState;
    private Button filterButton;
    private String filter; // null means all difficulties
    private ScoreRecord pressedRecord;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenUtils.enterImmersive(this);
        setContentView(R.layout.activity_leaderboard);
        ScreenUtils.padForCutout(findViewById(R.id.content));
        ((TextView) findViewById(R.id.header_title)).setText(R.string.leaderboard);
        findViewById(R.id.button_back).setOnClickListener(v -> finish());

        emptyState = findViewById(R.id.empty_state);
        filterButton = findViewById(R.id.button_filter);
        filterButton.setOnClickListener(this::showFilterMenu);
        if (savedInstanceState != null) {
            filter = savedInstanceState.getString(STATE_FILTER);
        }

        RecyclerView list = findViewById(R.id.list_scores);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScoreAdapter(record -> pressedRecord = record);
        list.setAdapter(adapter);
        loadScores();
    }

    // ------------------------------------------------------------- loading

    private void loadScores() {
        filterButton.setText(getString(R.string.filter_label, filter == null ? getString(R.string.filter_all) : filter));
        String selected = filter;
        databaseThread.execute(() -> {
            ScoreDao dao = ScoreDatabase.getInstance(getApplicationContext()).scoreDao();
            List<ScoreRecord> records = selected == null ? dao.getTopScores() : dao.getTopScores(selected);
            mainThread.post(() -> showScores(records));
        });
    }

    private void showScores(List<ScoreRecord> records) {
        if (isDestroyed()) {
            return;
        }
        adapter.setRecords(records);
        emptyState.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // -------------------------------------------------------------- filter

    private void showFilterMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_filter, popup.getMenu());
        popup.setOnMenuItemClickListener(this::onFilterSelected);
        popup.show();
    }

    private boolean onFilterSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.filter_easy) {
            filter = getString(R.string.easy);
        } else if (id == R.id.filter_normal) {
            filter = getString(R.string.normal);
        } else if (id == R.id.filter_hard) {
            filter = getString(R.string.hard);
        } else {
            filter = null;
        }
        loadScores();
        return true;
    }

    // -------------------------------------------------------- context menu

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        if (pressedRecord == null) {
            return super.onContextItemSelected(item);
        }
        if (item.getItemId() == R.id.action_share_record) {
            shareRecord(pressedRecord);
            return true;
        }
        if (item.getItemId() == R.id.action_delete_record) {
            confirmDelete(pressedRecord);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    private void shareRecord(ScoreRecord record) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text, record.score, record.levelReached, record.difficulty));
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
    }

    /** Deleting cannot be undone, so the player confirms first. */
    private void confirmDelete(ScoreRecord record) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, record.playerName, record.score))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteRecord(record))
                .show();
    }

    private void deleteRecord(ScoreRecord record) {
        databaseThread.execute(() -> {
            ScoreDatabase.getInstance(getApplicationContext()).scoreDao().deleteById(record.id);
            mainThread.post(() -> {
                Toast.makeText(this, R.string.record_deleted, Toast.LENGTH_SHORT).show();
                loadScores();
            });
        });
    }

    // ----------------------------------------------------------- lifecycle

    @Override
    protected void onResume() {
        super.onResume();
        ScreenUtils.enterImmersive(this);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_FILTER, filter);
    }

    @Override
    protected void onDestroy() {
        databaseThread.shutdown();
        super.onDestroy();
    }
}
