package com.gitpushmobile.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.gitpushmobile.model.User;

@Dao
public interface UserDao {

    @Query("SELECT * FROM users LIMIT 1")
    LiveData<User> observeCurrentUser();

    @Query("SELECT * FROM users LIMIT 1")
    User getCurrentUserSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertUser(User user);

    @Query("DELETE FROM users")
    void clear();
}
