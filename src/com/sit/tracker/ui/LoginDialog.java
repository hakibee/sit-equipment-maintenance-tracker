package com.sit.tracker.ui;

import com.sit.tracker.auth.AccessDeniedException;
import com.sit.tracker.auth.Session;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/**
 * The desktop login screen. Modal; returns the authenticated session or
 * {@code null} when the user closes the dialog (exit).
 */
public class LoginDialog extends JDialog {

    private final AppContext ctx;
    private Session session; // set on success, null = exit

    public LoginDialog(Window owner, AppContext ctx) {
        super(owner, "Sign in - SIT Equipment Maintenance Tracker", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(false);
        Theme.escCloses(this);
        build();
        pack();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD);

        // ---- brand header
        JPanel brand = new JPanel();
        brand.setBackground(Theme.SIDEBAR);
        brand.setLayout(new GridBagLayout());
        JLabel logo = new JLabel("SIT");
        logo.setFont(Theme.STAT);
        logo.setForeground(Theme.ON_ACCENT);
        logo.setOpaque(true);
        logo.setBackground(Theme.ACCENT);
        logo.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel title = new JLabel("SIT Equipment Maintenance Tracker");
        title.setFont(Theme.H2);
        title.setForeground(Theme.TEXT_ON_DARK);
        JLabel sub = new JLabel("Shaggar Institute of Technology");
        sub.setFont(Theme.SMALL);
        sub.setForeground(Theme.TEXT_ON_DARK_MUTED);

        JPanel titleBox = new JPanel(new GridBagLayout());
        titleBox.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 0;
        g.anchor = GridBagConstraints.WEST;
        titleBox.add(title, g);
        g.gridy = 1;
        titleBox.add(sub, g);

        g = new GridBagConstraints();
        g.gridx = 0;
        g.insets = new Insets(24, 28, 24, 16);
        brand.add(logo, g);
        g.gridx = 1;
        brand.add(titleBox, g);
        root.add(brand, BorderLayout.NORTH);

        // ---- form
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(22, 34, 6, 34));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 4, 0);

        form.add(new JLabel("Username"), c);
        JTextField user = new JTextField(18);
        user.setFont(Theme.BODY);
        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        form.add(user, c);

        c.gridy = 2;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        form.add(Box.createVerticalStrut(8), c);

        c.gridy = 3;
        c.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Password"), c);
        JPasswordField pass = new JPasswordField(18);
        pass.setFont(Theme.BODY);
        c.gridy = 4;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        form.add(pass, c);

        JLabel error = new JLabel(" ");
        error.setFont(Theme.SMALL);
        error.setForeground(Theme.DANGER);
        c.gridy = 5;
        form.add(error, c);

        JButton login = Theme.primaryButton("Sign in");
        login.addActionListener(e -> {
            try {
                session = ctx.auth().login(user.getText().trim(), new String(pass.getPassword()));
                dispose();
            } catch (AccessDeniedException ex) {
                error.setText(ex.getMessage());
                pass.selectAll();
                pass.requestFocusInWindow();
            }
        });
        // Enter-submit dropped: Nimbus default-button state paints over the theme

        JButton exit = Theme.subtleButton("Exit");
        exit.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(Theme.CARD);
        buttons.add(exit);
        buttons.add(login);
        c.gridy = 6;
        c.insets = new Insets(12, 0, 4, 0);
        form.add(buttons, c);
        root.add(form, BorderLayout.CENTER);

        // ---- demo accounts
        JPanel demo = new JPanel(new GridBagLayout());
        demo.setBackground(new Color(0xE9F7F3));
        demo.setBorder(BorderFactory.createEmptyBorder(10, 34, 12, 34));
        GridBagConstraints d = new GridBagConstraints();
        d.gridx = 0;
        d.anchor = GridBagConstraints.WEST;
        JLabel hint = new JLabel("Demo accounts  —  admin / admin123   ·   tech1 / tech123   ·   user1 / user123");
        hint.setFont(Theme.SMALL);
        hint.setForeground(Theme.TEXT_MUTED);
        demo.add(hint, d);
        root.add(demo, BorderLayout.SOUTH);

        setContentPane(root);
        setPreferredSize(new Dimension(460, getPreferredSize().height));
    }

    /** Opens the dialog modally; @return the session, or null to exit. */
    public Session showDialog() {
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return session;
    }
}
