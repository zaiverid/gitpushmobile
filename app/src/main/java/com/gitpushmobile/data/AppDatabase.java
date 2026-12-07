package com.gitpushmobile.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.gitpushmobile.model.Commit;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.model.User;

@Database(
        entities = {User.class, Repository.class, Commit.class, LanguageStat.class},
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract UserDao userDao();

    public abstract RepoDao repoDao();

    public abstract CommitDao commitDao();

    public abstract StatsDao statsDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "gitpush_mobile_db")
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
