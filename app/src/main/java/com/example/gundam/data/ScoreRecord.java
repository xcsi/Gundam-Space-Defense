package com.example.gundam.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * One finished game, stored as one row of the "game_results" table.
 * The table and column names are kept from version 2.9 so saved scores survive the update.
 */
@Entity(tableName = "game_results",
        indices = {@Index(value = {"score"}, name = "idx_game_results_score", orders = {Index.Order.DESC})})
public class ScoreRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "player_name")
    public String playerName;

    public int score;

    @ColumnInfo(name = "level_reached")
    public int levelReached;

    public String difficulty;

    @ColumnInfo(name = "played_at", defaultValue = "(datetime('now','localtime'))")
    public String playedAt;

    public ScoreRecord() {
    }

    /** Convenience constructor for new results; Room itself uses the empty one. */
    @Ignore
    public ScoreRecord(String playerName, int score, int levelReached, String difficulty, String playedAt) {
        this.playerName = playerName;
        this.score = score;
        this.levelReached = levelReached;
        this.difficulty = difficulty;
        this.playedAt = playedAt;
    }
}
