package com.sit.tracker.ui;

import com.sit.tracker.auth.Session;
import com.sit.tracker.model.AuditLog;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Institute-wide audit trail: every state-changing action, newest first.
 * Visible to facility administrators only (permission-filtered nav).
 */
public class AuditPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AppContext ctx;
    private final Session session;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Time", "Actor", "Role", "Action", "Entity", "Details"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final javax.swing.JComboBox<String> actionFilter = new javax.swing.JComboBox<>();
    private boolean syncingFilter;

    public AuditPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel north = new JPanel();
        north.setLayout(new javax.swing.BoxLayout(north, javax.swing.BoxLayout.Y_AXIS));
        north.setOpaque(false);
        north.add(Theme.header("Audit log",
                "Who did what, to which entity, and when — the institute-wide trail."));

        JPanel filterBar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        filterBar.setOpaque(false);
        filterBar.add(new javax.swing.JLabel("Action:"));
        actionFilter.addActionListener(e -> {
            if (!syncingFilter) {
                refresh();
            }
        });
        filterBar.add(actionFilter);
        north.add(filterBar);
        add(north, BorderLayout.NORTH);

        Theme.styleTable(table);
        Theme.columnWidths(table, 85, 150, 90, 185, 165, 150, 180);
        Theme.setRenderer(table, Theme.pillRenderer());
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        List<AuditLog> entries = ctx.audit().recentEntries(200);

        syncingFilter = true;
        java.util.Set<String> actions = new java.util.TreeSet<>();
        entries.forEach(e -> actions.add(e.getAction()));
        String prev = (String) actionFilter.getSelectedItem();
        actionFilter.removeAllItems();
        actionFilter.addItem("All actions");
        actions.forEach(actionFilter::addItem);
        actionFilter.setSelectedItem(prev != null
                && (prev.equals("All actions") || actions.contains(prev))
                ? prev : "All actions");
        syncingFilter = false;

        String sel = (String) actionFilter.getSelectedItem();
        for (AuditLog e : entries) {
            if (!sel.equals("All actions") && !e.getAction().equals(sel)) {
                continue;
            }
            model.addRow(new Object[] {
                    e.getId(), e.getTimestamp().format(TS), e.getActorId(), e.getActorRole(),
                    e.getAction(), e.getEntityType() + " " + e.getEntityId(), e.getDetails()});
        }
        if (model.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        }
    }
}
