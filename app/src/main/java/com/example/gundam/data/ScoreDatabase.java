package com.example.gundam.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * The single Room database of the app (file "gundam_scores.db").
 * Version 2 is the schema used since v2.9, so existing scores are kept.
 */
@Database(entities = {ScoreRecord.class}, version = 2, exportSchema = false)
public abstract class ScoreDatabase extends RoomDatabase {

    private static final String FILE_NAME = "gundam_scores.db";
    private static volatile ScoreDatabase instance;

    /**
     * Version 1 (plain SQLiteOpenHelper) already had these columns. The
     * migration only makes sure the table and index exist, so no score is lost.
     */
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS game_results ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "player_name TEXT, score INTEGER NOT NULL, level_reached INTEGER NOT NULL, "
                    + "difficulty TEXT, played_at TEXT DEFAULT (datetime('now','localtime')))");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_game_results_score ON game_results (score DESC)");
        }
    };

    public abstract ScoreDao scoreDao();

    public static ScoreDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (ScoreDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(), ScoreDatabase.class, FILE_NAME)
                            .addMigrations(MIGRATION_1_2)
                            .build();
                }
            }
        }
        return instance;
    }
}
