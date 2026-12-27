package com.sit.tracker.ui;

import com.sit.tracker.auth.AccessControl;
import com.sit.tracker.model.Permission;
import com.sit.tracker.auth.Session;
import com.sit.tracker.model.Asset;
import com.sit.tracker.model.MaintenancePlan;
import com.sit.tracker.model.MaintenanceRecord;
import com.sit.tracker.model.MaintenanceType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Scheduled maintenance screen: recurring plans with due/overdue state, the
 * service history of the selected asset, and dialogs to create plans, pause
 * or resume them and record completed services.
 */
public class MaintenancePanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final Session session;

    private final DefaultTableModel plansModel = new DefaultTableModel(
            new Object[] {"Plan", "Asset", "Task", "Interval", "Last service", "Next due", "State", "Schedule"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable plansTable = new JTable(plansModel);
    private final javax.swing.JComboBox<String> planFilter = new javax.swing.JComboBox<>(
            new String[] {"All plans", "Due soon (14d)", "Overdue", "Paused"});

    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[] {"Record", "Date", "Type", "What was done", "Technician", "Hours"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);

    private List<MaintenancePlan> plans = List.of();

    public MaintenancePanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        add(Theme.header("Scheduled maintenance",
                "Recurring service cycles with overdue tracking and the service history."),
                BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        if (AccessControl.can(session, Permission.SCHEDULE_MAINTENANCE)) {
            javax.swing.JButton create = Theme.primaryButton("New plan");
            create.addActionListener(e -> createPlanDialog());
            toolbar.add(create);
            javax.swing.JButton toggle = Theme.subtleButton("Pause / resume");
            toggle.addActionListener(e -> togglePlanDialog());
            toolbar.add(toggle);
        }
        if (AccessControl.can(session, Permission.RECORD_MAINTENANCE)) {
            javax.swing.JButton record = Theme.subtleButton("Record service");
            record.addActionListener(e -> recordServiceDialog());
            toolbar.add(record);
        }
        toolbar.add(javax.swing.Box.createHorizontalStrut(12));
        toolbar.add(new JLabel("Show:"));
        planFilter.addActionListener(e -> rebuildPlans());
        toolbar.add(planFilter);
        add(toolbar, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);

        Theme.styleTable(plansTable);
        Theme.columnWidths(plansTable, 85, 90, 260, 95, 115, 115, 125, 120);
        Theme.setRenderer(plansTable, Theme.pillRenderer());
        plansTable.getColumnModel().getColumn(7).setCellRenderer(
                new javax.swing.table.DefaultTableCellRenderer() {
                    @Override
                    public java.awt.Component getTableCellRendererComponent(
                            javax.swing.JTable t, Object value, boolean sel, boolean foc,
                            int row, int col) {
                        super.getTableCellRendererComponent(t, value, sel, foc, row, col);
                        ScheduleBar bar = new ScheduleBar(((Number) value).intValue(),
                                sel ? t.getSelectionBackground() : t.getBackground());
                        bar.setPreferredSize(new Dimension(110, 14));
                        return bar;
                    }
                });
        plansTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        plansTable.getSelectionModel().addListSelectionListener(e -> loadHistory());
        JScrollPane plansScroll = new JScrollPane(plansTable);
        plansScroll.setPreferredSize(new Dimension(0, 260));
        center.add(plansScroll, BorderLayout.NORTH);

        historyTable.getTableHeader().setVisible(false);
        Theme.styleTable(historyTable);
        Theme.setRenderer(historyTable, Theme.pillRenderer());
        historyTable.setRowHeight(26);
        JScrollPane historyScroll = new JScrollPane(historyTable);
        historyScroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Service history of the selected asset"),
                BorderFactory.createEmptyBorder(2, 6, 6, 6)));
        center.add(historyScroll, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            plans = ctx.maintenance().allPlans(session);
        } catch (Exception e) {
            plans = List.of();
        }
        rebuildPlans();
    }

    private void rebuildPlans() {
        LocalDate today = LocalDate.now();
        String fSel = (String) planFilter.getSelectedItem();
        String sel = fSel == null ? "All plans" : fSel;
        java.util.function.Predicate<MaintenancePlan> matches = p ->
                switch (sel) {
                    case "Due soon (14d)" -> !p.getNextDueDate().isBefore(today)
                            && p.getNextDueDate().toEpochDay() - today.toEpochDay() <= 14;
                    case "Overdue" -> p.isActive() && p.getNextDueDate().isBefore(today);
                    case "Paused" -> !p.isActive();
                    default -> true;
                };
        plansModel.setRowCount(0);
        for (MaintenancePlan p : plans) {
            if (!matches.test(p)) {
                continue;
            }
            long days = p.getNextDueDate().toEpochDay() - today.toEpochDay();
            String state;
            if (!p.isActive()) {
                state = "Paused";
            } else if (days < 0) {
                state = "Overdue " + (-days) + "d";
            } else if (days == 0) {
                state = "Due today";
            } else {
                state = "Due in " + days + "d";
            }
            int percent = 0;
            if (p.getLastServiceDate() != null
                    && p.getNextDueDate().isAfter(p.getLastServiceDate())) {
                long total = p.getNextDueDate().toEpochDay()
                        - p.getLastServiceDate().toEpochDay();
                long done = today.toEpochDay() - p.getLastServiceDate().toEpochDay();
                percent = (int) Math.max(0, Math.round(100.0 * done / total));
            }
            plansModel.addRow(new Object[] {
                    p.getId(), p.getAssetId(), p.getTaskDescription(),
                    p.getIntervalDays() + " days",
                    p.getLastServiceDate() == null ? "—" : p.getLastServiceDate().toString(),
                    p.getNextDueDate().toString(), state, percent});
        }
        if (plansTable.getSelectedRow() < 0 && plansTable.getRowCount() > 0) {
            plansTable.setRowSelectionInterval(0, 0); // shows the history right away
        }
        loadHistory();
    }

    private MaintenancePlan selectedPlan() {
        int row = plansTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a plan in the table first.",
                    "No selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        String id = (String) plansModel.getValueAt(plansTable.convertRowIndexToModel(row), 0);
        return plans.stream().filter(p -> p.getId().equals(id)).findFirst().orElse(null);
    }

    /** Slim progress bar cell for the plan schedule (teal, red when overdue). */
    private static final class ScheduleBar extends javax.swing.JComponent {
        private final int percent;
        private final Color background;

        ScheduleBar(int percent, Color background) {
            this.percent = Math.max(0, Math.min(100, percent));
            this.background = background;
            setOpaque(true);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g0) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) g0;
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(background);
            g.fillRect(0, 0, getWidth(), getHeight());
            int w = (int) (Math.max(getWidth() - 12, 2) * percent / 100.0);
            g.setColor(percent >= 100 ? Theme.DANGER : Theme.ACCENT);
            g.fillRoundRect(6, getHeight() / 2 - 4, w, 8, 6, 6);
        }
    }

    private JComboBox<Asset> assetCombo() {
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
        return assets;
    }

    // ---------------------------------------------------------------- dialogs

    private void createPlanDialog() {
        JComboBox<Asset> assets = assetCombo();
        JTextField task = new JTextField();
        JTextField interval = new JTextField("180");
        JTextField due = new JTextField(LocalDate.now().plusDays(30).toString());

        FormDialog dialog = new FormDialog(swingWindow(), "Create maintenance plan") {
            @Override
            protected void save() throws Exception {
                Asset asset = (Asset) assets.getSelectedItem();
                if (asset == null) {
                    throw new IllegalArgumentException("No asset available.");
                }
                int intervalDays;
                try {
                    intervalDays = Integer.parseInt(interval.getText().trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Interval must be a number of days.");
                }
                LocalDate nextDue;
                try {
                    nextDue = LocalDate.parse(due.getText().trim());
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Invalid next-due date - use yyyy-MM-dd.");
                }
                MaintenancePlan plan = ctx.maintenance().createPlan(session, asset.getId(),
                        task.getText(), intervalDays, nextDue);
                JOptionPane.showMessageDialog(this,
                        "Plan " + plan.getId() + " created for " + asset.getId()
                                + "; next due " + plan.getNextDueDate() + ".",
                        "Plan created", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            }
        };
        dialog.addField("Asset *", assets);
        dialog.addField("Task * (e.g. Calibration)", task);
        dialog.addField("Interval in days *", interval);
        dialog.addField("Next due date * (yyyy-MM-dd)", due);
        dialog.showDialog();
    }

    private void togglePlanDialog() {
        MaintenancePlan plan = selectedPlan();
        if (plan == null) {
            return;
        }
        try {
            MaintenancePlan updated = ctx.maintenance().setActive(session, plan.getId(), !plan.isActive());
            JOptionPane.showMessageDialog(this,
                    "Plan " + updated.getId() + " (" + updated.getTaskDescription() + ") is now "
                            + (updated.isActive() ? "active" : "paused") + ".",
                    "Plan updated", JOptionPane.INFORMATION_MESSAGE);
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Not allowed",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void recordServiceDialog() {
        JComboBox<Asset> assets = assetCombo();
        JComboBox<MaintenanceType> type = new JComboBox<>(MaintenanceType.values());
        Theme.labeledEnumRenderer(type);
        JTextField date = new JTextField(LocalDate.now().toString());
        JTextField hours = new JTextField("1.0");
        JTextArea description = new JTextArea(4, 24);

        FormDialog dialog = new FormDialog(swingWindow(), "Record maintenance service") {
            @Override
            protected void save() throws Exception {
                Asset asset = (Asset) assets.getSelectedItem();
                if (asset == null) {
                    throw new IllegalArgumentException("No asset available.");
                }
                LocalDate serviceDate;
                try {
                    serviceDate = LocalDate.parse(date.getText().trim());
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Invalid date - use yyyy-MM-dd.");
                }
                double duration;
                try {
                    duration = Double.parseDouble(hours.getText().trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Duration must be a number of hours.");
                }
                MaintenanceRecord record = ctx.maintenance().recordService(session, asset.getId(),
                        serviceDate, (MaintenanceType) type.getSelectedItem(),
                        description.getText(), duration);

                String planNote = ctx.maintenance().activePlanFor(asset.getId())
                        .map(p -> "\nPlan " + p.getId() + " moved forward; next due " + p.getNextDueDate() + ".")
                        .orElse("");
                JOptionPane.showMessageDialog(this,
                        "Record " + record.getId() + " saved for " + asset.getId() + "." + planNote,
                        "Service recorded", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            }
        };
        dialog.addField("Asset *", assets);
        dialog.addField("Service type *", type);
        dialog.addField("Service date * (yyyy-MM-dd)", date);
        dialog.addField("Duration in hours *", hours);
        dialog.addArea("What was done *", description);
        dialog.showDialog();
    }

    private void loadHistory() {
        historyModel.setRowCount(0);
        int row = plansTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        String assetId = (String) plansModel.getValueAt(plansTable.convertRowIndexToModel(row), 1);
        try {
            List<MaintenanceRecord> history = ctx.maintenance().historyFor(session, assetId);
            for (MaintenanceRecord r : history) {
                historyModel.addRow(new Object[] {
                        r.getId(), r.getDate().toString(), r.getType().getLabel(),
                        r.getDescription(), r.getTechnicianId(), String.format("%.1f", r.getDurationHours())});
            }
        } catch (Exception ignored) {
            // no permission or nothing selected
        }
    }

    private java.awt.Window swingWindow() {
        return javax.swing.SwingUtilities.getWindowAncestor(this);
    }
}
