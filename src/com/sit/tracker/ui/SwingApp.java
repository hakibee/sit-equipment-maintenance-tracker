package com.sit.tracker.ui;

import com.sit.tracker.auth.Session;

import javax.swing.SwingUtilities;

/**
 * Desktop application entry flow: show the login dialog; on success open the
 * main window. Logging out closes the window and returns to the login
 * screen; closing the login screen exits the application.
 */
public final class SwingApp {

    private final AppContext ctx;

    public SwingApp(AppContext ctx) {
        this.ctx = ctx;
    }

    public void start() {
        Theme.init();
        Session session = new LoginDialog(null, ctx).showDialog();
        if (session == null) {
            System.exit(0);
            return;
        }
        openSession(session);
    }

    private void openSession(Session session) {
        MainFrame frame = new MainFrame(ctx, session, this::backToLogin);
        frame.setVisible(true);
    }

    private void backToLogin() {
        SwingUtilities.invokeLater(() -> {
            Session next = new LoginDialog(null, ctx).showDialog();
            if (next == null) {
                System.exit(0);
            } else {
                openSession(next);
            }
        });
    }
}
