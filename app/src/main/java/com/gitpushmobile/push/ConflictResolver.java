package com.gitpushmobile.push;

import com.gitpushmobile.model.PushRequest;

/**
 * Resolves remote file conflicts (overwrite, rename, or skip) interactively during push.
 */
public interface ConflictResolver {

    enum Action {
        OVERWRITE,
        RENAME,
        SKIP
    }

    class Resolution {
        public final Action action;
        public final String newFileName;
        public final boolean applyToRemaining;

        public Resolution(Action action, String newFileName, boolean applyToRemaining) {
            this.action = action;
            this.newFileName = newFileName;
            this.applyToRemaining = applyToRemaining;
        }
    }

    Resolution resolveConflict(PushRequest request, String branch);
}
