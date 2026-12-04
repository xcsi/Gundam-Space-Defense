package com.example.gundam.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/** The SQL queries for the leaderboard. Room checks them when the app is compiled. */
@Dao
public interface ScoreDao {

    @Insert
    long insert(ScoreRecord record);

    @Query("SELECT * FROM game_results ORDER BY score DESC, id ASC LIMIT 100")
    List<ScoreRecord> getTopScores();

    @Query("SELECT * FROM game_results WHERE difficulty = :difficulty ORDER BY score DESC, id ASC LIMIT 100")
    List<ScoreRecord> getTopScores(String difficulty);

    @Query("SELECT COALESCE(MAX(score), 0) FROM game_results")
    int getBestScore();

    @Query("DELETE FROM game_results WHERE id = :id")
    void deleteById(long id);
}
