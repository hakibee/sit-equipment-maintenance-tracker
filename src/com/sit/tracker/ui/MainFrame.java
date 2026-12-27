package com.sit.tracker.ui;

import com.sit.tracker.Main;
import com.sit.tracker.auth.AccessControl;
import com.sit.tracker.model.Permission;
import com.sit.tracker.auth.Session;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Main application window: a dark navigation rail on the left (sections
 * filtered by the user's role), the section screens on the right, and the
 * logged-in user's card with a logout button at the bottom of the rail.
 */
public class MainFrame extends JFrame {

    private final AppContext ctx;
    private final Session session;
    private final Runnable onLogout;

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navPanel = new JPanel();
    private final java.util.List<NavEntry> nav = new java.util.ArrayList<>();

    private record NavEntry(String title, JPanel panel, JButton button) {}

    public MainFrame(AppContext ctx, Session session, Runnable onLogout) {
        this.ctx = ctx;
        this.session = session;
        this.onLogout = onLogout;

        applyTitle(null);
        setIconImages(IconFactory.appIcons());
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                confirmExit();
            }
        });
        // Open small and centered, fitted to whatever screen we run on:
        // never larger than 90% of the usable area (taskbar respected).
        java.awt.GraphicsConfiguration gc = getGraphicsConfiguration();
        java.awt.Rectangle screenBounds = gc.getBounds();
        java.awt.Insets taskbar = getToolkit().getScreenInsets(gc);
        int usableW = screenBounds.width - taskbar.left - taskbar.right;
        int usableH = screenBounds.height - taskbar.top - taskbar.bottom;
        int w = Math.min(980, (int) (usableW * 0.9));
        int h = Math.min(620, (int) (usableH * 0.9));
        setSize(w, h);
        // freely resizable: floors at 760x520 (less on tiny screens)
        // and the tables, lists and cards reflow in their scroll panes
        setMinimumSize(new Dimension(Math.min(760, w), Math.min(520, h)));
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        buildSections();
        showSection(0);
    }

    private void applyTitle(String section) {
        setTitle("SIT Equipment Maintenance Tracker — "
                + session.currentUser().getDisplayName()
                + (section == null ? "" : " · " + section));
    }

    // ---------------------------------------------------------------- sidebar

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(232, 0));
        sidebar.setBackground(Theme.SIDEBAR);

        // brand
        JPanel brand = new JPanel(new GridBagLayout());
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(22, 18, 18, 14));
        JLabel logo = new JLabel(IconFactory.tile(40, 10));
        JLabel brandText = new JLabel("<html>Equipment<br>Maintenance</html>");
        brandText.setFont(Theme.H3);
        brandText.setForeground(Theme.TEXT_ON_DARK);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.insets = new Insets(0, 0, 0, 10);
        brand.add(logo, g);
        g.gridx = 1;
        brand.add(brandText, g);
        sidebar.add(brand, BorderLayout.NORTH);

        // navigation buttons
        navPanel.setOpaque(false);
        navPanel.setLayout(new javax.swing.BoxLayout(navPanel, javax.swing.BoxLayout.Y_AXIS));
        navPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        sidebar.add(navPanel, BorderLayout.CENTER);

        // user card + logout
        JPanel userCard = new JPanel(new GridBagLayout());
        userCard.setOpaque(false);
        userCard.setBorder(BorderFactory.createEmptyBorder(10, 16, 18, 16));
        JLabel avatar = new JLabel(initials(session.currentUser().getFullName()));
        avatar.setFont(Theme.H3);
        avatar.setForeground(Theme.ON_ACCENT);
        avatar.setOpaque(true);
        avatar.setBackground(Theme.ACCENT);
        avatar.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(38, 38));
        JLabel name = new JLabel(session.currentUser().getFullName());
        name.setFont(Theme.BODY_BOLD);
        name.setForeground(Theme.TEXT_ON_DARK);
        JLabel role = new JLabel(session.currentUser().getRole().getLabel());
        role.setFont(Theme.SMALL);
        role.setForeground(Theme.TEXT_ON_DARK_MUTED);

        g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 0;
        g.insets = new Insets(0, 0, 0, 10);
        userCard.add(avatar, g);
        g.gridx = 1;
        g.anchor = GridBagConstraints.WEST;
        userCard.add(name, g);
        g.gridy = 1;
        userCard.add(role, g);

        JButton logout = new JButton("Log out");
        logout.setForeground(Theme.TEXT_ON_DARK);
        logout.setFont(Theme.BODY);
        logout.setOpaque(false);
        logout.setBorderPainted(false);
        logout.setHorizontalAlignment(SwingConstants.LEFT);
        logout.addActionListener(e -> confirmLogout());
        g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 2;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(10, 0, 0, 0);
        userCard.add(logout, g);

        JButton about = new JButton("About");
        about.setForeground(Theme.TEXT_ON_DARK_MUTED);
        about.setFont(Theme.SMALL);
        about.setOpaque(false);
        about.setBorderPainted(false);
        about.setHorizontalAlignment(SwingConstants.LEFT);
        about.addActionListener(e -> showAbout());
        g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 3;
        g.gridwidth = 2;
        g.anchor = GridBagConstraints.WEST;
        userCard.add(about, g);
        sidebar.add(userCard, BorderLayout.SOUTH);

        return sidebar;
    }

    private String initials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- sections

    private void buildSections() {
        register("Dashboard", new DashboardPanel(ctx, session, this::showSection), null);
        register("Assets", new AssetsPanel(ctx, session), Permission.VIEW_ASSETS);
        register("Fault Tickets", new TicketsPanel(ctx, session), Permission.REPORT_FAULT);
        register("Maintenance", new MaintenancePanel(ctx, session), Permission.VIEW_MAINTENANCE_SCHEDULE);
        register("Reports", new ReportsPanel(ctx, session), Permission.VIEW_REPORTS);
        register("Audit Log", new AuditPanel(ctx, session), Permission.VIEW_AUDIT_LOG);
        register("Users", new UsersPanel(ctx, session), Permission.MANAGE_USERS);

        // Ctrl/Cmd+1..N jumps straight to a section
        javax.swing.JRootPane rp = getRootPane();
        for (int i = 1; i <= nav.size(); i++) {
            final int idx = i - 1;
            String key = "goto-section-" + i;
            rp.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_0 + i,
                            java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                            key);
            rp.getActionMap().put(key, new javax.swing.AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    showSection(idx);
                }
            });
        }
    }

    private void register(String title, JPanel panel, Permission required) {
        if (required != null && !AccessControl.can(session, required)) {
            return; // role filter: the section does not exist for this user
        }
        content.add(panel, title);
        JButton button = navButton(title);
        final int index = nav.size();
        button.addActionListener(e -> showSection(index));
        navPanel.add(button);
        navPanel.add(Box.createVerticalStrut(6));
        nav.add(new NavEntry(title, panel, button));
    }

    private JButton navButton(String title) {
        JButton b = new JButton(title);
        b.setFont(Theme.BODY);
        b.setForeground(Theme.TEXT_ON_DARK);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setOpaque(true);
        b.setBackground(Theme.SIDEBAR);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (b.getBackground() != Theme.SIDEBAR_ACTIVE) {
                    b.setBackground(Theme.SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (b.getBackground() != Theme.SIDEBAR_ACTIVE) {
                    b.setBackground(Theme.SIDEBAR);
                }
            }
        });
        return b;
    }

    /** Shows section {@code index}, highlighting its nav button. */
    public void showSection(int index) {
        NavEntry entry = nav.get(index);
        applyTitle(entry.title());
        for (NavEntry n : nav) {
            JButton b = n.button();
            boolean active = n == entry;
            b.setBackground(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR);
            b.setBorderPainted(true);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 4, 0, 0,
                            active ? Theme.ACCENT : Theme.SIDEBAR),
                    BorderFactory.createEmptyBorder(11, 10, 11, 14)));
        }
        if (entry.panel() instanceof Refreshable r) {
            r.refresh();
        }
        cards.show(content, entry.title());
    }

    /** Section title by index, for the UI test harness. */
    public String sectionTitle(int index) {
        return nav.get(index).title();
    }

    /** Number of visible sections (after role filtering). */
    public int sectionCount() {
        return nav.size();
    }

    // ---------------------------------------------------------------- exit / logout

    private void confirmLogout() {
        int rc = JOptionPane.showConfirmDialog(this,
                "Log out of the tracker?", "Log out", JOptionPane.OK_CANCEL_OPTION);
        if (rc == JOptionPane.OK_OPTION) {
            ctx.auth().logout(session);
            dispose();
            onLogout.run();
        }
    }

    private void showAbout() {
        JOptionPane.showMessageDialog(this,
                "SIT Equipment Maintenance Tracker " + Main.VERSION
                        + "\nShaggar Institute of Technology — Facilities Department\n\n"
                        + "Java Swing desktop application.\n"
                        + "Typeface: Space Grotesk (SIL OFL 1.1).",
                "About", JOptionPane.INFORMATION_MESSAGE);
    }

    private void confirmExit() {
        int rc = JOptionPane.showConfirmDialog(this,
                "All demo data lives in memory and will be lost.\nQuit the application?",
                "Exit", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (rc == JOptionPane.OK_OPTION) {
            System.exit(0);
        }
    }
}
