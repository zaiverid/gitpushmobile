package com.gitpushmobile.model;

import com.google.gson.annotations.SerializedName;

public class FileContent {

    @SerializedName("name")
    private String name;

    @SerializedName("path")
    private String path;

    @SerializedName("sha")
    private String sha;

    @SerializedName("size")
    private long size;

    @SerializedName("type")
    private String type; // "file", "dir", "symlink"

    @SerializedName("content")
    private String content; // Base64 encoded

    @SerializedName("encoding")
    private String encoding;

    @SerializedName("html_url")
    private String htmlUrl;

    @SerializedName("download_url")
    private String downloadUrl;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getSha() {
        return sha;
    }

    public void setSha(String sha) {
        this.sha = sha;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean isDirectory() {
        return "dir".equalsIgnoreCase(type);
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getEncoding() {
        return encoding;
    }

    public void setEncoding(String encoding) {
        this.encoding = encoding;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public void setHtmlUrl(String htmlUrl) {
        this.htmlUrl = htmlUrl;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }

    public static class PutContentRequest {
        @SerializedName("message")
        private String message;

        @SerializedName("content")
        private String content;

        @SerializedName("branch")
        private String branch;

        @SerializedName("sha")
        private String sha;

        public PutContentRequest(String message, String content, String branch, String sha) {
            this.message = message;
            this.content = content;
            this.branch = branch;
            this.sha = sha;
        }
    }

    public static class PutContentResponse {
        @SerializedName("content")
        private FileContent content;

        @SerializedName("commit")
        private CommitSummary commit;

        public FileContent getContent() {
            return content;
        }

        public CommitSummary getCommit() {
            return commit;
        }
    }

    public static class CommitSummary {
        @SerializedName("sha")
        private String sha;

        @SerializedName("html_url")
        private String htmlUrl;

        @SerializedName("message")
        private String message;

        public String getSha() {
            return sha;
        }

        public String getHtmlUrl() {
            return htmlUrl;
        }

        public String getMessage() {
            return message;
        }
    }
}
