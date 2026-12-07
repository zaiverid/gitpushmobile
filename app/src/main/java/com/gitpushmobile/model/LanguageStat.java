package com.gitpushmobile.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "language_stats")
public class LanguageStat {

    @PrimaryKey
    @NonNull
    private String language = "";

    private long bytes;
    private double percentage;
    private int rank;
    private int colorInt;

    @Ignore
    private int iconResId;

    public LanguageStat() {
    }

    @Ignore
    public LanguageStat(@NonNull String language, long bytes, double percentage, int rank, int colorInt, int iconResId) {
        this.language = language;
        this.bytes = bytes;
        this.percentage = percentage;
        this.rank = rank;
        this.colorInt = colorInt;
        this.iconResId = iconResId;
    }

    @NonNull
    public String getLanguage() {
        return language;
    }

    public void setLanguage(@NonNull String language) {
        this.language = language;
    }

    public long getBytes() {
        return bytes;
    }

    public void setBytes(long bytes) {
        this.bytes = bytes;
    }

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public int getColorInt() {
        return colorInt;
    }

    public void setColorInt(int colorInt) {
        this.colorInt = colorInt;
    }

    public int getIconResId() {
        return iconResId;
    }

    public void setIconResId(int iconResId) {
        this.iconResId = iconResId;
    }
}
