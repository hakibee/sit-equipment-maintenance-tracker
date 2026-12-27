package com.sit.tracker.ui;

import com.sit.tracker.auth.AccessControl;
import com.sit.tracker.model.Permission;
import com.sit.tracker.auth.Session;
import com.sit.tracker.model.Asset;
import com.sit.tracker.model.Ticket;
import com.sit.tracker.model.TicketStatus;
import com.sit.tracker.model.Urgency;
import com.sit.tracker.service.TicketService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Fault-report screen: ticket table with visibility filters, a report-fault
 * form and a ticket workbench dialog (assignment, guarded lifecycle
 * transitions, notes). Action buttons are hidden when the role lacks the
 * permission; the services enforce the same rules again underneath.
 */
public class TicketsPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AppContext ctx;
    private final Session session;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Asset", "Urgency", "Title", "Status", "SLA", "Notes",
                    "Assigned to", "Reported by", "Created"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final javax.swing.JLabel countLabel = new javax.swing.JLabel();
    private final JComboBox<String> filter = new JComboBox<>();

    public TicketsPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        add(Theme.header("Fault tickets",
                "Report faults, assign technicians and work tickets to resolution."), BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        if (AccessControl.can(session, Permission.REPORT_FAULT)) {
            JButton report = Theme.primaryButton("Report fault");
            report.addActionListener(e -> reportFaultDialog());
            actions.add(report);
        }
        JButton work = Theme.subtleButton("Work on ticket");
        work.addActionListener(e -> workTicketDialog());
        actions.add(work);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filterBox.setOpaque(false);
        JLabel fLabel = new JLabel("Show:");
        fLabel.setFont(Theme.BODY);
        fLabel.setForeground(Theme.TEXT_MUTED);
        filterBox.add(fLabel);
        if (AccessControl.can(session, Permission.VIEW_ALL_TICKETS)) {
            filter.addItem("All tickets");
            filter.addItem("Open only");
            filter.addItem("Reported by me");
        } else {
            filter.addItem("Reported by me");
            filter.setEnabled(false);
        }
        filter.addActionListener(e -> rebuild());
        filterBox.add(filter);
        toolbar.add(actions, BorderLayout.WEST);
        toolbar.add(filterBox, BorderLayout.EAST);
        JPanel north = new JPanel();
        north.setLayout(new javax.swing.BoxLayout(north, javax.swing.BoxLayout.Y_AXIS));
        north.setOpaque(false);
        north.add(toolbar);
        countLabel.setFont(Theme.SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        countLabel.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 0));
        north.add(countLabel);
        add(north, BorderLayout.NORTH);

        Theme.styleTable(table);
        Theme.columnWidths(table, 80, 85, 95, 180, 115, 105, 70, 130, 120, 140);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.setRenderer(table, Theme.pillRenderer());
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        rebuild();
    }

    private void rebuild() {
        List<Ticket> all;
        try {
            if (AccessControl.can(session, Permission.VIEW_ALL_TICKETS)) {
                all = ctx.tickets().allTickets(session);
            } else {
                all = ctx.tickets().myTickets(session);
            }
        } catch (Exception e) {
            all = List.of();
        }

        String f = (String) filter.getSelectedItem();
        List<Ticket> visible = all;
        if ("Open only".equals(f)) {
            visible = all.stream().filter(t -> t.getStatus() != TicketStatus.RESOLVED).toList();
        } else if ("Reported by me".equals(f)) {
            String me = session.currentUser().getId();
            visible = all.stream().filter(t -> t.getReportedById().equals(me)).toList();
        }

        model.setRowCount(0);
        for (Ticket t : visible) {
            model.addRow(new Object[] {
                    t.getId(), t.getAssetId(), t.getUrgency().getLabel(), t.getTitle(),
                    t.getStatus().getLabel(), slaLine(t), noteCount(t),
                    displayName(t.getAssignedToId()),
                    displayName(t.getReportedById()), t.getCreatedAt().format(TS)});
        }
        countLabel.setText("Showing " + visible.size() + " of "
                + all.size() + " tickets");
    }

    /** Number of working-history entries that are user notes. */
    private int noteCount(Ticket t) {
        return (int) t.getHistory().stream().filter(h -> h.contains("Note (")).count();
    }

    /** Response-time SLA line (delegates to the shared TicketSla helper). */
    private String slaLine(Ticket t) {
        return com.sit.tracker.service.TicketSla.line(t);
    }

    private String displayName(String userId) {
        if (userId == null) {
            return "—";
        }
        return ctx.auth().findById(userId).map(u -> u.getFullName()).orElse(userId);
    }

    private Ticket selectedTicket() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a ticket in the table first.",
                    "No selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        String id = (String) model.getValueAt(table.convertRowIndexToModel(row), 0);
        try {
            return ctx.tickets().viewTicket(session, id);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Not allowed",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    // ---------------------------------------------------------------- report fault

    private void reportFaultDialog() {
        JComboBox<Asset> assets = new JComboBox<>();
        Theme.assetRenderer(assets);
        try {
            for (Asset a : ctx.assets().findAll(session)) {
                if (a.getStatus() != com.sit.tracker.model.AssetStatus.RETIRED) {
                    assets.addItem(a);
                }
            }
        } catch (Exception ignored) {
            // no assets
        }
        JComboBox<Urgency> urgency = new JComboBox<>(Urgency.values());
        Theme.labeledEnumRenderer(urgency);
        JTextField title = new JTextField();
        JTextArea description = new JTextArea(4, 24);

        FormDialog dialog = new FormDialog(swingWindow(), "Report a fault") {
            @Override
            protected void save() throws Exception {
                Asset asset = (Asset) assets.getSelectedItem();
                if (asset == null) {
                    throw new IllegalArgumentException("No asset available.");
                }
                Ticket t = ctx.tickets().reportFault(session, asset.getId(),
                        (Urgency) urgency.getSelectedItem(),
                        title.getText(), description.getText());
                JOptionPane.showMessageDialog(this,
                        "Ticket " + t.getId() + " created (Reported).\n"
                                + "Asset " + asset.getId() + " was flagged as Faulty.",
                        "Fault reported", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            }
        };
        dialog.addField("Asset *", assets);
        dialog.addField("Urgency *", urgency);
        dialog.addField("Short title *", title);
        dialog.addArea("Description *", description);
        dialog.showDialog();
    }

    // ---------------------------------------------------------------- workbench

    private void workTicketDialog() {
        Ticket ticket = selectedTicket();
        if (ticket == null) {
            return;
        }
        new TicketWorkDialog(ticket).showDialog();
        refresh();
    }

    /**
     * Modal ticket workbench: summary and history on the left, role-filtered
     * actions (assign, status transitions, notes) on the right.
     */
    private final class TicketWorkDialog extends JDialog {

        private Ticket ticket;
        private final JLabel statusBadge = new JLabel();
        private final JTextArea historyArea = new JTextArea();
        private final JPanel actions = new JPanel();

        TicketWorkDialog(Ticket ticket) {
            super(swingWindow(), "Ticket workbench — " + ticket.getId(),
                    Dialog.ModalityType.APPLICATION_MODAL);
            this.ticket = ticket;
            setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            Theme.escCloses(this);
            setLayout(new BorderLayout());

            JPanel sheet = new JPanel(new BorderLayout(20, 0));
            sheet.setBackground(Theme.CARD);
            sheet.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

            // ---- left: summary + history
            JPanel left = new JPanel(new BorderLayout(0, 12));
            left.setOpaque(false);

            JPanel headline = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            headline.setOpaque(false);
            JLabel assetLine = new JLabel(ticket.getId() + " · " + assetLine());
            assetLine.setFont(Theme.H1);
            statusBadge.setFont(Theme.BODY_BOLD);
            styleBadge();
            headline.add(assetLine);
            headline.add(statusBadge);
            left.add(headline, BorderLayout.NORTH);

            JPanel facts = new JPanel(new GridBagLayout());
            facts.setOpaque(false);
            addFact(facts, 0, "Urgency", ticket.getUrgency().getLabel()
                    + " (target response: " + ticket.getUrgency().getTargetResponseHours() + " h)");
            addFact(facts, 1, "Title", ticket.getTitle());
            addFact(facts, 2, "Reported", ticket.getCreatedAt().format(TS)
                    + " by " + displayName(ticket.getReportedById()));
            addFact(facts, 3, "Assigned to", ticket.getAssignedToId() == null
                    ? "not assigned" : displayName(ticket.getAssignedToId()));
            addFact(facts, 4, "Resolved", ticket.getResolvedAt() == null
                    ? "—" : ticket.getResolvedAt().format(TS));
            addFact(facts, 5, "Response due", responseDueLine());
            addFact(facts, 6, "Description", ticket.getDescription());
            left.add(facts, BorderLayout.CENTER);

            historyArea.setEditable(false);
            historyArea.setFont(Theme.BODY);
            historyArea.setLineWrap(true);
            historyArea.setWrapStyleWord(true);
            historyArea.setBackground(new Color(0xF6F8FC));
            loadHistory();
            JScrollPane history = new JScrollPane(historyArea);
            history.setPreferredSize(new Dimension(470, 150));
            history.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder("Working history"),
                    BorderFactory.createEmptyBorder(2, 6, 6, 6)));
            left.add(history, BorderLayout.SOUTH);

            // ---- right: actions (role-filtered)
            actions.setLayout(new javax.swing.BoxLayout(actions, javax.swing.BoxLayout.Y_AXIS));
            actions.setOpaque(false);
            buildActions();
            JPanel pad = new JPanel(new BorderLayout());
            pad.setOpaque(false);
            pad.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.BORDER),
                    BorderFactory.createEmptyBorder(0, 18, 0, 0)));
            pad.add(actions, BorderLayout.NORTH);
            pad.setPreferredSize(new Dimension(240, 0));

            sheet.add(left, BorderLayout.CENTER);
            sheet.add(pad, BorderLayout.EAST);
            add(sheet, BorderLayout.CENTER);

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            footer.setBackground(Theme.CARD);
            JButton close = Theme.subtleButton("Close");
            close.addActionListener(e -> dispose());
            footer.add(close);
            add(footer, BorderLayout.SOUTH);
        }

        /** Opens the dialog modally. */
        public void showDialog() {
            pack();
            setSize(Math.max(getWidth(), 940), Math.max(getHeight(), 560));
            setLocationRelativeTo(getOwner());
            setVisible(true);
        }

        private void styleBadge() {
            statusBadge.setText(ticket.getStatus().getLabel());
            statusBadge.setOpaque(true);
            statusBadge.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            statusBadge.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
            switch (ticket.getStatus()) {
                case REPORTED -> badgeColors(Theme.INFO, Theme.INFO_BG);
                case UNDER_REVIEW -> badgeColors(Theme.WARN, Theme.WARN_BG);
                case IN_REPAIR -> badgeColors(Theme.PURPLE, Theme.PURPLE_BG);
                case RESOLVED -> badgeColors(Theme.SUCCESS, Theme.SUCCESS_BG);
            }
        }

        private String responseDueLine() {
            if (ticket.getStatus() == TicketStatus.RESOLVED) {
                return "resolved" + (ticket.getResolvedAt() == null
                        ? "" : " " + ticket.getResolvedAt().format(TS));
            }
            long mins = java.time.Duration.between(java.time.LocalDateTime.now(),
                    com.sit.tracker.service.TicketSla.responseDueAt(ticket)).toMinutes();
            return mins < 0 ? "overdue by " + (-mins / 60) + " h"
                    : "in " + (mins / 60) + " h";
        }

        private void badgeColors(Color fg, Color bg) {
            statusBadge.setForeground(fg);
            statusBadge.setBackground(bg);
        }

        private void buildActions() {
            actions.removeAll();
            if (AccessControl.can(session, Permission.ASSIGN_TICKETS)
                    && ticket.getStatus() != TicketStatus.RESOLVED) {
                JComboBox<com.sit.tracker.model.User> techs = new JComboBox<>();
                try {
                    for (com.sit.tracker.model.User u : ctx.auth().listTechnicians()) {
                        techs.addItem(u);
                    }
                } catch (Exception ignored) {
                    // no technicians
                }
                addFull(sectionLabel("Assign to technician"), 24);
                addFull(techs, 34);
                JButton assign = Theme.subtleButton("Assign");
                assign.addActionListener(e -> {
                    try {
                        com.sit.tracker.model.User tech = (com.sit.tracker.model.User) techs.getSelectedItem();
                        if (tech == null) {
                            return;
                        }
                        ticket = ctx.tickets().assign(session, ticket.getId(), tech.getId());
                        reload("Assigned to " + tech.getDisplayName() + ".");
                    } catch (Exception ex) {
                        showError(ex);
                    }
                });
                addFull(assign, 0);
                actions.add(Box.createVerticalStrut(14));
            }

            if (AccessControl.can(session, Permission.UPDATE_TICKET_STATUS)) {
                addFull(sectionLabel("Move status"), 24);
                for (TicketStatus target : TicketService.allowedTransitions(ticket.getStatus())) {
                    JButton move = Theme.subtleButton("→  " + target.getLabel());
                    move.addActionListener(e -> askNoteAndTransition(target));
                    addFull(move, 0);
                }
                actions.add(Box.createVerticalStrut(14));
            }

            if (AccessControl.can(session, Permission.ADD_TICKET_NOTE)) {
                addFull(sectionLabel("Add note"), 24);
                JTextArea note = new JTextArea(3, 12);
                note.setLineWrap(true);
                note.setWrapStyleWord(true);
                note.setFont(Theme.BODY);
                JScrollPane sp = new JScrollPane(note);
                sp.setPreferredSize(new Dimension(190, 64));
                addFull(sp, 72);
                JButton addNote = Theme.subtleButton("Save note");
                addNote.addActionListener(e -> {
                    try {
                        if (note.getText().isBlank()) {
                            throw new IllegalArgumentException("Note text is required.");
                        }
                        ticket = ctx.tickets().addNote(session, ticket.getId(), note.getText());
                        note.setText("");
                        reload("Note added.");
                    } catch (Exception ex) {
                        showError(ex);
                    }
                });
                addFull(addNote, 0);
            }

            if (actions.getComponentCount() == 0) {
                JLabel none = new JLabel("<html><body style='width: 180px'>"
                        + "<font color='#6B7280'>Your role can view this ticket "
                        + "but not change it.</font></body></html>");
                none.setFont(Theme.SMALL);
                addFull(none, 0);
            }
            actions.revalidate();
            actions.repaint();
        }

        /** Stretches a child across the full width of the action column. */
        private void addFull(javax.swing.JComponent c, int height) {
            int h = height > 0 ? height : c.getPreferredSize().height;
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
            c.setAlignmentX(0f);
            actions.add(c);
        }

        private JLabel sectionLabel(String text) {
            JLabel l = new JLabel(text);
            l.setFont(Theme.H3);
            l.setForeground(Theme.TEXT_MUTED);
            l.setAlignmentX(0f);
            l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
            return l;
        }

        private void askNoteAndTransition(TicketStatus target) {
            JTextArea note = new JTextArea(4, 22);
            note.setLineWrap(true);
            note.setWrapStyleWord(true);
            note.setFont(Theme.BODY);
            JPanel p = new JPanel(new BorderLayout(0, 8));
            p.setBackground(Theme.BG);
            p.setPreferredSize(new Dimension(400, 170));
            JLabel l = new JLabel("Note for moving this ticket to '" + target.getLabel()
                    + "' (required):");
            l.setFont(Theme.BODY);
            p.add(l, BorderLayout.NORTH);
            p.add(new JScrollPane(note), BorderLayout.CENTER);

            int rc = JOptionPane.showConfirmDialog(this, p,
                    "Move to " + target.getLabel(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (rc != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                if (note.getText().isBlank()) {
                    throw new IllegalArgumentException(
                            "A note is required for every status change.");
                }
                ticket = ctx.tickets().transition(session, ticket.getId(), target, note.getText());
                reload("Status is now " + ticket.getStatus().getLabel() + ".");
            } catch (Exception ex) {
                showError(ex);
            }
        }

        private void reload(String message) {
            styleBadge();
            loadHistory();
            buildActions();
            refresh();
            JOptionPane.showMessageDialog(this, message, "Ticket updated",
                    JOptionPane.INFORMATION_MESSAGE);
        }

        private void loadHistory() {
            // friendlier timestamps: 2026-12-23T17:15 -> 2026-12-23 17:15
            historyArea.setText(ticket.getHistory().stream()
                    .map(h -> h.replaceFirst("T(\\d{2}:\\d{2})", " $1"))
                    .collect(java.util.stream.Collectors.joining("\n")));
            historyArea.setCaretPosition(0);
        }

        private void showError(Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not allowed",
                    JOptionPane.WARNING_MESSAGE);
        }

        private void addFact(JPanel facts, int row, String label, String value) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = row;
            c.anchor = GridBagConstraints.NORTHWEST;
            c.insets = new Insets(3, 0, 3, 12);
            JLabel l = new JLabel(label);
            l.setFont(Theme.SMALL);
            l.setForeground(Theme.TEXT_MUTED);
            l.setPreferredSize(new Dimension(84, 18));
            facts.add(l, c);
            c.gridx = 1;
            c.weightx = 1.0;
            c.fill = GridBagConstraints.HORIZONTAL;
            JLabel v = new JLabel("<html><body style='width: 330px'>" + esc(value) + "</body></html>");
            v.setFont(Theme.BODY);
            facts.add(v, c);
        }

        private String assetLine() {
            Asset a = ctx.assets().findById(ticket.getAssetId()).orElse(null);
            return a == null ? ticket.getAssetId() : a.getId() + " — " + a.getName();
        }

        private String esc(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;");
        }
    }

    private java.awt.Window swingWindow() {
        return javax.swing.SwingUtilities.getWindowAncestor(this);
    }
}
