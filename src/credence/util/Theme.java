/*
 * ====================================================================
 *  FILE     : Theme.java   (package util)
 *  PURPOSE  : Colours, fonts and "ready-made" buttons/labels so that every
 *             screen of Credence has the same attractive look.
 *
 *  CONCEPTS USED
 *    1. static final constants  - colours and fonts shared everywhere
 *    2. static factory methods  - button(), label(), heading()
 *    3. Method overloading      - two versions of button()
 *    4. Swing styling (Color, Font, Border, Cursor)
 *
 *  WHY THIS CLASS?
 *    Without it, the same 8 lines of button styling would be copied in
 *    every screen. Now one change here changes the look of the whole app.
 * ====================================================================
 */
package credence.util;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.JTableHeader;

public class Theme {

    // ===== COLOURS =====
    public static final Color PRIMARY = new Color(13, 71, 161);     // royal blue
    public static final Color ACCENT = new Color(255, 179, 0);      // golden yellow
    public static final Color BACKGROUND = new Color(245, 247, 250);
    public static final Color DANGER = new Color(198, 40, 40);      // red
    public static final Color SUCCESS = new Color(46, 125, 50);     // green

    // ===== FONTS =====
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 26);
    public static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font BOLD = new Font("SansSerif", Font.BOLD, 14);

    // ===== BUTTON (METHOD OVERLOADING) =====
    // Same name, different parameters. This one gives a normal blue button...
    public static JButton button(String text) {
        return button(text, PRIMARY);
    }

    // ...and this one lets us choose the colour (green, red, yellow).
    public static JButton button(String text, Color colour) {
        JButton b = new JButton(text);
        b.setBackground(colour);
        b.setForeground(Color.WHITE);
        b.setFont(BOLD);
        b.setOpaque(true);            // needed so the colour is visible on every computer
        b.setBorderPainted(false);    // flat modern look
        b.setFocusPainted(false);     // removes the dotted focus box
        b.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));   // inner padding
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));  // hand cursor on hover
        return b;
    }

    // ===== NORMAL LABEL =====
    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(NORMAL);
        return l;
    }

    // ===== BIG BLUE HEADING =====
    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(TITLE);
        l.setForeground(PRIMARY);
        return l;
    }

    // ===== TABLE STYLE : blue header, taller rows =====
    public static void styleTable(JTable table) {
        table.setFont(NORMAL);
        table.setRowHeight(26);
        table.setSelectionBackground(new Color(187, 222, 251));
        table.setSelectionForeground(Color.BLACK);
        JTableHeader header = table.getTableHeader();
        header.setFont(BOLD);
        header.setBackground(PRIMARY);
        header.setForeground(Color.WHITE);
    }

    // ===== POPUP MESSAGES =====
    // Used on every screen to show errors and success messages.
    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Credence", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Credence", JOptionPane.INFORMATION_MESSAGE);
    }
}
