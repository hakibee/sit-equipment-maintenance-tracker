package com.sit.tracker.ui;

/**
 * Implemented by the section screens so the main window can reload their
 * data every time the user navigates to them.
 */
public interface Refreshable {

    /** Reloads the section's content from the services. */
    void refresh();
}
