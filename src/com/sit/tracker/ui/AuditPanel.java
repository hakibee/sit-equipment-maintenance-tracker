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

    public AuditPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        add(Theme.header("Audit log",
                "Who did what, to which entity, and when — the institute-wide trail."),
                BorderLayout.NORTH);

        Theme.styleTable(table);
        Theme.columnWidths(table, 85, 150, 90, 185, 165, 150, 180);
        Theme.setRenderer(table, Theme.pillRenderer());
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        List<AuditLog> entries = ctx.audit().recentEntries(200);
        for (AuditLog e : entries) {
            model.addRow(new Object[] {
                    e.getId(), e.getTimestamp().format(TS), e.getActorId(), e.getActorRole(),
                    e.getAction(), e.getEntityType() + " " + e.getEntityId(), e.getDetails()});
        }
        if (model.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        }
    }
}
