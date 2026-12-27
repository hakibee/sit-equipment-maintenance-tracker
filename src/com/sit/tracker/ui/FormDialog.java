package com.sit.tracker.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Base class for the app's data-entry dialogs: a labelled field grid, an
 * error line that shows validation failures without closing the dialog (so
 * entered values survive a retry), and Save/Cancel buttons.
 */
public abstract class FormDialog extends JDialog {

    private final JPanel fields = new JPanel(new GridBagLayout());
    private final JLabel error = new JLabel(" ");
    private boolean saved = false;
    private int gridRow = 0;

    protected FormDialog(Window owner, String title) {
        super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Theme.escCloses(this);
        setLayout(new BorderLayout());

        fields.setBackground(Theme.CARD);
        fields.setBorder(BorderFactory.createEmptyBorder(16, 20, 4, 20));

        error.setFont(Theme.SMALL);
        error.setForeground(Theme.DANGER);
        error.setBorder(BorderFactory.createEmptyBorder(0, 20, 4, 20));
        error.setBackground(Theme.CARD);
        error.setOpaque(true);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        buttons.setBackground(Theme.CARD);
        javax.swing.JButton cancel = Theme.subtleButton("Cancel");
        cancel.addActionListener(e -> dispose());
        javax.swing.JButton save = Theme.primaryButton("Save");
        save.addActionListener(e -> attemptSave());
        // Enter-submit dropped: Nimbus default-button state paints over the theme
        buttons.add(cancel);
        buttons.add(save);

        JPanel sheet = new JPanel(new BorderLayout());
        sheet.setBackground(Theme.CARD);
        sheet.add(fields, BorderLayout.CENTER);
        sheet.add(error, BorderLayout.SOUTH);
        add(new JScrollPane(sheet), BorderLayout.CENTER);

        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.CARD);
        page.add(sheet, BorderLayout.CENTER);
        page.add(buttons, BorderLayout.SOUTH);
        setContentPane(page);
    }

    /** Adds one labelled field row. */
    protected void addField(String label, JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = gridRow;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(6, 0, 6, 14);
        JLabel l = new JLabel(label);
        l.setFont(Theme.BODY_BOLD);
        fields.add(l, c);

        c.gridx = 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, 0);
        component.setPreferredSize(new Dimension(320, component.getPreferredSize().height));
        fields.add(component, c);
        gridRow++;
    }

    /** Multi-line field (description etc.). */
    protected void addArea(String label, javax.swing.JTextArea area) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = gridRow;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(6, 0, 6, 14);
        JLabel l = new JLabel(label);
        l.setFont(Theme.BODY_BOLD);
        fields.add(l, c);

        c.gridx = 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(6, 0, 6, 0);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.BODY);
        area.setBackground(new Color(0xFAFBFD));
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        fields.add(new JScrollPane(area) {{
            setPreferredSize(new Dimension(320, 84));
            setBorder(BorderFactory.createEmptyBorder());
        }}, c);
        gridRow++;
    }

    private void attemptSave() {
        try {
            save();
            saved = true;
            dispose();
        } catch (Exception e) {
            error.setText(e.getMessage() == null ? "Save failed." : e.getMessage());
        }
    }

    /** Persists the form; throw any exception to keep the dialog open with the message. */
    protected abstract void save() throws Exception;

    /** Shows the dialog modally; @return true when the user saved. */
    public boolean showDialog() {
        pack();
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return saved;
    }

    /** Collects the fields this dialog registered (used by tests). */
    protected List<JComponent> fieldComponents() {
        List<JComponent> out = new ArrayList<>();
        for (java.awt.Component c : fields.getComponents()) {
            if (c instanceof JComponent jc && !(c instanceof JLabel)) {
                out.add(jc);
            }
        }
        return out;
    }
}
