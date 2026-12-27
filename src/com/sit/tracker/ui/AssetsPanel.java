package com.sit.tracker.ui;

import com.sit.tracker.auth.AccessControl;
import com.sit.tracker.model.Permission;
import com.sit.tracker.auth.Session;
import com.sit.tracker.model.Asset;
import com.sit.tracker.model.AssetStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

/**
 * Asset inventory screen: searchable table of all lab assets, with dialogs
 * to register a new asset, change its operational status or view its QR
 * payload. Buttons a role may not use are not shown at all.
 */
public class AssetsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final Session session;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Serial number", "Name", "Category", "Room", "Status",
                    "Purchased", "Warranty"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField(18);
    private final javax.swing.JComboBox<String> statusFilter = new javax.swing.JComboBox<>(
            new String[] {"All statuses", "In service", "Under maintenance",
                    "Faulty", "Retired"});
    private List<Asset> current = List.of();
    private final javax.swing.JLabel countLabel = new javax.swing.JLabel();

    public AssetsPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        add(Theme.header("Asset inventory",
                "Laboratory equipment with serial numbers, locations and QR labels."), BorderLayout.NORTH);

        // toolbar
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        if (AccessControl.can(session, Permission.ADD_ASSET)) {
            javax.swing.JButton register = Theme.primaryButton("Register asset");
            register.addActionListener(e -> registerAssetDialog());
            actions.add(register);
        }
        if (AccessControl.can(session, Permission.UPDATE_ASSET_STATUS)) {
            JButton update = Theme.subtleButton("Update status");
            update.addActionListener(e -> updateStatusDialog());
            actions.add(update);
        }
        JButton details = Theme.subtleButton("View details");
        details.addActionListener(e -> detailsDialog());
        actions.add(details);

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        searchBox.setOpaque(false);
        JLabel lens = new JLabel("Search:");
        lens.setFont(Theme.BODY);
        lens.setForeground(Theme.TEXT_MUTED);
        searchBox.add(lens);
        searchBox.add(search);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
        });

        toolbar.add(actions, BorderLayout.WEST);

        JPanel filterBox = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        filterBox.setOpaque(false);
        filterBox.add(new JLabel("Status:"));
        statusFilter.addActionListener(e -> applyFilter());
        filterBox.add(statusFilter);
        toolbar.add(filterBox, BorderLayout.CENTER);
        toolbar.add(searchBox, BorderLayout.EAST);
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
        table.setAutoCreateRowSorter(true);
        Theme.columnWidths(table, 90, 145, 210, 115, 80, 165, 110, 110);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.setRenderer(table, Theme.pillRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(
                new javax.swing.table.DefaultTableCellRenderer() {
                    @Override
                    public java.awt.Component getTableCellRendererComponent(
                            javax.swing.JTable t, Object value, boolean sel, boolean foc,
                            int row, int col) {
                        java.awt.Component c = super.getTableCellRendererComponent(
                                t, value, sel, foc, row, col);
                        if (value instanceof java.time.LocalDate d && !sel) {
                            java.time.LocalDate today = java.time.LocalDate.now();
                            if (d.isBefore(today)) {
                                c.setBackground(Theme.DANGER_BG);
                                c.setForeground(Theme.DANGER);
                            } else if (d.isBefore(today.plusDays(30))) {
                                c.setBackground(Theme.WARN_BG);
                                c.setForeground(Theme.WARN);
                            }
                            setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
                        }
                        return c;
                    }
                });
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            current = ctx.assets().findAll(session);
        } catch (Exception e) {
            current = List.of();
        }
        applyFilter();
    }

    private void applyFilter() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        model.setRowCount(0);
        for (Asset a : current) {
            String haystack = (a.getId() + " " + a.getSerialNumber() + " " + a.getName() + " "
                    + a.getCategory() + " " + a.getRoomLabel() + " " + a.getStatus().getLabel())
                    .toLowerCase(Locale.ROOT);
            String sel = (String) statusFilter.getSelectedItem();
            boolean statusOk = sel == null || sel.equals("All statuses")
                    || sel.equals(a.getStatus().getLabel());
            if (statusOk && (q.isEmpty() || haystack.contains(q))) {
                model.addRow(new Object[] {
                        a.getId(), a.getSerialNumber(), a.getName(), a.getCategory(),
                        a.getRoomLabel(), a.getStatus().getLabel(),
                        a.getPurchaseDate() == null ? "—" : a.getPurchaseDate(),
                    a.getWarrantyUntil() == null ? "—" : a.getWarrantyUntil()});
            }
        }
        countLabel.setText("Showing " + model.getRowCount() + " of "
                + current.size() + " assets");
    }

    private Asset selectedAsset() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an asset in the table first.",
                    "No selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        String id = (String) model.getValueAt(table.convertRowIndexToModel(row), 0);
        return ctx.assets().findById(id).orElse(null);
    }

    // ---------------------------------------------------------------- dialogs

    private void registerAssetDialog() {
        JTextField serial = new JTextField();
        JTextField warranty = new JTextField();
        JTextField location = new JTextField();
        JTextField name = new JTextField();
        JTextField category = new JTextField();
        JTextField building = new JTextField();
        JTextField room = new JTextField();
        JTextField purchased = new JTextField();

        FormDialog dialog = new FormDialog(swingWindow(), "Register new asset") {
            @Override
            protected void save() throws Exception {
                LocalDate date = null;
                if (!purchased.getText().isBlank()) {
                    try {
                        date = LocalDate.parse(purchased.getText().trim());
                    } catch (DateTimeParseException e) {
                        throw new IllegalArgumentException(
                                "Invalid purchase date - use yyyy-MM-dd, or leave the field empty.");
                    }
                }
                Asset asset = ctx.assets().registerAsset(session, serial.getText(), name.getText(),
                        category.getText(), building.getText(), room.getText(), date);
                if (!warranty.getText().isBlank()) {
                    try {
                        asset.setWarrantyUntil(LocalDate.parse(warranty.getText().trim()));
                    } catch (DateTimeParseException e) {
                        throw new IllegalArgumentException(
                                "Invalid warranty date - use yyyy-MM-dd.");
                    }
                }
                asset.setLocationNote(location.getText().trim());
                JOptionPane.showMessageDialog(this,
                        "Registered " + asset.getId() + " (" + asset.getName() + ").\n"
                                + "QR payload for the label:\n" + asset.getQrPayload(),
                        "Asset registered", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            }
        };
        dialog.addField("Serial number *", serial);
        dialog.addField("Asset name *", name);
        dialog.addField("Category *", category);
        dialog.addField("Building * (A, B, …)", building);
        dialog.addField("Room number *", room);
        dialog.addField("Purchase date (yyyy-MM-dd)", purchased);
        dialog.addField("Warranty until (yyyy-MM-dd)", warranty);
        dialog.addField("Location note", location);
        dialog.showDialog();
    }

    private void updateStatusDialog() {
        Asset asset = selectedAsset();
        if (asset == null) {
            return;
        }
        JComboBox<AssetStatus> combo = new JComboBox<>();
        Theme.labeledEnumRenderer(combo);
        boolean mayRetire = AccessControl.can(session, Permission.RETIRE_ASSET);
        for (AssetStatus s : AssetStatus.values()) {
            if (s != AssetStatus.RETIRED || mayRetire) {
                combo.addItem(s);
            }
        }
        combo.setSelectedItem(asset.getStatus());

        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(Theme.BG);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 0, 6, 12);
        body.add(new JLabel(asset.getId() + " — " + asset.getName()
                + " (" + asset.getRoomLabel() + ")"), c);
        c.gridy = 1;
        body.add(new JLabel("New status:"), c);
        c.gridx = 1;
        body.add(combo, c);

        int rc = JOptionPane.showConfirmDialog(this, body, "Update status",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (rc != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Asset updated = ctx.assets().updateStatus(session, asset.getId(), (AssetStatus) combo.getSelectedItem());
            JOptionPane.showMessageDialog(this,
                    updated.getId() + " is now " + updated.getStatus().getLabel() + ".",
                    "Status updated", JOptionPane.INFORMATION_MESSAGE);
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Not allowed",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void detailsDialog() {
        Asset asset = selectedAsset();
        if (asset == null) {
            return;
        }
        JLabel qr = new JLabel("<html><b>QR payload:</b> " + asset.getQrPayload()
                .replace("|", " | ") + "</html>");
        qr.setFont(Theme.BODY);

        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(Theme.BG);
        body.setPreferredSize(new Dimension(430, 150));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 0, 3, 10);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        body.add(fieldLine("Asset", asset.getId() + " — " + asset.getName()), c); c.gridy++;
        body.add(fieldLine("Serial number", asset.getSerialNumber()), c); c.gridy++;
        body.add(fieldLine("Category", asset.getCategory()), c); c.gridy++;
        body.add(fieldLine("Location", asset.getRoomLabel()), c); c.gridy++;
        body.add(fieldLine("Status", asset.getStatus().getLabel()), c); c.gridy++;
        body.add(fieldLine("Purchased", asset.getPurchaseDate() == null
                ? "unknown" : asset.getPurchaseDate().toString()), c); c.gridy++;
        body.add(fieldLine("Warranty until", asset.getWarrantyUntil() == null
                ? "unknown" : asset.getWarrantyUntil().toString()), c); c.gridy++;
        body.add(fieldLine("Location note", asset.getLocationNote() == null
                || asset.getLocationNote().isBlank() ? "—" : asset.getLocationNote()),
                c); c.gridy++;
        body.add(qr, c);

        JOptionPane.showMessageDialog(this, body, "Asset details",
                JOptionPane.PLAIN_MESSAGE);
    }

    private JPanel fieldLine(String label, String value) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 1));
        p.setBackground(Theme.BG);
        JLabel l = new JLabel(label);
        l.setFont(Theme.SMALL);
        l.setForeground(Theme.TEXT_MUTED);
        l.setPreferredSize(new Dimension(96, 20));
        JLabel v = new JLabel(value);
        v.setFont(Theme.BODY);
        v.setForeground(Color.BLACK);
        p.add(l);
        p.add(v);
        return p;
    }

    private java.awt.Window swingWindow() {
        return javax.swing.SwingUtilities.getWindowAncestor(this);
    }
}
