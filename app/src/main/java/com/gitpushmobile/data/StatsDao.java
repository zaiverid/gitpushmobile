package com.gitpushmobile.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.gitpushmobile.model.LanguageStat;

import java.util.List;

@Dao
public interface StatsDao {

    @Query("SELECT * FROM language_stats ORDER BY rank ASC")
    LiveData<List<LanguageStat>> observeAllStats();

    @Query("SELECT * FROM language_stats ORDER BY rank ASC")
    List<LanguageStat> getAllStatsSync();

    @Query("SELECT * FROM language_stats ORDER BY rank ASC LIMIT 3")
    LiveData<List<LanguageStat>> observeTopThreeStats();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void replaceAll(List<LanguageStat> stats);

    @Query("DELETE FROM language_stats")
    void clear();
}
