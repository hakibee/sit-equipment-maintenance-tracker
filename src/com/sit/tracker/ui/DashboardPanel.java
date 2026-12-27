package com.sit.tracker.ui;

import com.sit.tracker.auth.AccessControl;
import com.sit.tracker.model.Permission;
import com.sit.tracker.auth.Session;
import com.sit.tracker.model.Asset;
import com.sit.tracker.model.AssetStatus;
import com.sit.tracker.model.MaintenancePlan;
import com.sit.tracker.model.Ticket;
import com.sit.tracker.model.TicketStatus;
import com.sit.tracker.service.ReportService;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Landing screen after login: role-aware statistic cards, the maintenance
 * plans due soon and recent activity (or the user's own tickets for roles
 * without audit access).
 */
public class DashboardPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter TS = Theme.FMT_TS;

    private final AppContext ctx;
    private final Session session;
    private final java.util.function.IntConsumer go;

    // 3-per-row grid: cards keep full width and wrap cleanly on any
    // window size (one row of six on wide screens, stacked when narrow)
    private final JPanel stats = new JPanel(new GridLayout(0, 3, 12, 8));
    private final JPanel leftCard = Theme.card();
    private final JPanel rightCard = Theme.card();

    public DashboardPanel(AppContext ctx, Session session, java.util.function.IntConsumer go) {
        this.ctx = ctx;
        this.session = session;
        this.go = go;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel north = new JPanel();
        north.setLayout(new javax.swing.BoxLayout(north, javax.swing.BoxLayout.Y_AXIS));
        north.setOpaque(false);
        north.add(Theme.header("Dashboard", welcomeLine()));

        JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        quick.setOpaque(false);
        if (AccessControl.can(session, Permission.REPORT_FAULT)) {
            JButton report = Theme.primaryButton("Report fault");
            report.addActionListener(e -> go.accept(2));
            quick.add(report);
        }
        if (AccessControl.can(session, Permission.VIEW_ASSETS)) {
            JButton browse = Theme.subtleButton("Browse assets");
            browse.addActionListener(e -> go.accept(1));
            quick.add(browse);
        }
        north.add(Box.createVerticalStrut(12));
        north.add(quick);
        north.add(Box.createVerticalStrut(4));
        add(north, BorderLayout.NORTH);

        // stat row takes its preferred height; the two list cards fill the rest
        stats.setOpaque(false);
        JPanel centerWrap = new JPanel(new BorderLayout(0, 14));
        centerWrap.setOpaque(false);
        centerWrap.add(stats, BorderLayout.NORTH);

        JPanel lower = new JPanel(new GridLayout(1, 2, 12, 12));
        lower.setOpaque(false);
        lower.add(leftCard);
        lower.add(rightCard);
        centerWrap.add(lower, BorderLayout.CENTER);
        add(centerWrap, BorderLayout.CENTER);
    }

    private String welcomeLine() {
        return "Welcome back, " + session.currentUser().getFullName()
                + " — signed in as " + session.currentUser().getRole().getLabel() + ".";
    }

    @Override
    public void refresh() {
        // ---- statistic cards, filtered by what this role may see
        stats.removeAll();
        List<Asset> assets = List.of();
        try {
            assets = ctx.assets().findAll(session);
        } catch (Exception ignored) {
            // not visible without permissions; counts stay at zero
        }
        long inService = assets.stream().filter(a -> a.getStatus() == AssetStatus.IN_SERVICE).count();
        long faulty = assets.stream().filter(a -> a.getStatus() == AssetStatus.FAULTY).count();

        stats.add(Theme.statCard(String.valueOf(assets.size()), "Assets in inventory", Theme.ACCENT));
        stats.add(Theme.statCard(String.valueOf(inService), "In service", Theme.SUCCESS));
        stats.add(Theme.statCard(String.valueOf(faulty), "Faulty", Theme.DANGER));

        ReportService reports = ctx.reports();
        stats.add(Theme.statCard(String.valueOf(reports.openTickets().size()), "Open fault tickets", Theme.WARN));

        if (AccessControl.can(session, Permission.VIEW_MAINTENANCE_SCHEDULE)) {
            stats.add(Theme.statCard(
                    String.valueOf(reports.overduePlans().size()),
                    "Overdue plans", Theme.DANGER));
        }
        if (AccessControl.can(session, Permission.VIEW_REPORTS)) {
            var mttr = reports.mttrHoursOverall();
            stats.add(Theme.statCard(
                    mttr.isPresent() ? String.format("%.1f h", mttr.getAsDouble() / 60.0) : "—",
                    mttr.isPresent() ? "MTTR (" + reports.resolvedTicketCount() + " resolved)"
                            : "Mean time to repair",
                    Theme.PURPLE));
        } else {
            try {
                stats.add(Theme.statCard(
                        String.valueOf(ctx.tickets().myTickets(session).size()),
                        "Tickets reported by you", Theme.PURPLE));
            } catch (Exception ignored) {
                // not visible without permissions; leave the row shorter
            }
        }
        stats.revalidate();
        stats.repaint();

        buildLeftCard();
        buildRightCard();
    }

    /** Left card: due-soon maintenance (planning roles) or own open tickets. */
    private void buildLeftCard() {
        leftCard.removeAll();
        leftCard.setLayout(new BorderLayout(0, 10));
        JLabel title = new JLabel(
                AccessControl.can(session, Permission.VIEW_MAINTENANCE_SCHEDULE)
                        ? "Maintenance due in the next 14 days"
                        : "My open fault tickets");
        title.setFont(Theme.H2);
        leftCard.add(title, BorderLayout.NORTH);

        JPanel list = new JPanel(new GridBagLayout());
        list.setBackground(Theme.CARD);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        c.insets = new Insets(3, 0, 3, 0);

        if (AccessControl.can(session, Permission.VIEW_MAINTENANCE_SCHEDULE)) {
            try {
                List<MaintenancePlan> due = ctx.maintenance().dueWithin(session, 14);
                if (due.isEmpty()) {
                    list.add(mutedLine("Nothing due in the next two weeks."), c);
                }
                for (MaintenancePlan p : due) {
                    long days = p.getNextDueDate().toEpochDay() - java.time.LocalDate.now().toEpochDay();
                    String state = days < 0 ? "Overdue " + (-days) + "d" : "Due in " + days + "d";
                    list.add(dueLine(p.getId(), assetName(p.getAssetId()), p.getTaskDescription(),
                            state, days < 0 ? Theme.DANGER : Theme.WARN), c);
                    c.gridy++;
                }
            } catch (Exception ignored) {
                // no permission
            }
        } else {
            try {
                List<Ticket> mine = ctx.tickets().myTickets(session).stream()
                        .filter(t -> t.getStatus() != TicketStatus.RESOLVED)
                        .toList();
                if (mine.isEmpty()) {
                    list.add(mutedLine("No open tickets reported by you."), c);
                }
                for (Ticket t : mine) {
                    list.add(dueLine(t.getId(), t.getAssetId(), t.getTitle(),
                            t.getStatus().getLabel(),
                            t.getStatus() == TicketStatus.RESOLVED ? Theme.SUCCESS : Theme.WARN), c);
                    c.gridy++;
                }
            } catch (Exception ignored) {
                // no permission
            }
        }
        leftCard.add(pinned(list), BorderLayout.CENTER);
        leftCard.revalidate();
        leftCard.repaint();
    }

    /** Right card: recent institute activity (audit) or recent own tickets. */
    private void buildRightCard() {
        rightCard.removeAll();
        rightCard.setLayout(new BorderLayout(0, 10));
        boolean auditVisible = AccessControl.can(session, Permission.VIEW_AUDIT_LOG);
        JLabel title = new JLabel(auditVisible ? "Recent activity" : "My recent tickets");
        title.setFont(Theme.H2);
        rightCard.add(title, BorderLayout.NORTH);

        JPanel list = new JPanel(new GridBagLayout());
        list.setBackground(Theme.CARD);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        c.insets = new Insets(3, 0, 3, 0);

        if (auditVisible) {
            ctx.audit().recentEntries(9).forEach(e -> {
                JLabel l = new JLabel("<html>" + dotFor(e.getAction())
                        + "<b>" + e.getTimestamp().format(TS)
                        + "</b>  " + esc(e.getActorId()) + " — " + esc(e.getAction())
                        + "  <font color='#6B7280'>" + esc(trim(e.getDetails(), 52)) + "</font></html>");
                l.setFont(Theme.BODY);
                list.add(l, c);
                c.gridy++;
            });
        } else {
            try {
                ctx.tickets().myTickets(session).stream().limit(6).forEach(t -> {
                    JLabel l = new JLabel("<html><b>" + t.getId() + "</b>  " + esc(t.getAssetId())
                            + " — " + esc(trim(t.getTitle(), 44))
                            + "  <font color='#6B7280'>" + t.getStatus().getLabel() + "</font></html>");
                    l.setFont(Theme.BODY);
                    list.add(l, c);
                    c.gridy++;
                });
            } catch (Exception ignored) {
                // no permission
            }
        }
        rightCard.add(pinned(list), BorderLayout.CENTER);
        rightCard.revalidate();
        rightCard.repaint();
    }


    /** Wraps a list so its rows sit at the top of a tall card. */
    private JPanel pinned(JPanel list) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(list, BorderLayout.NORTH);
        return p;
    }

    /** Colored status dot per audit action family (HTML span). */
    private String dotFor(String action) {
        String color;
        if (action.startsWith("LOGIN_SUCCESS")) {
            color = "#0E8A6D";
        } else if (action.startsWith("LOGIN_FAILED")) {
            color = "#B91C1C";
        } else if (action.contains("TICKET")) {
            color = "#B45309";
        } else if (action.contains("MAINTENANCE")) {
            color = "#1D4ED8";
        } else {
            color = "#6B7280";
        }
        return "<font color='" + color + "'>&#9679;</font> ";
    }

    // ---------------------------------------------------------------- helpers

    private JPanel dueLine(String id, String asset, String detail, String state, Color color) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBackground(Theme.CARD);
        JLabel left = new JLabel("<html><b>" + esc(id) + "</b>  " + esc(asset)
                + " — <font color='#6B7280'>" + esc(trim(detail, 40)) + "</font></html>");
        left.setFont(Theme.BODY);
        JLabel badge = Theme.pill(state, color,
                color == Theme.DANGER ? Theme.DANGER_BG : Theme.WARN_BG);
        badge.setPreferredSize(new Dimension(badge.getPreferredSize().width + 10, 22));
        row.add(left, BorderLayout.CENTER);
        row.add(badge, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        return row;
    }

    private JLabel mutedLine(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BODY);
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }

    private String assetName(String assetId) {
        return ctx.assets().findById(assetId)
                .map(a -> a.getId() + " · " + a.getName())
                .orElse(assetId);
    }

    private static String trim(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;");
    }
}
