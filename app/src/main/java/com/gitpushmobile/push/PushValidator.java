package com.gitpushmobile.push;

import com.gitpushmobile.model.FileItem;

import java.util.List;

/**
 * Validates push parameters and GitHub API file size constraints (max 25 MB).
 */
public class PushValidator {

    public static final long MAX_FILE_SIZE_BYTES = 25L * 1024L * 1024L;
    public static final long CHUNKED_THRESHOLD_BYTES = 1024L * 1024L;

    public static class ValidationResult {
        public final boolean valid;
        public final String errorType;
        public final String offendingFile;

        public ValidationResult(boolean valid, String errorType, String offendingFile) {
            this.valid = valid;
            this.errorType = errorType;
            this.offendingFile = offendingFile;
        }
    }

    public static ValidationResult validate(
            String repoFullName,
            String branch,
            String commitMessage,
            List<FileItem> files) {
        if (repoFullName == null || !repoFullName.contains("/")) {
            return new ValidationResult(false, "NO_REPO", null);
        }
        if (branch == null || branch.trim().isEmpty()) {
            return new ValidationResult(false, "NO_REPO", null);
        }
        if (commitMessage == null || commitMessage.trim().isEmpty()) {
            return new ValidationResult(false, "EMPTY_MESSAGE", null);
        }
        if (files == null || files.isEmpty()) {
            return new ValidationResult(false, "NO_FILES", null);
        }
        for (FileItem item : files) {
            if (item.getSize() > MAX_FILE_SIZE_BYTES) {
                return new ValidationResult(false, "FILE_TOO_LARGE", item.getName());
            }
        }
        return new ValidationResult(true, null, null);
    }

    public static boolean requiresChunkedUpload(FileItem item) {
        return item != null && item.getSize() > CHUNKED_THRESHOLD_BYTES;
    }
}
