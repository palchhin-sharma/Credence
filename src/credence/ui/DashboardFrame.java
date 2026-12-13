/*
 * ====================================================================
 *  FILE     : DashboardFrame.java   (package ui)
 *  PURPOSE  : The main window of a logged-in customer. It has a header
 *             and three tabs: Accounts & Statement, Transactions, Loans.
 *
 *  CONCEPTS USED
 *    1. Inheritance           - extends JFrame
 *    2. Composition           - the frame is built from smaller panels
 *                               (AccountsPanel, TransactionPanel, LoanPanel)
 *    3. BorderLayout          - header on top, tabs in the centre
 *    4. Event handling        - ChangeListener on the tabs
 *
 *  WHY SEPARATE PANEL CLASSES?
 *    If all three tabs were written here, this file would be 500 lines.
 *    Each panel is its own class with one job, so the code is easier to
 *    read, explain and fix.
 * ====================================================================
 */
package credence.ui;

import credence.model.Customer;
import credence.util.Theme;
import java.awt.*;
import javax.swing.*;

public class DashboardFrame extends JFrame {

    private Customer customer;                     // the logged-in customer
    private JTabbedPane tabs = new JTabbedPane();  // the tab bar
    private boolean reloading = false;             // guard flag (explained below)

    public DashboardFrame(Customer customer) {
        this.customer = customer;
        setTitle("Credence Bank - Dashboard");
        setSize(900, 580);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // BorderLayout has 5 areas: NORTH, SOUTH, EAST, WEST, CENTER
        setLayout(new BorderLayout());
        add(makeHeader(), BorderLayout.NORTH);

        tabs.setFont(Theme.BOLD);
        tabs.addTab("Accounts & Statement", makePanel(0));
        tabs.addTab("Transactions", makePanel(1));
        tabs.addTab("Loans", makePanel(2));

        // ===== KEEP THE DATA FRESH =====
        // Whenever the user opens a tab, we build that panel AGAIN so it reads
        // the latest data from MySQL (for example a new balance after a deposit).
        // 'reloading' stops this listener from calling itself again and again.
        tabs.addChangeListener(e -> {
            if (!reloading) {
                reloading = true;
                int index = tabs.getSelectedIndex();
                tabs.setComponentAt(index, makePanel(index));
                reloading = false;
            }
        });
        add(tabs, BorderLayout.CENTER);
    }

    // ===== FACTORY METHOD : creates the panel for a tab number =====
    private JPanel makePanel(int index) {
        if (index == 0) {
            return new AccountsPanel(customer);
        } else if (index == 1) {
            return new TransactionPanel(customer);
        }
        return new LoanPanel(customer);
    }

    // ===== BLUE HEADER : welcome text on the left, logout button on the right =====
    private JPanel makeHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel welcome = new JLabel("Credence  |  Welcome, " + customer.getName());
        welcome.setFont(new Font("SansSerif", Font.BOLD, 18));
        welcome.setForeground(Color.WHITE);

        JButton logout = Theme.button("Logout", Theme.DANGER);
        logout.addActionListener(e -> {
            new LoginFrame().setVisible(true);   // go back to the login screen
            dispose();                           // close this window
        });

        header.add(welcome, BorderLayout.WEST);
        header.add(logout, BorderLayout.EAST);
        return header;
    }
}
