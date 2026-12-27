package com.sit.tracker.ui;

import com.sit.tracker.auth.Session;
import com.sit.tracker.model.Role;
import com.sit.tracker.model.User;

import javax.swing.BorderFactory;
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
import java.awt.FlowLayout;
import java.util.List;

/**
 * User administration (facility administrators only): the account list plus
 * dialogs to create accounts and change roles. Changing your own role is
 * disabled in the demo so the administrator cannot lock themselves out.
 */
public class UsersPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final Session session;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Full name", "Username", "Role", "Created"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final javax.swing.JComboBox<String> roleFilter = new javax.swing.JComboBox<>(
            new String[] {"All roles", "Facility Administrator", "Technician",
                    "General User"});

    public UsersPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        add(Theme.header("Users",
                "Accounts and roles for the tracker's three access levels."), BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        javax.swing.JButton create = Theme.primaryButton("New user");
        create.addActionListener(e -> createUserDialog());
        toolbar.add(create);
        javax.swing.JButton changeRole = Theme.subtleButton("Change role");
        changeRole.addActionListener(e -> changeRoleDialog());
        toolbar.add(changeRole);
        toolbar.add(javax.swing.Box.createHorizontalStrut(12));
        toolbar.add(new JLabel("Role:"));
        roleFilter.addActionListener(e -> refresh());
        toolbar.add(roleFilter);
        add(toolbar, BorderLayout.NORTH);

        Theme.styleTable(table);
        Theme.columnWidths(table, 85, 200, 130, 195, 120);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.setRenderer(table, Theme.pillRenderer());
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        String sel = (String) roleFilter.getSelectedItem();
        try {
            List<User> users = ctx.auth().listUsers(session);
            for (User u : users) {
                if (sel != null && !sel.equals("All roles")
                        && !sel.equals(u.getRole().getLabel())) {
                    continue;
                }
                model.addRow(new Object[] {u.getId(), u.getFullName(), u.getUsername(),
                        u.getRole().getLabel(),
                        u.getCreatedAt() == null ? "—" : u.getCreatedAt().toString()});
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Not allowed",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private User selectedUser() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a user in the table first.",
                    "No selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        String id = (String) model.getValueAt(table.convertRowIndexToModel(row), 0);
        return ctx.auth().findById(id).orElse(null);
    }

    private void createUserDialog() {
        JTextField username = new JTextField();
        JTextField password = new JTextField();
        JTextField fullName = new JTextField();
        JComboBox<Role> role = new JComboBox<>(Role.values());
        Theme.labeledEnumRenderer(role);

        FormDialog dialog = new FormDialog(swingWindow(), "Create user account") {
            @Override
            protected void save() throws Exception {
                User u = ctx.auth().createUser(session, username.getText(), password.getText(),
                        fullName.getText(), (Role) role.getSelectedItem());
                JOptionPane.showMessageDialog(this,
                        "User " + u.getId() + " created: " + u.getDisplayName()
                                + " (" + u.getRole().getLabel() + ")",
                        "User created", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            }
        };
        dialog.addField("Username *", username);
        dialog.addField("Password *", password);
        dialog.addField("Full name *", fullName);
        dialog.addField("Role *", role);
        dialog.showDialog();
    }

    private void changeRoleDialog() {
        User user = selectedUser();
        if (user == null) {
            return;
        }
        if (user.getId().equals(session.currentUser().getId())) {
            JOptionPane.showMessageDialog(this,
                    "You cannot change your own role in the demo build — that would lock you out.",
                    "Not allowed", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JComboBox<Role> role = new JComboBox<>(Role.values());
        Theme.labeledEnumRenderer(role);
        role.setSelectedItem(user.getRole());

        JPanel body = new JPanel(new java.awt.GridBagLayout());
        body.setBackground(Theme.BG);
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = java.awt.GridBagConstraints.WEST;
        c.insets = new java.awt.Insets(2, 0, 8, 12);
        body.add(new JLabel(user.getDisplayName()), c);
        c.gridy = 1;
        body.add(new JLabel("New role:"), c);
        c.gridx = 1;
        body.add(role, c);

        int rc = JOptionPane.showConfirmDialog(this, body, "Change role",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (rc != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            User updated = ctx.auth().changeRole(session, user.getId(), (Role) role.getSelectedItem());
            JOptionPane.showMessageDialog(this,
                    updated.getDisplayName() + " is now " + updated.getRole().getLabel() + ".",
                    "Role changed", JOptionPane.INFORMATION_MESSAGE);
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Not allowed",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private java.awt.Window swingWindow() {
        return javax.swing.SwingUtilities.getWindowAncestor(this);
    }
}
