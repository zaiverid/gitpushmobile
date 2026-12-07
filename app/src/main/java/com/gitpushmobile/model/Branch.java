package com.gitpushmobile.model;

import com.google.gson.annotations.SerializedName;

public class Branch {

    @SerializedName("name")
    private String name;

    @SerializedName("protected")
    private boolean isProtected;

    @SerializedName("commit")
    private BranchCommit commit;

    public static class BranchCommit {
        @SerializedName("sha")
        private String sha;

        @SerializedName("url")
        private String url;

        public String getSha() {
            return sha;
        }

        public void setSha(String sha) {
            this.sha = sha;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isProtected() {
        return isProtected;
    }

    public void setProtected(boolean aProtected) {
        isProtected = aProtected;
    }

    public BranchCommit getCommit() {
        return commit;
    }

    public void setCommit(BranchCommit commit) {
        this.commit = commit;
    }
}
