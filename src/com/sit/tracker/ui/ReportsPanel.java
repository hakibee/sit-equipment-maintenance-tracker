package com.sit.tracker.ui;

import com.sit.tracker.auth.Session;
import com.sit.tracker.model.Asset;
import com.sit.tracker.model.MaintenancePlan;
import com.sit.tracker.model.Ticket;
import com.sit.tracker.model.TicketStatus;
import com.sit.tracker.model.Urgency;
import com.sit.tracker.service.ReportService;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Summary reports: MTTR (overall and per urgency), open-ticket workload,
 * asset status overview and overdue maintenance plans.
 */
public class ReportsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final Session session;

    private final JLabel mttrValue = new JLabel("—");
    private final JLabel mttrDetail = new JLabel(" ");
    private final JPanel urgencyRow = new JPanel(new GridLayout(1, 0, 12, 12));
    private final JPanel techRow = new JPanel(new GridLayout(1, 0, 12, 12));
    private final JPanel openByStatus = new JPanel(new GridBagLayout());
    private final JPanel openByUrgency = new JPanel(new GridBagLayout());
    private final JPanel assetsByStatus = new JPanel(new GridBagLayout());

    private final DefaultTableModel overdueModel = new DefaultTableModel(
            new Object[] {"Plan", "Asset", "Task", "Next due", "Days late"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable overdueTable = new JTable(overdueModel);

    public ReportsPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        add(Theme.header("Summary reports",
                "Mean time to repair, open workload and asset condition at a glance."),
                BorderLayout.NORTH);

        // ---- MTTR band
        JPanel mttrCard = Theme.card();
        mttrCard.setLayout(new BorderLayout(16, 0));
        mttrValue.setFont(Theme.STAT);
        mttrValue.setForeground(Theme.PURPLE);
        mttrDetail.setFont(Theme.BODY);
        mttrDetail.setForeground(Theme.TEXT_MUTED);
        JPanel mttrText = new JPanel(new GridLayout(2, 1, 0, 2));
        mttrText.setOpaque(false);
        mttrText.add(mttrValue);
        mttrText.add(mttrDetail);
        mttrCard.add(mttrText, BorderLayout.WEST);
        // stack the chip rows so every card keeps its full width
        JPanel bands = new JPanel();
        bands.setLayout(new javax.swing.BoxLayout(bands, javax.swing.BoxLayout.Y_AXIS));
        bands.setOpaque(false);
        urgencyRow.setOpaque(false);
        techRow.setOpaque(false);
        bands.add(urgencyRow);
        bands.add(javax.swing.Box.createVerticalStrut(8));
        bands.add(techRow);
        mttrCard.add(bands, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(mttrCard, BorderLayout.NORTH);
        add(top, BorderLayout.NORTH);

        // ---- middle: three count cards
        JPanel middle = new JPanel(new GridLayout(1, 3, 12, 12));
        middle.setOpaque(false);
        middle.setPreferredSize(new Dimension(0, 170));
        middle.add(countCard("Open tickets by status", openByStatus));
        middle.add(countCard("Open tickets by urgency", openByUrgency));
        middle.add(countCard("Asset status overview", assetsByStatus));
        add(middle, BorderLayout.CENTER);

        // ---- bottom: overdue plans
        Theme.styleTable(overdueTable);
        Theme.columnWidths(overdueTable, 90, 95, 310, 120, 135);
        Theme.setRenderer(overdueTable, Theme.pillRenderer());
        overdueTable.getColumnModel().getColumn(4).setCellRenderer(
                new javax.swing.table.DefaultTableCellRenderer() {
                    @Override
                    public java.awt.Component getTableCellRendererComponent(
                            javax.swing.JTable t, Object value, boolean sel, boolean foc,
                            int row, int col) {
                        java.awt.Component c = super.getTableCellRendererComponent(
                                t, value, sel, foc, row, col);
                        int late = ((Number) value).intValue();
                        c.setBackground(sel ? t.getSelectionBackground()
                                : (late > 10 ? Theme.DANGER_BG : Theme.WARN_BG));
                        c.setForeground(late > 10 ? Theme.DANGER : Theme.WARN);
                        setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
                        return c;
                    }
                });
        JScrollPane scroll = new JScrollPane(overdueTable);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Overdue maintenance plans"),
                BorderFactory.createEmptyBorder(2, 6, 6, 6)));
        scroll.setPreferredSize(new Dimension(0, 220));
        add(scroll, BorderLayout.SOUTH);
    }

    private JPanel countCard(String title, JPanel list) {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, 8));
        JLabel l = new JLabel(title);
        l.setFont(Theme.H2);
        card.add(l, BorderLayout.NORTH);
        // rows sit at the top, whatever the card's height
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(list, BorderLayout.NORTH);
        card.add(top, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        ReportService reports = ctx.reports();

        var mttr = reports.mttrHoursOverall();
        if (mttr.isPresent()) {
            mttrValue.setText(String.format("%.1f h", mttr.getAsDouble() / 60.0));
            mttrDetail.setText("Average time from report to resolution, over "
                    + reports.resolvedTicketCount() + " resolved ticket(s).");
        } else {
            mttrValue.setText("—");
            mttrDetail.setText("No ticket has been resolved yet.");
        }

        urgencyRow.removeAll();
        Map<Urgency, Double> byUrgency = reports.mttrHoursByUrgency();
        if (byUrgency.isEmpty()) {
            JLabel none = new JLabel("  No resolved tickets per urgency yet.");
            none.setFont(Theme.BODY);
            none.setForeground(Theme.TEXT_MUTED);
            urgencyRow.add(none);
        }
        byUrgency.forEach((u, hours) -> urgencyRow.add(Theme.statCard(
                String.format("%.1f h", hours), u.getLabel() + " · MTTR", Theme.INFO)));
        techRow.removeAll();
        Map<String, Double> byTech = reports.mttrHoursByTechnician();
        if (byTech.isEmpty()) {
            JLabel noneTech = new JLabel("  No technician MTTR yet.");
            noneTech.setFont(Theme.BODY);
            noneTech.setForeground(Theme.TEXT_MUTED);
            techRow.add(noneTech);
        }
        byTech.forEach((name, hours) -> techRow.add(Theme.statCard(
                String.format("%.1f h", hours), name, Theme.PURPLE)));
        long[] tp = reports.throughputLastDays(30);
        techRow.add(Theme.statCard(String.valueOf(tp[0]), "Created · 30 days", Theme.ACCENT));
        techRow.add(Theme.statCard(String.valueOf(tp[1]), "Resolved · 30 days", Theme.SUCCESS));
        techRow.revalidate();
        techRow.repaint();

        urgencyRow.revalidate();
        urgencyRow.repaint();

        fillCounts(openByStatus, reports.openTicketsByStatus(), "none open");
        fillCounts(openByUrgency, reports.openTicketsByUrgency(), "none open");
        fillCounts(assetsByStatus, reports.assetsByStatus(), "no assets");

        overdueModel.setRowCount(0);
        LocalDate today = LocalDate.now();
        List<MaintenancePlan> overdue = reports.overduePlans();
        for (MaintenancePlan p : overdue) {
            long days = today.toEpochDay() - p.getNextDueDate().toEpochDay();
            overdueModel.addRow(new Object[] {
                    p.getId(), p.getAssetId(), p.getTaskDescription(),
                    p.getNextDueDate().toString(), days});
        }
    }

    private <K> void fillCounts(JPanel list, Map<K, Integer> counts, String emptyText) {
        list.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 2, 4, 2);
        if (counts.isEmpty()) {
            JLabel none = new JLabel(emptyText);
            none.setFont(Theme.BODY);
            none.setForeground(Theme.TEXT_MUTED);
            list.add(none, c);
            c.gridy++;
        }
        for (Map.Entry<K, Integer> e : counts.entrySet()) {
            list.add(countRow(labelOf(e.getKey()), e.getValue()), c);
            c.gridy++;
        }
        // pushes the rows to the top of the card
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = c.gridy;
        filler.weighty = 1.0;
        list.add(new JPanel(), filler);
        list.revalidate();
        list.repaint();
    }

    private String labelOf(Object key) {
        if (key instanceof com.sit.tracker.model.AssetStatus s) {
            return s.getLabel();
        }
        if (key instanceof com.sit.tracker.model.TicketStatus s) {
            return s.getLabel();
        }
        if (key instanceof com.sit.tracker.model.Urgency u) {
            return u.getLabel();
        }
        return key.toString();
    }

    private JPanel countRow(String label, int count) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.CARD);
        JLabel l = new JLabel(label);
        l.setFont(Theme.BODY);
        JLabel n = new JLabel(String.valueOf(count));
        n.setFont(Theme.BODY_BOLD);
        p.add(l, BorderLayout.CENTER);
        p.add(n, BorderLayout.EAST);
        return p;
    }
}
