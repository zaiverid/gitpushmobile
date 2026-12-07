package com.gitpushmobile.push;

import com.gitpushmobile.model.FileItem;
import com.gitpushmobile.model.PushRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holds the ordered queue of files scheduled for committing & pushing to GitHub.
 */
public class PushQueue {

    private final List<PushRequest> requests = new ArrayList<>();

    public void setFiles(List<FileItem> items, String targetDirectory) {
        requests.clear();
        if (items != null) {
            for (FileItem item : items) {
                requests.add(new PushRequest(item, targetDirectory));
            }
        }
    }

    public void updateTargetDirectory(String targetDirectory) {
        for (PushRequest req : requests) {
            req.setTargetDirectory(targetDirectory);
        }
    }

    public List<PushRequest> getRequests() {
        return Collections.unmodifiableList(requests);
    }

    public List<PushRequest> getMutableRequests() {
        return requests;
    }

    public int size() {
        return requests.size();
    }

    public boolean isEmpty() {
        return requests.isEmpty();
    }
}
