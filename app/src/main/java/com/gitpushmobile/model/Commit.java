package com.gitpushmobile.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import com.google.gson.annotations.SerializedName;

import java.util.List;

@Entity(tableName = "commits")
public class Commit {

    @PrimaryKey
    @NonNull
    @SerializedName("sha")
    private String sha = "";

    private String repoFullName;
    private String branchName;
    private String message;
    private String authorName;
    private String authorEmail;
    private String authorLogin;
    private String authorAvatarUrl;
    private String commitDate;

    @SerializedName("html_url")
    private String htmlUrl;

    @Ignore
    @SerializedName("commit")
    private CommitData commit;

    @Ignore
    @SerializedName("author")
    private AuthorUser author;

    @Ignore
    @SerializedName("stats")
    private CommitStats stats;

    @Ignore
    @SerializedName("files")
    private List<ChangedFile> files;

    public static class CommitData {
        @SerializedName("message")
        private String message;

        @SerializedName("author")
        private CommitAuthor author;

        public String getMessage() {
            return message;
        }

        public CommitAuthor getAuthor() {
            return author;
        }
    }

    public static class CommitAuthor {
        @SerializedName("name")
        private String name;

        @SerializedName("email")
        private String email;

        @SerializedName("date")
        private String date;

        public String getName() {
            return name;
        }

        public String getEmail() {
            return email;
        }

        public String getDate() {
            return date;
        }
    }

    public static class AuthorUser {
        @SerializedName("login")
        private String login;

        @SerializedName("avatar_url")
        private String avatarUrl;

        public String getLogin() {
            return login;
        }

        public String getAvatarUrl() {
            return avatarUrl;
        }
    }

    public static class CommitStats {
        @SerializedName("additions")
        private int additions;

        @SerializedName("deletions")
        private int deletions;

        @SerializedName("total")
        private int total;

        public int getAdditions() {
            return additions;
        }

        public int getDeletions() {
            return deletions;
        }

        public int getTotal() {
            return total;
        }
    }

    public static class ChangedFile {
        @SerializedName("filename")
        private String filename;

        @SerializedName("status")
        private String status;

        @SerializedName("additions")
        private int additions;

        @SerializedName("deletions")
        private int deletions;

        @SerializedName("patch")
        private String patch;

        public String getFilename() {
            return filename;
        }

        public String getStatus() {
            return status;
        }

        public int getAdditions() {
            return additions;
        }

        public int getDeletions() {
            return deletions;
        }

        public String getPatch() {
            return patch;
        }
    }

    public void flattenForCache(String repoFullName, String branchName) {
        this.repoFullName = repoFullName;
        this.branchName = branchName;
        if (commit != null) {
            this.message = commit.getMessage();
            if (commit.getAuthor() != null) {
                this.authorName = commit.getAuthor().getName();
                this.authorEmail = commit.getAuthor().getEmail();
                this.commitDate = commit.getAuthor().getDate();
            }
        }
        if (author != null) {
            this.authorLogin = author.getLogin();
            this.authorAvatarUrl = author.getAvatarUrl();
        }
    }

    @NonNull
    public String getSha() {
        return sha;
    }

    public void setSha(@NonNull String sha) {
        this.sha = sha;
    }

    public String getShortSha() {
        return sha.length() >= 7 ? sha.substring(0, 7) : sha;
    }

    public String getRepoFullName() {
        return repoFullName;
    }

    public void setRepoFullName(String repoFullName) {
        this.repoFullName = repoFullName;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getMessage() {
        if (message != null) return message;
        return commit != null ? commit.getMessage() : "";
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTitleLine() {
        String msg = getMessage();
        if (msg == null) return "";
        int idx = msg.indexOf('\n');
        return idx > 0 ? msg.substring(0, idx) : msg;
    }

    public String getAuthorName() {
        if (authorName != null) return authorName;
        return (commit != null && commit.getAuthor() != null) ? commit.getAuthor().getName() : "";
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getAuthorEmail() {
        if (authorEmail != null) return authorEmail;
        return (commit != null && commit.getAuthor() != null) ? commit.getAuthor().getEmail() : "";
    }

    public void setAuthorEmail(String authorEmail) {
        this.authorEmail = authorEmail;
    }

    public String getAuthorLogin() {
        if (authorLogin != null) return authorLogin;
        return author != null ? author.getLogin() : getAuthorName();
    }

    public void setAuthorLogin(String authorLogin) {
        this.authorLogin = authorLogin;
    }

    public String getAuthorAvatarUrl() {
        if (authorAvatarUrl != null) return authorAvatarUrl;
        return author != null ? author.getAvatarUrl() : null;
    }

    public void setAuthorAvatarUrl(String authorAvatarUrl) {
        this.authorAvatarUrl = authorAvatarUrl;
    }

    public String getCommitDate() {
        if (commitDate != null) return commitDate;
        return (commit != null && commit.getAuthor() != null) ? commit.getAuthor().getDate() : "";
    }

    public void setCommitDate(String commitDate) {
        this.commitDate = commitDate;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public void setHtmlUrl(String htmlUrl) {
        this.htmlUrl = htmlUrl;
    }

    public CommitData getCommit() {
        return commit;
    }

    public AuthorUser getAuthor() {
        return author;
    }

    public CommitStats getStats() {
        return stats;
    }

    public List<ChangedFile> getFiles() {
        return files;
    }
}
