package com.gitpushmobile.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class PushRequest {

    public enum Status {
        PENDING,
        UPLOADING,
        SUCCESS,
        SKIPPED,
        FAILED
    }

    private final FileItem fileItem;
    private String targetFileName;
    private String targetDirectory;
    private Status status = Status.PENDING;
    private int progressPercent = 0;
    private String errorMessage;
    private String commitSha;
    private String commitHtmlUrl;

    public PushRequest(FileItem fileItem, String targetDirectory) {
        this.fileItem = fileItem;
        this.targetFileName = fileItem.getName();
        this.targetDirectory = targetDirectory != null ? targetDirectory.trim() : "";
    }

    public FileItem getFileItem() {
        return fileItem;
    }

    public String getTargetFileName() {
        return targetFileName;
    }

    public void setTargetFileName(String targetFileName) {
        this.targetFileName = targetFileName;
    }

    public String getTargetDirectory() {
        return targetDirectory;
    }

    public void setTargetDirectory(String targetDirectory) {
        this.targetDirectory = targetDirectory != null ? targetDirectory.trim() : "";
    }

    public String getFullRepoPath() {
        String cleanDir = targetDirectory;
        while (cleanDir.startsWith("/")) {
            cleanDir = cleanDir.substring(1);
        }
        while (cleanDir.endsWith("/")) {
            cleanDir = cleanDir.substring(0, cleanDir.length() - 1);
        }
        return cleanDir.isEmpty() ? targetFileName : cleanDir + "/" + targetFileName;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public int getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(int progressPercent) {
        this.progressPercent = progressPercent;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getCommitSha() {
        return commitSha;
    }

    public void setCommitSha(String commitSha) {
        this.commitSha = commitSha;
    }

    public String getCommitHtmlUrl() {
        return commitHtmlUrl;
    }

    public void setCommitHtmlUrl(String commitHtmlUrl) {
        this.commitHtmlUrl = commitHtmlUrl;
    }

    // Git Data API POJOs for chunked >1MB blob uploads

    public static class GitBlobRequest {
        @SerializedName("content")
        public final String content;

        @SerializedName("encoding")
        public final String encoding;

        public GitBlobRequest(String base64Content) {
            this.content = base64Content;
            this.encoding = "base64";
        }
    }

    public static class GitBlobResponse {
        @SerializedName("sha")
        public String sha;

        @SerializedName("url")
        public String url;
    }

    public static class GitRefResponse {
        @SerializedName("ref")
        public String ref;

        @SerializedName("object")
        public RefObject object;

        public static class RefObject {
            @SerializedName("sha")
            public String sha;
        }
    }

    public static class GitCommitResponse {
        @SerializedName("sha")
        public String sha;

        @SerializedName("html_url")
        public String htmlUrl;

        @SerializedName("tree")
        public TreeRef tree;

        public static class TreeRef {
            @SerializedName("sha")
            public String sha;
        }
    }

    public static class GitTreeRequest {
        @SerializedName("base_tree")
        public final String baseTree;

        @SerializedName("tree")
        public final List<TreeEntry> tree;

        public GitTreeRequest(String baseTree, List<TreeEntry> tree) {
            this.baseTree = baseTree;
            this.tree = tree;
        }

        public static class TreeEntry {
            @SerializedName("path")
            public final String path;

            @SerializedName("mode")
            public final String mode = "100644";

            @SerializedName("type")
            public final String type = "blob";

            @SerializedName("sha")
            public final String sha;

            public TreeEntry(String path, String sha) {
                this.path = path;
                this.sha = sha;
            }
        }
    }

    public static class GitTreeResponse {
        @SerializedName("sha")
        public String sha;
    }

    public static class GitCommitRequest {
        @SerializedName("message")
        public final String message;

        @SerializedName("tree")
        public final String tree;

        @SerializedName("parents")
        public final List<String> parents;

        public GitCommitRequest(String message, String tree, List<String> parents) {
            this.message = message;
            this.tree = tree;
            this.parents = parents;
        }
    }

    public static class GitRefUpdateRequest {
        @SerializedName("sha")
        public final String sha;

        @SerializedName("force")
        public final boolean force = false;

        public GitRefUpdateRequest(String sha) {
            this.sha = sha;
        }
    }
}
