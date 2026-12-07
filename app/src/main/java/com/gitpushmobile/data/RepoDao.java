package com.gitpushmobile.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.gitpushmobile.model.Repository;

import java.util.List;

@Dao
public interface RepoDao {

    @Query("SELECT * FROM repositories ORDER BY updatedAt DESC")
    LiveData<List<Repository>> observeAllRepos();

    @Query("SELECT * FROM repositories ORDER BY updatedAt DESC")
    List<Repository> getAllReposSync();

    @Query("SELECT * FROM repositories ORDER BY CASE WHEN lastAccessedAt > 0 THEN lastAccessedAt ELSE 0 END DESC, updatedAt DESC LIMIT 5")
    LiveData<List<Repository>> observeRecentRepos();

    @Query("UPDATE repositories SET lastAccessedAt = :timestamp WHERE id = :repoId")
    void markAccessed(long repoId, long timestamp);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<Repository> repos);

    @Query("DELETE FROM repositories")
    void clear();
}
