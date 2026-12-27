package com.sit.tracker.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.plaf.nimbus.NimbusLookAndFeel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Look-and-feel for the desktop application: a flat, light theme with a dark
 * sidebar and one indigo accent color. Centralizes every color, font and
 * component style so the screens stay consistent.
 */
public final class Theme {

    // ---------------------------------------------------------------- palette

    public static final Color BG = new Color(0xF3F5F9);          // window background
    public static final Color SIDEBAR = new Color(0x1B2437);     // navigation rail
    public static final Color SIDEBAR_HOVER = new Color(0x28324B);
    public static final Color SIDEBAR_ACTIVE = new Color(0x1E5247);
    public static final Color ACCENT = new Color(0x00CC99);      // primary action (teal)
    public static final Color ACCENT_DARK = new Color(0x00A87E);
    public static final Color ON_ACCENT = new Color(0x06302A);   // readable text on teal
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE2E6EE);
    public static final Color TEXT_DARK = new Color(0x111827);
    public static final Color TEXT_MUTED = new Color(0x6B7280);
    public static final Color TEXT_ON_DARK = new Color(0xE7EAF3);
    public static final Color TEXT_ON_DARK_MUTED = new Color(0x9AA5BF);

    public static final Color SUCCESS = new Color(0x0E8A6D);
    public static final Color SUCCESS_BG = new Color(0xD9F5EC);
    public static final Color WARN = new Color(0xB45309);
    public static final Color WARN_BG = new Color(0xFEF3C7);
    public static final Color DANGER = new Color(0xB91C1C);
    public static final Color DANGER_BG = new Color(0xFEE2E2);
    public static final Color INFO = new Color(0x1D4ED8);
    public static final Color INFO_BG = new Color(0xDBEAFE);
    public static final Color PURPLE = new Color(0x7C3AED);
    public static final Color PURPLE_BG = new Color(0xEDE9FE);
    public static final Color NEUTRAL = new Color(0x4B5563);
    public static final Color NEUTRAL_BG = new Color(0xE5E7EB);

    // ---------------------------------------------------------------- fonts

    /* Bundled typeface: Space Grotesk, SIL OFL 1.1 (see src/fonts/OFL.txt). */
    public static final Font FONT_REGULAR = loadFont("SpaceGrotesk-Regular.ttf");
    public static final Font FONT_MEDIUM = loadFont("SpaceGrotesk-Medium.ttf");
    public static final Font FONT_BOLD = loadFont("SpaceGrotesk-Bold.ttf");

    private static Font loadFont(String fileName) {
        try (java.io.InputStream in = Theme.class.getResourceAsStream("/fonts/" + fileName)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            }
        } catch (Exception ignored) {
            // fall through to the filesystem candidates below
        }
        for (String dir : new String[] {"out/fonts", "src/fonts", "fonts", "../fonts"}) {
            java.io.File f = new java.io.File(dir, fileName);
            if (f.isFile()) {
                try {
                    return Font.createFont(Font.TRUETYPE_FONT, f);
                } catch (Exception ignored) {
                    // keep looking
                }
            }
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    }

    public static final Font H1 = grotesk(FONT_BOLD, 22);
    public static final Font H2 = grotesk(FONT_BOLD, 16);
    public static final Font H3 = grotesk(FONT_BOLD, 13);
    public static final Font BODY = grotesk(FONT_REGULAR, 13);
    public static final Font BODY_BOLD = grotesk(FONT_MEDIUM, 13);
    public static final Font SMALL = grotesk(FONT_REGULAR, 11);
    public static final Font STAT = grotesk(FONT_BOLD, 28);

    private static Font grotesk(Font face, int size) {
        return face.deriveFont((float) size);
    }

    private Theme() {
        // static theme holder, not instantiable
    }

    // ------------------------------------------------------------ formatting

    /** Shared date/time formats for tables and cards. */
    public static final java.time.format.DateTimeFormatter FMT_D =
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final java.time.format.DateTimeFormatter FMT_TS =
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ---------------------------------------------------------------- setup

    /** Installs the Nimbus look-and-feel with the application's palette. */
    public static void init() {
        try {
            UIManager.setLookAndFeel(new NimbusLookAndFeel());
        } catch (Exception e) {
            // fall back to whatever is available; screens still work
        }
        UIManager.put("nimbusBase", ACCENT);
        UIManager.put("nimbusBlueGrey", new Color(0xD8E6E1));
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("nimbusFocus", ACCENT);
        UIManager.put("control", BG);
        UIManager.put("info", CARD);
        UIManager.put("defaultFont", BODY);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BODY_BOLD);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("Panel.background", BG);
        UIManager.put("TextArea.font", BODY);
        UIManager.put("TextField.font", BODY);
        UIManager.put("ComboBox.font", BODY);
        UIManager.put("PasswordField.font", BODY);
    }

    // ---------------------------------------------------------------- buttons

    private static final class RoundedPainter implements javax.swing.Painter<JComponent> {
        private final Color base;
        private final boolean darker;

        RoundedPainter(Color base, boolean darker) {
            this.base = base;
            this.darker = darker;
        }

        @Override
        public void paint(Graphics2D g, JComponent object, int width, int height) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(darker ? base.darker() : base);
            g.fillRoundRect(0, 0, width - 1, height - 1, 10, 10);
        }
    }

    /** Styles a flat, rounded action button (primary / danger / subtle). */
    public static void styleButton(JButton button, Color base, Color text) {
        UIDefaults d = new UIDefaults();
        d.put("Button.contentMargins", new Insets(8, 16, 8, 16));
        d.put("Button.textForeground", text);
        d.put("Button[Enabled].backgroundPainter", new RoundedPainter(base, false));
        d.put("Button[MouseOver].backgroundPainter", new RoundedPainter(base.darker(), false));
        d.put("Button[Pressed].backgroundPainter", new RoundedPainter(base, true));
        d.put("Button[Focused].backgroundPainter", new RoundedPainter(base, false));
        d.put("Button[DefaultButton].backgroundPainter", new RoundedPainter(base, false));
        d.put("Button[DefaultButton+Enabled].backgroundPainter", new RoundedPainter(base, false));
        d.put("Button[DefaultButton+MouseOver].backgroundPainter", new RoundedPainter(base.darker(), false));
        d.put("Button[DefaultButton+Pressed].backgroundPainter", new RoundedPainter(base, true));
        d.put("Button[DefaultButton+Focused].backgroundPainter", new RoundedPainter(base, false));
        d.put("Button[DefaultButton][MouseOver].backgroundPainter", new RoundedPainter(base.darker(), false));
        d.put("Button[DefaultButton][Pressed].backgroundPainter", new RoundedPainter(base, true));
        d.put("Button[DefaultButton][Focused].backgroundPainter", new RoundedPainter(base, false));
        d.put("Button[Disabled].backgroundPainter",
                new RoundedPainter(new Color(0xC7CCD8), false));
        d.put("Button[Disabled].textForeground", new Color(0x8A8F9C));
        button.putClientProperty("Nimbus.Overrides", d);
        button.putClientProperty("JButton.buttonType", "roundedRect");
        button.setFont(BODY_BOLD);
        button.setForeground(text);
        button.setFocusPainted(false);
    }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        styleButton(b, ACCENT, ON_ACCENT);
        return b;
    }

    public static JButton dangerButton(String text) {
        JButton b = new JButton(text);
        styleButton(b, DANGER, Color.WHITE);
        return b;
    }

    public static JButton subtleButton(String text) {
        JButton b = new JButton(text);
        styleButton(b, new Color(0xE4E8F0), TEXT_DARK);
        return b;
    }

    // ---------------------------------------------------------------- panels

    /** White card panel with a subtle border and inner padding. */
    public static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        return p;
    }

    /** Card with a colored left accent stripe, used for statistics. */
    public static JPanel statCard(String value, String label, Color stripe) {
        JPanel p = new JPanel(false);
        p.setBackground(CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 0, 4, stripe),
                        BorderFactory.createEmptyBorder(12, 16, 12, 14))));
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.Y_AXIS));

        JLabel v = new JLabel(value);
        v.setFont(STAT);
        v.setForeground(TEXT_DARK);
        v.setAlignmentX(0f);
        JLabel l = new JLabel(label);
        l.setFont(SMALL);
        l.setForeground(TEXT_MUTED);
        l.setAlignmentX(0f);
        p.add(v);
        p.add(javax.swing.Box.createVerticalStrut(2));
        p.add(l);
        p.setToolTipText(label + ": " + value);
        return p;
    }

    /**
     * Section header: bold title with a muted subtitle underneath, on the
     * window background.
     */
    public static JPanel header(String title, String subtitle) {
        JPanel p = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(H1);
        t.setForeground(TEXT_DARK);
        JLabel s = new JLabel(subtitle);
        s.setFont(BODY);
        s.setForeground(TEXT_MUTED);
        p.add(t);
        p.add(s);
        return p;
    }

    /** Small colored pill (used in tables and lists). */
    public static JLabel pill(String text, Color fg, Color bg) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(SMALL);
        l.setForeground(fg);
        l.setBackground(bg);
        l.setOpaque(true);
        l.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        l.setHorizontalAlignment(SwingConstants.CENTER);
        return l;
    }

    /** Vertical toolbar of action buttons, spaced. */
    public static JPanel buttonRow(JButton... buttons) {
        JPanel p = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        for (JButton b : buttons) {
            p.add(b);
        }
        return p;
    }

    // ---------------------------------------------------------------- tables

    private static final Color ZEBRA = new Color(0xF4FAF8);

    /** Pill style per status/urgency label, shared by tables and lists. */
    private static final Map<String, Color[]> PILL_STYLES = new HashMap<>();

    static {
        PILL_STYLES.put("In Service", new Color[] {SUCCESS, SUCCESS_BG});
        PILL_STYLES.put("Under Maintenance", new Color[] {WARN, WARN_BG});
        PILL_STYLES.put("Faulty", new Color[] {DANGER, DANGER_BG});
        PILL_STYLES.put("Retired", new Color[] {NEUTRAL, NEUTRAL_BG});
        PILL_STYLES.put("Reported", new Color[] {INFO, INFO_BG});
        PILL_STYLES.put("Under Review", new Color[] {WARN, WARN_BG});
        PILL_STYLES.put("In Repair", new Color[] {PURPLE, PURPLE_BG});
        PILL_STYLES.put("Resolved", new Color[] {SUCCESS, SUCCESS_BG});
        PILL_STYLES.put("Low", new Color[] {NEUTRAL, NEUTRAL_BG});
        PILL_STYLES.put("Medium", new Color[] {WARN, WARN_BG});
        PILL_STYLES.put("High", new Color[] {new Color(0xC2410C), new Color(0xFFEDD5)});
        PILL_STYLES.put("Critical", new Color[] {DANGER, DANGER_BG});
        PILL_STYLES.put("Paused", new Color[] {NEUTRAL, NEUTRAL_BG});
        PILL_STYLES.put("Facility Administrator", new Color[] {PURPLE, PURPLE_BG});
        PILL_STYLES.put("Technician", new Color[] {INFO, INFO_BG});
        PILL_STYLES.put("General User", new Color[] {NEUTRAL, NEUTRAL_BG});
    }

    /**
     * Table cell renderer: zebra striping plus colored pills for known
     * status/urgency/role labels. Overdue states ("Overdue ...") render red.
     */
    public static DefaultTableCellRenderer pillRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus,
                    int row, int column) {
                java.awt.Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                String text = value == null ? "" : value.toString();
                setToolTipText(text.isBlank() ? null : text);
                if (text.startsWith("Overdue")) {
                    setForeground(DANGER);
                    setBackground(isSelected ? table.getSelectionBackground() : DANGER_BG);
                    setFont(SMALL);
                    setHorizontalAlignment(SwingConstants.CENTER);
                    return c;
                }
                if (c instanceof JLabel && PILL_STYLES.containsKey(text)) {
                    Color[] s = PILL_STYLES.get(text);
                    JLabel l = (JLabel) c;
                    l.setText(text);
                    l.setForeground(s[0]);
                    l.setBackground(isSelected ? table.getSelectionBackground() : s[1]);
                    l.setFont(SMALL);
                    l.setHorizontalAlignment(SwingConstants.CENTER);
                    return l;
                }
                if (isSelected) {
                    c.setForeground(table.getSelectionForeground());
                    c.setBackground(table.getSelectionBackground());
                } else {
                    c.setForeground(TEXT_DARK);
                    c.setBackground(row % 2 == 0 ? CARD : ZEBRA);
                }
                return c;
            }
        };
    }

    /** Shared table cosmetics: row height, no grid, striped, pill renderer. */
    public static void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setShowGrid(false);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0xCFEFE3));
        table.setSelectionForeground(TEXT_DARK);
        table.setBackground(CARD);
        table.getTableHeader().setBackground(new Color(0xE6F1ED));
        table.getTableHeader().setForeground(TEXT_MUTED);
        table.getTableHeader().setFont(SMALL);
        table.getTableHeader().setReorderingAllowed(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_NEXT_COLUMN);
    }

    /** Applies a renderer to every column of a table. */
    public static void setRenderer(JTable table, DefaultTableCellRenderer renderer) {
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    /** Sets preferred widths for a table's columns, in order. */
    public static void columnWidths(JTable table, int... widths) {
        for (int i = 0; i < Math.min(widths.length, table.getColumnCount()); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /**
     * Combo renderer that shows a short label for each entry instead of the
     * raw toString() — used for enums with getLabel() and for assets.
     */
    public static <T> void labelRenderer(javax.swing.JComboBox<T> combo,
            java.util.function.Function<T, String> text) {
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                java.awt.Component c = super.getListCellRendererComponent(
                        list, value, index, selected, focused);
                if (value != null) {
                    setText(text.apply((T) value));
                }
                return c;
            }
        });
    }

    /** Combo labels for assets: "AST-003 · DC Power Supply (A-204)". */
    public static void assetRenderer(javax.swing.JComboBox<com.sit.tracker.model.Asset> combo) {
        labelRenderer(combo, a -> a.getId() + " · " + a.getName() + " (" + a.getRoomLabel() + ")");
    }

    /** Combo labels for enums that expose getLabel(). */
    public static void labeledEnumRenderer(javax.swing.JComboBox<? extends Enum<?>> combo) {
        labelRenderer(combo, e -> {
            try {
                var m = e.getClass().getMethod("getLabel");
                return (String) m.invoke(e);
            } catch (Exception ex) {
                return e.name();
            }
        });
    }

    /** Disposes a dialog when the user presses Escape. */
    public static void escCloses(javax.swing.JDialog dialog) {
        javax.swing.JRootPane rp = dialog.getRootPane();
        rp.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(javax.swing.KeyStroke.getKeyStroke(
                        java.awt.event.KeyEvent.VK_ESCAPE, 0), "esc-close");
        rp.getActionMap().put("esc-close", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dialog.dispose();
            }
        });
    }

    /** Convenience wrapper for building panels in one expression. */
    public static JPanel panel(Consumer<JPanel> builder) {
        JPanel p = new JPanel();
        builder.accept(p);
        return p;
    }
}
