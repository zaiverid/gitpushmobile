package com.gitpushmobile.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.gitpushmobile.model.Commit;

import java.util.List;

@Dao
public interface CommitDao {

    @Query("SELECT * FROM commits WHERE repoFullName = :repoFullName AND branchName = :branchName ORDER BY commitDate DESC")
    List<Commit> getCommitsForRepoSync(String repoFullName, String branchName);

    @Query("SELECT COUNT(*) FROM commits")
    LiveData<Integer> observeTotalCommitCount();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<Commit> commits);

    @Query("DELETE FROM commits WHERE repoFullName = :repoFullName")
    void deleteForRepo(String repoFullName);

    @Query("DELETE FROM commits")
    void clear();
}
